package com.xiaobai.ide.api;

import javax.swing.JComponent;
import java.nio.file.Path;

/**
 * 【对接接口 · Markdown 编辑器】由"Markdown 侧边栏"模块的同学实现。
 *
 * <p>这是 QQQ 魔法注释的落点：编辑器核心把 Java 注释里的内容投影成 Markdown 文本，
 * 通过 {@link #updateContent(String)} 推送给右侧的 Markdown 编辑器；对方只负责渲染与
 * 手动编辑（手动编辑的内容以 {@link #getContent()} 回传，供反向同步）。</p>
 *
 * <h3>接入方式</h3>
 * <pre>
 * ServiceRegistry.get().register(MarkdownViewService.class, new MyMarkdownEditor());
 * </pre>
 */
public interface MarkdownViewService {

    /** 绑定要显示的 Markdown 文档（通常是项目根下的 LabXX Assignment.md）。 */
    void setDocument(Path markdownFile);

    /** 当前绑定的文档。 */
    Path getDocument();

    /**
     * 用新内容刷新编辑器（由 IDE 的同步器调用，不应触发"用户修改"事件）。
     * 实现方应尽量保持滚动位置与光标。
     */
    void updateContent(String markdown);

    /** 返回编辑器中的当前内容（用于反向同步 / 保存）。 */
    String getContent();

    /** 滚动并高亮到第 N 个 Question 小节。 */
    void revealQuestion(int questionNumber);

    /** 标记文档是否有未保存修改。 */
    void setDirty(boolean dirty);

    /** 编辑器组件，宿主放入右侧工具窗口。 */
    JComponent getComponent();
}
