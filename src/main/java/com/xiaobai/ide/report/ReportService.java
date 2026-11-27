package com.xiaobai.ide.report;

import com.xiaobai.ide.api.AiService;
import com.xiaobai.ide.api.IdeServices;
import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.ProjectConfig;
import com.xiaobai.ide.core.Settings;
import com.xiaobai.ide.magic.SourceProvider;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 实验报告服务：把"注释 → AI → Word"这条链路串起来。
 *
 * <p>它不依赖任何 UI，因此既能被右侧面板的"AI 总结"按钮调用，也能被自检程序
 * 直接调用来验证整条流水线。</p>
 */
public final class ReportService {

    private final ProjectConfig config;
    private SourceProvider sourceProvider;

    public ReportService(ProjectConfig config) {
        this.config = config;
    }

    public void setSourceProvider(SourceProvider provider) {
        this.sourceProvider = provider;
    }

    public ProjectConfig getConfig() {
        return config;
    }

    /** 从项目内所有源码中提取 SSS / TTT 素材。 */
    public ReportContent collect() {
        List<SourceProvider.Snapshot> snapshots = sourceProvider == null
                ? new ArrayList<SourceProvider.Snapshot>() : sourceProvider.snapshots();
        return ReportContent.from(snapshots);
    }

    /**
     * 选择 AI 实现：
     * 优先使用其它模块通过 {@link IdeServices} 注册的实现；
     * 否则按设置决定走 HTTP 还是离线启发式。
     */
    public AiService resolveAi() {
        AiService registered = IdeServices.orNull(AiService.class);
        if (registered != null) {
            return registered;
        }
        Settings settings = Settings.get();
        String provider = settings.getString("ai.provider", "offline");
        if ("http".equalsIgnoreCase(provider)) {
            return HttpAiService.fromSettings(settings);
        }
        return new OfflineAiService();
    }

    /** 为某个栏目生成正文。 */
    public String generate(ReportSection section, ReportContent content) throws AiService.AiException {
        AiService ai = resolveAi();
        String system = AiPromptBuilder.systemPrompt(section);
        String user = AiPromptBuilder.userPrompt(section, content, config);
        Log.info("调用 AI 生成「" + section.label + "」，服务=" + ai.name());
        String text = ai.complete(new AiService.Request(system, user));
        return cleanOutput(text);
    }

    /** 生成两个栏目。 */
    public Result generateAll(ReportContent content) {
        Result result = new Result();
        try {
            if (content.has(ReportSection.DIFFICULTY)) {
                result.difficulty = generate(ReportSection.DIFFICULTY, content);
            }
        } catch (AiService.AiException e) {
            result.errors.add("生成「重点难点」失败：" + e.getMessage());
        }
        try {
            if (content.has(ReportSection.SUMMARY)) {
                result.summary = generate(ReportSection.SUMMARY, content);
            }
        } catch (AiService.AiException e) {
            result.errors.add("生成「心得」失败：" + e.getMessage());
        }
        if (!content.has(ReportSection.DIFFICULTY)) {
            result.errors.add("代码里没有找到 SSS（重点难点及解决方案）注释，已跳过该栏目。");
        }
        if (!content.has(ReportSection.SUMMARY)) {
            result.errors.add("代码里没有找到 TTT（心得）注释，已跳过该栏目。");
        }
        return result;
    }

    /** 把文字写进 Word（输出到 config 指定的文件）。 */
    public WordReportWriter.Result writeToWord(String difficultyText, String summaryText) throws IOException {
        return WordReportWriter.write(config.getReportTemplatePath(), config.getReportOutputPath(),
                difficultyText, summaryText, config);
    }

    /**
     * 把文字写进 Word，优先交给"Word 编辑器"模块（保持单一数据源）。
     *
     * <p>顺序：</p>
     * <ol>
     *   <li>Word 编辑器已接入，且愿意接收（{@code insertSectionText} 返回 true）
     *       → 直接写进它的文档模型，由它负责保存，IDE 不再碰 docx；</li>
     *   <li>否则退回内置 {@link WordReportWriter}：从模板另存一份并直接改 XML。</li>
     * </ol>
     *
     * <p>这样避免"IDE 改磁盘文件 + 编辑器改内存模型"互相覆盖。</p>
     */
    public WordReportWriter.Result writeToWordPreferView(String difficultyText, String summaryText)
            throws IOException {
        com.xiaobai.ide.api.WordViewService view =
                com.xiaobai.ide.api.IdeServices.orNull(com.xiaobai.ide.api.WordViewService.class);
        if (view != null && view.getDocument() != null) {
            boolean difficulty = false;
            boolean summary = false;
            boolean attempted = false;
            if (!difficultyText.trim().isEmpty()) {
                difficulty = view.insertSectionText(ReportSection.DIFFICULTY.label, difficultyText);
                attempted = true;
            }
            if (!summaryText.trim().isEmpty()) {
                summary = view.insertSectionText(ReportSection.SUMMARY.label, summaryText);
                attempted = true;
            }
            if (attempted && (difficulty || summary)) {
                com.xiaobai.ide.core.Log.info("报告已写入 Word 编辑器模块: " + view.getDocument());
                view.revealSection(ReportSection.DIFFICULTY.label);
                return WordReportWriter.Result.viaView(view.getDocument(), difficulty, summary);
            }
            com.xiaobai.ide.core.Log.warn("Word 编辑器未接收报告内容，退回直接修改 docx");
        }
        return writeToWord(difficultyText, summaryText);
    }

    /** 输出文件路径。 */
    public Path getOutputPath() {
        return config.getReportOutputPath();
    }

    public Path getTemplatePath() {
        return config.getReportTemplatePath();
    }

    /** 去掉 AI 偶尔带上的 Markdown 装饰与多余空白。 */
    static String cleanOutput(String text) {
        if (text == null) {
            return "";
        }
        String result = text.replace("\r\n", "\n").trim();
        // 去掉整体包裹的代码块
        if (result.startsWith("```")) {
            int firstNewline = result.indexOf('\n');
            int lastFence = result.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                result = result.substring(firstNewline + 1, lastFence).trim();
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String line : result.split("\n")) {
            String l = line.trim();
            if (l.startsWith("#")) {
                l = l.replaceAll("^#+\\s*", "");
            }
            if (l.startsWith("- ")) {
                l = l.substring(2);
            }
            l = l.replace("**", "").replace("`", "");
            sb.append(l).append('\n');
        }
        String cleaned = sb.toString().trim();
        while (cleaned.contains("\n\n\n")) {
            cleaned = cleaned.replace("\n\n\n", "\n\n");
        }
        return cleaned;
    }

    /** 生成结果。 */
    public static final class Result {
        public String difficulty = "";
        public String summary = "";
        public final List<String> errors = new ArrayList<String>();

        public boolean hasText() {
            return !difficulty.isEmpty() || !summary.isEmpty();
        }
    }
}
