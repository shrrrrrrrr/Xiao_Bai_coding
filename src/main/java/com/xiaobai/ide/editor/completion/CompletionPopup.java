package com.xiaobai.ide.editor.completion;

import com.xiaobai.ide.editor.theme.EditorTheme;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * 补全弹窗（无边框浮动窗口 + JList）。
 *
 * <p>交互约定与 IntelliJ 一致：</p>
 * <ul>
 *   <li>↑/↓ 选择，Enter 或 Tab 插入，Esc 关闭；</li>
 *   <li>继续输入会实时过滤；</li>
 *   <li>鼠标单击/双击插入。</li>
 * </ul>
 *
 * <p>为了让编辑区继续接收键盘输入，弹窗<b>不抢焦点</b>，按键由
 * {@link CompletionEngine} 临时绑定到编辑器上处理。</p>
 */
public final class CompletionPopup {

    private final JWindow window;
    private final JList list;
    private final DefaultListModel model = new DefaultListModel();
    private final JLabel hint;
    private Runnable onAccept;
    private Runnable onCancel;

    public CompletionPopup() {
        window = new JWindow();
        window.setFocusableWindowState(false);

        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createLineBorder(new Color(0xBF, 0xD3, 0xE6)));
        content.setBackground(Color.WHITE);

        list = new JList(model);
        list.setFont(EditorTheme.uiFont(Font.PLAIN, 13));
        list.setFixedCellHeight(22);
        list.setCellRenderer(new Renderer());
        list.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() >= 1 && list.getSelectedIndex() >= 0) {
                    accept();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
        content.add(scroll, BorderLayout.CENTER);

        hint = new JLabel(" ↑↓ 选择   Enter 插入   Esc 取消");
        hint.setFont(EditorTheme.uiFont(Font.PLAIN, 11));
        hint.setForeground(new Color(0x88, 0x88, 0x88));
        hint.setBorder(BorderFactory.createEmptyBorder(2, 6, 3, 6));
        content.add(hint, BorderLayout.SOUTH);

        window.setContentPane(content);
        window.setSize(360, 220);
    }

    /** 显示候选项。 */
    public void show(List<CompletionItem> items, Rectangle caretRect, Component parent, String prefix) {
        model.clear();
        for (CompletionItem item : items) {
            model.addElement(item);
        }
        if (model.isEmpty()) {
            hide();
            return;
        }
        list.setSelectedIndex(0);
        list.ensureIndexIsVisible(0);
        hint.setText(" " + items.size() + " 项   ↑↓ 选择   Enter 插入   Esc 取消");

        int rows = Math.min(items.size(), 9);
        int width = Math.max(280, Math.min(560, maxWidth(items) + 120));
        window.setSize(width, rows * 22 + 28);

        Point screen;
        try {
            screen = parent.getLocationOnScreen();
        } catch (RuntimeException e) {
            return;
        }
        int x = screen.x + caretRect.x;
        int y = screen.y + caretRect.y + caretRect.height + 2;

        // 屏幕下方空间不足时向上弹
        java.awt.Dimension screenSize = java.awt.Toolkit.getDefaultToolkit().getScreenSize();
        if (y + window.getHeight() > screenSize.height - 40) {
            y = screen.y + caretRect.y - window.getHeight() - 2;
        }
        if (x + window.getWidth() > screenSize.width - 10) {
            x = screenSize.width - window.getWidth() - 10;
        }
        window.setLocation(Math.max(0, x), Math.max(0, y));
        window.setVisible(true);
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                window.toFront();
            }
        });
    }

    private int maxWidth(List<CompletionItem> items) {
        Font f = EditorTheme.uiFont(Font.PLAIN, 13);
        java.awt.FontMetrics fm = window.getFontMetrics(f);
        int max = 0;
        for (CompletionItem item : items) {
            max = Math.max(max, fm.stringWidth(item.display + "  " + item.detail));
        }
        return max;
    }

    public void hide() {
        window.setVisible(false);
    }

    public boolean isVisible() {
        return window.isVisible();
    }

    public void selectNext() {
        int index = list.getSelectedIndex();
        if (index < model.size() - 1) {
            list.setSelectedIndex(index + 1);
            list.ensureIndexIsVisible(index + 1);
        }
    }

    public void selectPrevious() {
        int index = list.getSelectedIndex();
        if (index > 0) {
            list.setSelectedIndex(index - 1);
            list.ensureIndexIsVisible(index - 1);
        }
    }

    public CompletionItem getSelected() {
        Object value = list.getSelectedValue();
        return value instanceof CompletionItem ? (CompletionItem) value : null;
    }

    public void accept() {
        if (onAccept != null) {
            onAccept.run();
        }
    }

    public void cancel() {
        if (onCancel != null) {
            onCancel.run();
        }
    }

    public void setOnAccept(Runnable onAccept) {
        this.onAccept = onAccept;
    }

    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    /** 列表项渲染：左侧名称、右侧灰字说明、最右侧类别徽标。 */
    private static final class Renderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof CompletionItem) {
                CompletionItem item = (CompletionItem) value;
                String color = isSelected ? "#FFFFFF" : "#666666";
                label.setText("<html><body style='width:420px'>"
                        + "<span style='font-family:Consolas," + UI_FAMILY + ";font-size:12px'>"
                        + escape(item.display) + "</span>"
                        + " <span style='color:" + color + ";font-size:10px'>" + escape(item.detail) + "</span>"
                        + " <span style='color:#9AA7B8;font-size:10px'>[" + item.kind.label + "]</span>"
                        + "</body></html>");
                label.setBorder(BorderFactory.createEmptyBorder(1, 6, 1, 6));
            }
            return label;
        }

        private static final String UI_FAMILY = "Microsoft YaHei UI";

        private static String escape(String text) {
            return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                    .replace("\n", " ").replace("  ", " ");
        }
    }

    /** 显式指定尺寸（供引擎在首次显示前预估）。 */
    public void setPreferredSize(Dimension d) {
        window.setSize(d);
    }
}
