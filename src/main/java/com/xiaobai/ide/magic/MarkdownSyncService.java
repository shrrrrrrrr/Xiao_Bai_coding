package com.xiaobai.ide.magic;

import com.xiaobai.ide.core.Debouncer;
import com.xiaobai.ide.core.EventBus;
import com.xiaobai.ide.core.IoUtils;
import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.ProjectConfig;
import com.xiaobai.ide.core.events.Events;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Markdown 同步服务：Java 源码 ⇄ 实验文档。
 *
 * <p>工作流程：</p>
 * <ol>
 *   <li>取项目内所有 Java 源码快照（含未保存的编辑器内容）；</li>
 *   <li>用 {@link MagicParser} 解析出所有 QQQ 小节；</li>
 *   <li>合并进 {@link LabDocument}（按题号排序，同号合并）；</li>
 *   <li>渲染成 Markdown，和磁盘上的旧内容比较，只有变化时才写盘；</li>
 *   <li>通知右侧 Markdown 编辑器 / 预览面板刷新。</li>
 * </ol>
 *
 * <p>抬头（班级/学号/姓名）以磁盘上的文档为准，用户在 Markdown 编辑器里改的抬头
 * 不会被覆盖；正文小节则始终以 Java 注释为唯一来源。</p>
 */
public final class MarkdownSyncService {

    private final ProjectConfig config;
    private final AssetStore assets;
    private final Debouncer debouncer;
    private final List<Consumer<LabDocument>> listeners = new ArrayList<Consumer<LabDocument>>();

    private SourceProvider sourceProvider;
    private LabDocument lastDocument;
    private String lastRendered = "";
    private volatile boolean enabled = true;

    public MarkdownSyncService(ProjectConfig config) {
        this.config = config;
        this.assets = new AssetStore(config.getAssetsDir(), config.getAssetsRelativePrefix());
        this.debouncer = new Debouncer(450, new Runnable() {
            @Override
            public void run() {
                syncNow();
            }
        });
    }

    public ProjectConfig getConfig() {
        return config;
    }

    public AssetStore getAssets() {
        return assets;
    }

    public void setSourceProvider(SourceProvider provider) {
        this.sourceProvider = provider;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /** 监听文档变化（用于刷新右侧预览、状态栏计数）。 */
    public void addListener(Consumer<LabDocument> listener) {
        listeners.add(listener);
    }

    /** 防抖触发同步。 */
    public void requestSync() {
        if (enabled) {
            debouncer.trigger();
        }
    }

    /** 立即同步。 */
    public LabDocument syncNow() {
        LabDocument document = buildDocument();
        String rendered = document.render();
        lastDocument = document;
        if (!rendered.equals(lastRendered)) {
            lastRendered = rendered;
            writeIfChanged(rendered);
        }
        notifyListeners(document);
        EventBus.get().publish(new Events.MagicBlocksChangedEvent(config.getDocPath()));
        return document;
    }

    /** 只构建文档，不写盘（单元自检用）。 */
    public LabDocument buildDocument() {
        LabDocument document = loadHeaderAndStubs();
        List<SourceProvider.Snapshot> snapshots = sourceProvider == null
                ? new ArrayList<SourceProvider.Snapshot>() : sourceProvider.snapshots();
        // 按 (题号, 文件名, 偏移) 排序后再合并，保证结果稳定可复现
        List<MagicBlock> allBlocks = new ArrayList<MagicBlock>();
        for (SourceProvider.Snapshot snapshot : snapshots) {
            List<MagicBlock> blocks = MagicParser.parse(snapshot.text, snapshot.file);
            for (MagicBlock block : blocks) {
                if (block.kind == MagicKind.QUESTION) {
                    allBlocks.add(block);
                }
            }
        }
        java.util.Collections.sort(allBlocks, new java.util.Comparator<MagicBlock>() {
            @Override
            public int compare(MagicBlock a, MagicBlock b) {
                if (a.questionNumber != b.questionNumber) {
                    return Integer.compare(a.questionNumber, b.questionNumber);
                }
                String fa = a.file == null ? "" : a.file.toString();
                String fb = b.file == null ? "" : b.file.toString();
                int byFile = fa.compareTo(fb);
                return byFile != 0 ? byFile : Integer.compare(a.startOffset, b.startOffset);
            }
        });
        for (MagicBlock block : allBlocks) {
            String source = (block.file == null ? "?" : block.file.getFileName().toString()) + ":" + block.lineNumber;
            document.addQuestion(block.questionNumber, block.contentLines, source);
        }
        return document;
    }

    /** 读取磁盘上的文档抬头与模板小节；文档不存在时用默认模板。 */
    private LabDocument loadHeaderAndStubs() {
        Path docPath = config.getDocPath();
        if (Files.isRegularFile(docPath)) {
            try {
                String existing = IoUtils.readUtf8(docPath);
                lastRendered = existing;
                return LabDocument.parseTemplate(existing);
            } catch (IOException e) {
                Log.warn("读取实验文档失败: " + e.getMessage());
            }
        }
        LabDocument defaults = LabDocument.defaults(config);
        lastRendered = defaults.render();
        writeIfChanged(lastRendered);
        return defaults;
    }

    private void writeIfChanged(String rendered) {
        Path docPath = config.getDocPath();
        try {
            if (Files.isRegularFile(docPath)) {
                String existing = IoUtils.readUtf8(docPath);
                if (existing.equals(rendered)) {
                    return;
                }
            }
            IoUtils.writeUtf8(docPath, rendered);
            Log.info("实验文档已更新: " + docPath);
        } catch (IOException e) {
            Log.error("写入实验文档失败", e);
        }
    }

    private void notifyListeners(LabDocument document) {
        for (Consumer<LabDocument> listener : listeners) {
            try {
                listener.accept(document);
            } catch (RuntimeException e) {
                Log.warn("Markdown 监听器异常: " + e.getMessage());
            }
        }
    }

    public LabDocument getLastDocument() {
        if (lastDocument == null) {
            lastDocument = buildDocument();
        }
        return lastDocument;
    }

    /** 初始化：确保文档存在并完成一次同步。 */
    public void initialize() {
        if (!Files.isRegularFile(config.getDocPath())) {
            try {
                IoUtils.writeUtf8(config.getDocPath(), MarkdownTemplate.defaultContent(config));
            } catch (IOException e) {
                Log.error("创建实验文档失败", e);
            }
        }
        syncNow();
    }

    /** 项目内所有魔法注释块（不限类型），供统计与报告使用。 */
    public List<MagicBlock> collectAllBlocks() {
        List<MagicBlock> all = new ArrayList<MagicBlock>();
        if (sourceProvider == null) {
            return all;
        }
        for (SourceProvider.Snapshot snapshot : sourceProvider.snapshots()) {
            all.addAll(MagicParser.parse(snapshot.text, snapshot.file));
        }
        return all;
    }
}
