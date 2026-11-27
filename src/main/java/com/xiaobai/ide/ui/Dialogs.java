package com.xiaobai.ide.ui;

import com.xiaobai.ide.core.ActionRegistry;
import com.xiaobai.ide.core.IdeAction;
import com.xiaobai.ide.core.IoUtils;
import com.xiaobai.ide.core.Texts;
import com.xiaobai.ide.editor.JavaEditor;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * 一组轻量对话框：跳转行、快速打开文件、动作搜索、快捷键表、关于。
 *
 * <p>都用同一个"输入框 + 列表"的模式，代码集中在这里，便于统一风格。</p>
 */
public final class Dialogs {

    private Dialogs() {
    }

    // ================================================================== 跳转行

    /** Ctrl+G：跳转到指定行。 */
    public static void goToLine(Window owner, JavaEditor editor) {
        if (editor == null) {
            return;
        }
        String input = JOptionPane.showInputDialog(owner,
                "跳转到行（当前第 " + editor.getCaretLine() + " 行，共 "
                        + Texts.lineCount(editor.getText()) + " 行）：",
                "跳转行", JOptionPane.PLAIN_MESSAGE);
        if (input == null || input.trim().isEmpty()) {
            return;
        }
        try {
            int line = Integer.parseInt(input.trim());
            if (line < 1) {
                line = 1;
            }
            String text = editor.getText();
            int total = Texts.lineCount(text);
            if (line > total) {
                line = total;
            }
            int offset = Texts.lineStartOffset(text, line);
            editor.scrollToOffset(offset);
            editor.requestFocusInWindow();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(owner, "请输入数字行号。", "跳转行", JOptionPane.WARNING_MESSAGE);
        }
    }

    // ================================================================== 快速打开

