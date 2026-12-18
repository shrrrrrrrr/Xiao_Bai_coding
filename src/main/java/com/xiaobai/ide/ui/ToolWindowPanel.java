package com.xiaobai.ide.ui;

import com.xiaobai.ide.api.DebugConsoleService;
import com.xiaobai.ide.api.IdeServices;
import com.xiaobai.ide.api.TerminalService;
import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.ServiceRegistry;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.util.function.Consumer;

/**
 * 底部工具窗口：终端、调试控制台、事件日志。
 *
 * <p>终端与调试控制台优先使用其它模块注册的实现；未注册时显示
 * {@link PlaceholderPanel}，并保持"占位 → 自动替换"的能力。</p>
 */
public final class ToolWindowPanel extends JPanel implements Themed {

    private static final long serialVersionUID = 1L;

    private final JTabbedPane tabs = new JTabbedPane();
    private final JTextArea logArea = new JTextArea();
    private final JPanel terminalSlot = new JPanel(new BorderLayout());
    private final JPanel consoleSlot = new JPanel(new BorderLayout());

    public ToolWindowPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.PANEL_BG);
        tabs.setFont(Theme.ui(Font.PLAIN, 12));

        terminalSlot.add(new PlaceholderPanel("终端", TerminalService.class,
                "快捷键 Ctrl+` 打开。终端模块负责：命令解析、ANSI 着色、历史记录、工作目录同步。"),
                BorderLayout.CENTER);
        consoleSlot.add(new PlaceholderPanel("调试控制台", DebugConsoleService.class,
                "运行/调试时此处显示程序输出。调试模块负责：断点、单步、变量视图、栈帧。"),
                BorderLayout.CENTER);

        logArea.setEditable(false);
        logArea.setFont(Theme.mono(11));
        logArea.setBackground(new java.awt.Color(0xFA, 0xFA, 0xFA));
        logArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        tabs.addTab("终端", terminalSlot);
        tabs.addTab("调试控制台", consoleSlot);
        tabs.addTab("事件日志", new JScrollPane(logArea));
        add(tabs, BorderLayout.CENTER);
        setPreferredSize(new Dimension(800, 190));
        setMinimumSize(new Dimension(200, 60));

        Log.addSink(new Consumer<String>() {
            @Override
            public void accept(String line) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        logArea.append(line);
                        logArea.append("\n");
                        int length = logArea.getDocument().getLength();
                        if (length > 200000) {
                            logArea.replaceRange("", 0, length - 150000);
                        }
                        logArea.setCaretPosition(logArea.getDocument().getLength());
                    }
                });
            }
        });

        ServiceRegistry.get().addRegistrationListener(new Consumer<Class<?>>() {
            @Override
            public void accept(Class<?> type) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        refreshSlots();
                    }
                });
            }
        });
    }

    /** 若模块已接入，替换占位内容。 */
    public void refreshSlots() {
        TerminalService terminal = IdeServices.orNull(TerminalService.class);
        if (terminal != null) {
            JComponent component = terminal.getComponent();
            if (component != null && component.getParent() != terminalSlot) {
                terminalSlot.removeAll();
                terminalSlot.add(component, BorderLayout.CENTER);
                terminalSlot.revalidate();
            }
        }
        DebugConsoleService console = IdeServices.orNull(DebugConsoleService.class);
        if (console != null) {
            JComponent component = console.getComponent();
            if (component != null && component.getParent() != consoleSlot) {
                consoleSlot.removeAll();
                consoleSlot.add(component, BorderLayout.CENTER);
                consoleSlot.revalidate();
            }
        }
    }

    /** 显示某个页签（0 终端 / 1 控制台 / 2 日志）。 */
    public void showTab(int index) {
        if (index >= 0 && index < tabs.getTabCount()) {
            tabs.setSelectedIndex(index);
        }
    }

    public void selectTerminal() {
        showTab(0);
    }

    public void selectConsole() {
        showTab(1);
    }

    public void selectLog() {
        showTab(2);
    }

    @Override
    public void applyTheme(boolean dark) {
        setBackground(Theme.panelBg());
        tabs.setBackground(Theme.panelBg());
        tabs.setForeground(Theme.text());
        logArea.setBackground(dark ? new java.awt.Color(0x2B, 0x2B, 0x2B) : new java.awt.Color(0xFA, 0xFA, 0xFA));
        logArea.setForeground(dark ? new java.awt.Color(0xB8, 0xC2, 0xCC) : Theme.TEXT);
        logArea.setCaretColor(Theme.text());
        terminalSlot.setBackground(Theme.panelBg());
        consoleSlot.setBackground(Theme.panelBg());
        for (java.awt.Component child : terminalSlot.getComponents()) {
            if (child instanceof Themed) {
                ((Themed) child).applyTheme(dark);
            }
        }
        for (java.awt.Component child : consoleSlot.getComponents()) {
            if (child instanceof Themed) {
                ((Themed) child).applyTheme(dark);
            }
        }
        repaint();
    }
}