package com.xiaobai.ide.api;

import javax.swing.JComponent;

/**
 * 【对接接口 · 调试控制台】由"调试"模块的同学实现。
 *
 * <p>编辑器核心在"运行/调试"流程中把程序的 stdout/stderr、断点命中等信息推送到这里；
 * 控制台如何渲染（分色、过滤、搜索）由该模块决定。</p>
 *
 * <h3>接入方式</h3>
 * <pre>
 * ServiceRegistry.get().register(DebugConsoleService.class, new MyDebugConsole());
 * </pre>
 */
public interface DebugConsoleService {

    /** 控制台输出的级别，用于分色显示。 */
    enum Level {
        /** 普通输出。 */
        INFO,
        /** 警告。 */
        WARN,
        /** 错误/异常栈。 */
        ERROR,
        /** 调试器自身的提示（断点、单步）。 */
        DEBUG,
        /** 程序标准输入回显。 */
        STDIN
    }

    /** 显示控制台并聚焦。 */
    void show();

    void hide();

    boolean isVisible();

    /** 追加一行（实现方负责加换行）。 */
    void appendLine(String text, Level level);

    /** 追加一段文本（不自动加换行，用于进度点等）。 */
    void append(String text, Level level);

    /** 清空控制台。 */
    void clear();

    /** 控制台组件，宿主会放入底部工具窗口的"调试控制台"标签页。 */
    JComponent getComponent();
}