    /** Ctrl+Shift+N：在项目内快速打开文件。 */
    public static void quickOpen(Window owner, Path projectRoot, Consumer<Path> onOpen) {
        if (projectRoot == null) {
            JOptionPane.showMessageDialog(owner, "还没有打开项目。", "快速打开",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        final List<Path> files = new ArrayList<Path>();
        files.addAll(IoUtils.listFiles(projectRoot, ".java"));
        files.addAll(IoUtils.listFiles(projectRoot, ".md"));
        files.addAll(IoUtils.listFiles(projectRoot, ".docx"));
        Collections.sort(files, (a, b) -> a.toString().compareToIgnoreCase(b.toString()));
        final List<String> labels = new ArrayList<String>();
        for (Path file : files) {
            labels.add(projectRoot.relativize(file).toString().replace('\\', '/'));
        }

        final JDialog dialog = new JDialog(owner, "快速打开文件", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());
        JTextField filter = new JTextField();
        filter.setFont(Theme.mono(13));
        filter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        final DefaultListModel model = new DefaultListModel();
        for (String label : labels) {
            model.addElement(label);
        }
        final JList list = new JList(model);
        list.setFont(Theme.mono(12));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setSelectedIndex(labels.isEmpty() ? -1 : 0);

        filter.getDocument().addDocumentListener(new DocumentListener() {
            private void refresh() {
                String query = filter.getText().toLowerCase();
                model.clear();
                for (String label : labels) {
                    if (query.isEmpty() || label.toLowerCase().contains(query)) {
                        model.addElement(label);
                    }
                }
                if (!model.isEmpty()) {
                    list.setSelectedIndex(0);
                }
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                refresh();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refresh();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refresh();
            }
        });

        Runnable open = () -> {
            String selected = (String) list.getSelectedValue();
            if (selected == null) {
                return;
            }
            Path file = projectRoot.resolve(selected);
            dialog.dispose();
            onOpen.accept(file);
        };
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() >= 2) {
                    open.run();
                }
            }
        });
        filter.addActionListener(e -> open.run());

        JPanel content = new JPanel(new BorderLayout());
        content.add(filter, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(520, 320));
        content.add(scroll, BorderLayout.CENTER);
        JLabel hint = new JLabel("  输入文件名过滤，回车打开，Esc 取消（共 " + labels.size() + " 个文件）");
        hint.setFont(Theme.ui(Font.PLAIN, 11));
        hint.setForeground(Theme.TEXT_MUTED);
        hint.setBorder(BorderFactory.createEmptyBorder(4, 6, 6, 6));
        content.add(hint, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent_WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(filter::requestFocusInWindow);
        dialog.setVisible(true);
    }

    // ================================================================== 动作搜索

    /** Ctrl+Shift+A：按名称搜索并执行一个动作（IDEA 的招牌功能）。 */
    public static void actionSearch(Window owner) {
        final List<IdeAction> all = ActionRegistry.get().all();
        final JDialog dialog = new JDialog(owner, "查找动作", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());

        JTextField filter = new JTextField();
        filter.setFont(Theme.ui(Font.PLAIN, 14));
        filter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        final DefaultListModel model = new DefaultListModel();
        for (IdeAction action : all) {
            model.addElement(format(action));
        }
        final JList list = new JList(model);
        list.setFont(Theme.ui(Font.PLAIN, 12));
        list.setSelectedIndex(0);
        final List<IdeAction> visible = new ArrayList<IdeAction>(all);

        filter.getDocument().addDocumentListener(new DocumentListener() {
            private void refresh() {
                visible.clear();
                model.clear();
                for (IdeAction action : ActionRegistry.get().search(filter.getText())) {
                    visible.add(action);
                    model.addElement(format(action));
                }
                if (!visible.isEmpty()) {
                    list.setSelectedIndex(0);
                }
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                refresh();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refresh();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refresh();
            }
        });

        Runnable run = () -> {
            int index = list.getSelectedIndex();
            if (index < 0 || index >= visible.size()) {
                return;
            }
            IdeAction action = visible.get(index);
            dialog.dispose();
            action.run();
        };
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() >= 2) {
                    run.run();
                }
            }
        });
        filter.addActionListener(e -> run.run());

        JPanel content = new JPanel(new BorderLayout());
        content.add(filter, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(560, 340));
        content.add(scroll, BorderLayout.CENTER);
        JLabel hint = new JLabel("  共 " + all.size() + " 个动作；回车执行，Esc 取消");
        hint.setFont(Theme.ui(Font.PLAIN, 11));
        hint.setForeground(Theme.TEXT_MUTED);
        hint.setBorder(BorderFactory.createEmptyBorder(4, 6, 6, 6));
        content.add(hint, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent_WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(filter::requestFocusInWindow);
        dialog.setVisible(true);
    }

    private static final int JComponent_WHEN_IN_FOCUSED_WINDOW = javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW;

    private static String format(IdeAction action) {
        String keys = action.keyText == null ? "" : "   [" + action.keyText + "]";
        return action.group + " › " + action.title + keys;
    }

    // ================================================================== 快捷键表

    /** 帮助 → 快捷键总表（答辩时可直接投屏）。 */
    public static void shortcuts(Window owner) {
        String[] columns = {"分组", "功能", "快捷键"};
        List<IdeAction> actions = ActionRegistry.get().all();
        Object[][] rows = new Object[actions.size()][3];
        for (int i = 0; i < actions.size(); i++) {
            IdeAction action = actions.get(i);
            rows[i][0] = action.group;
            rows[i][1] = action.title;
            rows[i][2] = action.keyText == null ? "" : action.keyText;
        }
        DefaultTableModel model = new DefaultTableModel(rows, columns) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(model);
        table.setFont(Theme.ui(Font.PLAIN, 12));
        table.setRowHeight(22);
        table.getTableHeader().setFont(Theme.ui(Font.BOLD, 12));
        table.setAutoCreateRowSorter(true);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(640, 460));

        JDialog dialog = new JDialog(owner, "快捷键总表", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());
        dialog.add(scroll, BorderLayout.CENTER);
        JLabel hint = new JLabel("  共 " + actions.size() + " 个动作，键位与 IntelliJ IDEA 保持一致");
        hint.setFont(Theme.ui(Font.PLAIN, 11));
        hint.setForeground(Theme.TEXT_MUTED);
        hint.setBorder(BorderFactory.createEmptyBorder(4, 6, 6, 6));
        dialog.add(hint, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    // ================================================================== 关于

    /** 关于对话框。 */
    public static void about(Window owner) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        panel.setBackground(java.awt.Color.WHITE);

        JLabel title = new JLabel("Xiao_Bai_coding IDE");
        title.setFont(Theme.ui(Font.BOLD, 20));
        title.setForeground(Theme.ACCENT);
        panel.add(title);
        panel.add(Box.createVerticalStrut(6));

        JLabel version = new JLabel("版本 1.0.0 · 面向对象程序设计（Java）课程大作业");
        version.setFont(Theme.ui(Font.PLAIN, 12));
        version.setForeground(Theme.TEXT_MUTED);
        panel.add(version);
        panel.add(Box.createVerticalStrut(12));

        JLabel body = new JLabel("<html><div style='width:420px;line-height:170%'>"
                + "一个用纯 Java（Swing）实现的 Java 编辑器，零第三方依赖。<br><br>"
                + "<b>亮点</b><br>"
                + "· QQQ 魔法注释：在代码里写实验文档，自动生成 Markdown 并按 Question 排序<br>"
                + "· SSS / TTT 魔法注释：把实验要点交给 AI，自动填入 Word 实验报告<br>"
                + "· 与 IDEA 一致的常用快捷键、语法高亮、补全、查找替换<br>"
                + "· 终端 / 调试控制台 / 资源管理器 / 运行调试 均以接口形式预留，可插拔接入"
                + "</div></html>");
        body.setFont(Theme.ui(Font.PLAIN, 12));
        panel.add(body);

        JOptionPane.showMessageDialog(owner, panel, "关于", JOptionPane.PLAIN_MESSAGE);
    }

    /** 一个小工具：把面板包成带标题的边框。 */
    static JPanel titled(String text, java.awt.Component content) {
        JPanel panel = new JPanel(new BorderLayout());
        JLabel label = new JLabel(text);
        label.setFont(Theme.ui(Font.BOLD, 12));
        label.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        panel.add(label, BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    /** 便捷：创建一个带 Esc 关闭的对话框。 */
    static void closeOnEscape(JDialog dialog) {
        dialog.getRootPane().getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
        dialog.getRootPane().getActionMap().put("close", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                dialog.dispose();
            }
        });
    }
}