package com.xiaobai.ide.api;

import javax.swing.JComponent;
import java.nio.file.Path;

/**
 * 【对接接口 · 终端】由"终端"模块的同学实现。
 *
 * <p>编辑器核心只负责在用户按下 {@code Ctrl+`} 或点击"运行 → 打开终端"时调用
 * {@link #show()}，以及把"运行当前文件"带来的命令交给终端执行。
 * 终端本身（PTY、命令解析、ANSI 着色、历史记录）由该模块自行实现。</p>
 *
 * <h3>接入方式</h3>
 * <pre>
 * ServiceRegistry.get().register(TerminalService.class, new MyTerminalService());
 * </pre>
 *
 * <h3>契约</h3>
 * <ul>
 *   <li>{@link #getComponent()} 必须返回<b>同一个</b>实例（宿主会把它放进底部工具窗口），
 *       重复调用不得创建新的终端会话。</li>
 *   <li>实现必须是线程安全的：{@link #runInProject} 可能从非 EDT 线程调用。</li>
 *   <li>未实现该接口时，IDE 会显示占位面板并提示"终端模块未接入"，不影响编辑功能。</li>
 * </ul>
 */
public interface TerminalService {

    /** 显示终端工具窗口并获得焦点。 */
    void show();

    /** 隐藏终端工具窗口。 */
    void hide();

    /** 终端工具窗口当前是否可见。 */
    boolean isVisible();

    /**
     * 在指定目录下新建/切换一个终端会话并执行命令。
     *
     * @param workingDir 工作目录（通常是项目根）
     * @param command    要执行的命令行，null 表示只打开终端不执行
     */
    void runInProject(Path workingDir, String command);

    /** 把文本发送到当前活动终端（不自动回车）。 */
    void sendText(String text);

    /** 清屏。 */
    void clear();

    /**
     * 终端面板组件，宿主会将其嵌入底部工具窗口的"终端"标签页。
     *
     * @return 非 null 的 Swing 组件
     */
    JComponent getComponent();
}
