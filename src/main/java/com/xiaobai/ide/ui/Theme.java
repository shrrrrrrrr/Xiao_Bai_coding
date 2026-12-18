package com.xiaobai.ide.ui;

import com.xiaobai.ide.editor.theme.EditorTheme;

import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Window;

/**
 * 界面主题：颜色、字体与若干常用边框。
 *
 * <p>整体取 IntelliJ IDEA 的观感：浅灰工具窗口、细边框、紧凑布局。</p>
 *
 * <p>本类同时负责<b>全局</b>深浅切换：{@link #apply(boolean)} 会先改
 * {@code UIManager} 的整套色板（菜单、工具栏、标签页、树、表、文本区、滚动条……），
 * 再刷新组件树，最后回调实现了 {@link Themed} 的自绘面板。因此切换主题时
 * 菜单栏、工具栏、项目树、侧边栏、状态栏、对话框都会一起变，而不是只变代码区。</p>
 */
public final class Theme {

    private Theme() {
    }

    // ---------- 颜色（浅色） ----------
    public static final Color PANEL_BG = new Color(0xF7, 0xF8, 0xFA);
    public static final Color PANEL_HEADER = new Color(0xEC, 0xEF, 0xF3);
    public static final Color BORDER = new Color(0xD3, 0xD8, 0xDF);
    public static final Color ACCENT = new Color(0x35, 0x74, 0xC4);
    public static final Color ACCENT_LIGHT = new Color(0xE8, 0xF0, 0xFB);
    public static final Color TEXT = new Color(0x1F, 0x23, 0x28);
    public static final Color TEXT_MUTED = new Color(0x75, 0x7F, 0x8B);
    public static final Color STATUS_BG = new Color(0xEC, 0xEF, 0xF3);
    public static final Color WARNING = new Color(0xC0, 0x42, 0x2B);
    public static final Color SUCCESS = new Color(0x2E, 0x8B, 0x57);
    public static final Color TAB_ACTIVE = Color.WHITE;
    public static final Color TAB_INACTIVE = new Color(0xE4, 0xE7, 0xEB);
    public static final Color EDITOR_BG = new Color(0xFB, 0xFB, 0xFB);

    // ---------- 颜色（深色，Darcula 风格） ----------
    public static final Color DARK_PANEL_BG = new Color(0x3C, 0x3F, 0x41);
    public static final Color DARK_PANEL_HEADER = new Color(0x31, 0x33, 0x35);
    public static final Color DARK_BORDER = new Color(0x29, 0x2B, 0x2D);
    public static final Color DARK_ACCENT = new Color(0x59, 0xA8, 0xE8);
    public static final Color DARK_ACCENT_LIGHT = new Color(0x2F, 0x41, 0x55);
    public static final Color DARK_TEXT = new Color(0xC9, 0xD1, 0xD9);
    public static final Color DARK_TEXT_MUTED = new Color(0x8B, 0x95, 0x9F);
    public static final Color DARK_STATUS_BG = new Color(0x3C, 0x3F, 0x41);
    public static final Color DARK_EDITOR_BG = new Color(0x2B, 0x2B, 0x2B);
    public static final Color DARK_TAB_ACTIVE = new Color(0x4A, 0x4E, 0x51);
    public static final Color DARK_TAB_INACTIVE = new Color(0x3C, 0x3F, 0x41);

    private static boolean dark;

    public static boolean isDark() {
        return dark;
    }

    // ---------- 随主题变化的访问器 ----------

    public static Color panelBg() {
        return dark ? DARK_PANEL_BG : PANEL_BG;
    }

    public static Color panelHeader() {
        return dark ? DARK_PANEL_HEADER : PANEL_HEADER;
    }

    public static Color border() {
        return dark ? DARK_BORDER : BORDER;
    }

    public static Color accent() {
        return dark ? DARK_ACCENT : ACCENT;
    }

    public static Color accentLight() {
        return dark ? DARK_ACCENT_LIGHT : ACCENT_LIGHT;
    }

    public static Color text() {
        return dark ? DARK_TEXT : TEXT;
    }

    public static Color textMuted() {
        return dark ? DARK_TEXT_MUTED : TEXT_MUTED;
    }

    public static Color statusBg() {
        return dark ? DARK_STATUS_BG : STATUS_BG;
    }

    public static Color tabActive() {
        return dark ? DARK_TAB_ACTIVE : TAB_ACTIVE;
    }

    public static Color tabInactive() {
        return dark ? DARK_TAB_INACTIVE : TAB_INACTIVE;
    }

    // ---------- 字体 ----------
    public static Font ui() {
        return EditorTheme.uiFont(Font.PLAIN, 13);
    }

    public static Font ui(int style, int size) {
        return EditorTheme.uiFont(style, size);
    }

    public static Font mono(int size) {
        return new Font(EditorTheme.resolveMonoFamily("Consolas"), Font.PLAIN, size);
    }

    // ---------- 边框 ----------
    public static Border lineBorder() {
        return BorderFactory.createMatteBorder(1, 0, 0, 0, border());
    }

    public static Border panelBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, border()),
                BorderFactory.createEmptyBorder(0, 0, 0, 0));
    }

    public static Border padded(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    /** 安装初始外观（浅色）。 */
    public static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // 保持默认
        }
        apply(dark);
    }

    /**
     * 全局应用深浅主题。
     *
     * @param darkMode true = 深色
     */
    public static void apply(boolean darkMode) {
        dark = darkMode;
        Font base = ui();
        String[] fontKeys = {
                "Label.font", "Button.font", "ToggleButton.font", "RadioButton.font",
                "CheckBox.font", "ComboBox.font", "TextField.font", "TextArea.font",
                "Table.font", "TableHeader.font", "Tree.font", "List.font", "Menu.font",
                "MenuItem.font", "CheckBoxMenuItem.font", "RadioButtonMenuItem.font",
                "PopupMenu.font", "TabbedPane.font", "ToolTip.font", "OptionPane.font",
                "InternalFrame.titleFont", "TitledBorder.font", "Spinner.font",
                "FormattedTextField.font", "PasswordField.font", "EditorPane.font", "TextPane.font"
        };
        for (String key : fontKeys) {
            UIManager.put(key, base);
        }
        UIManager.put("OptionPane.messageFont", base);
        UIManager.put("OptionPane.buttonFont", base);
        UIManager.put("ToolTip.font", ui(Font.PLAIN, 12));

        Color bg = panelBg();
        Color fg = text();
        Color muted = textMuted();
        Color header = panelHeader();
        Color line = border();
        Color selBg = accentLight();
        Color selFg = dark ? Color.WHITE : TEXT;
        Color fieldBg = dark ? new Color(0x2B, 0x2B, 0x2B) : Color.WHITE;

        // 基础容器
        UIManager.put("Panel.background", bg);
        UIManager.put("OptionPane.background", bg);
        UIManager.put("Viewport.background", bg);
        UIManager.put("SplitPane.background", bg);
        UIManager.put("SplitPane.dividerSize", Integer.valueOf(9));
        UIManager.put("SplitPane.border", BorderFactory.createEmptyBorder());
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
        UIManager.put("ScrollPane.background", bg);
        UIManager.put("ScrollBar.background", bg);
        UIManager.put("ScrollBar.thumb", dark ? new Color(0x5A, 0x5F, 0x63) : new Color(0xC4, 0xCA, 0xD2));
        UIManager.put("ScrollBar.track", bg);
        UIManager.put("ScrollBar.thumbDarkShadow", bg);
        UIManager.put("ScrollBar.thumbHighlight", bg);
        UIManager.put("ScrollBar.thumbShadow", bg);

        // 文本类
        UIManager.put("Label.foreground", fg);
        UIManager.put("Label.disabledForeground", muted);
        UIManager.put("TextField.background", fieldBg);
        UIManager.put("TextField.foreground", fg);
        UIManager.put("TextField.caretForeground", fg);
        UIManager.put("TextField.selectionBackground", accentLight());
        UIManager.put("TextField.selectionForeground", selFg);
        UIManager.put("TextArea.background", fieldBg);
        UIManager.put("TextArea.foreground", fg);
        UIManager.put("TextArea.selectionBackground", accentLight());
        UIManager.put("TextArea.selectionForeground", selFg);
        UIManager.put("EditorPane.background", fieldBg);
        UIManager.put("EditorPane.foreground", fg);
        UIManager.put("TextPane.background", fieldBg);
        UIManager.put("TextPane.foreground", fg);
        UIManager.put("FormattedTextField.background", fieldBg);
        UIManager.put("FormattedTextField.foreground", fg);
        UIManager.put("PasswordField.background", fieldBg);
        UIManager.put("PasswordField.foreground", fg);

        // 按钮
        UIManager.put("Button.background", dark ? new Color(0x4A, 0x4E, 0x51) : new Color(0xF2, 0xF4, 0xF7));
        UIManager.put("Button.foreground", fg);
        UIManager.put("Button.select", selBg);
        UIManager.put("Button.focus", new Color(0, 0, 0, 0));
        UIManager.put("ToggleButton.background", dark ? new Color(0x4A, 0x4E, 0x51) : new Color(0xF2, 0xF4, 0xF7));
        UIManager.put("ToggleButton.foreground", fg);

        // 菜单
        UIManager.put("MenuBar.background", header);
        UIManager.put("MenuBar.foreground", fg);
        UIManager.put("MenuBar.border", BorderFactory.createMatteBorder(0, 0, 1, 0, line));
        UIManager.put("Menu.background", header);
        UIManager.put("Menu.foreground", fg);
        UIManager.put("Menu.selectionBackground", selBg);
        UIManager.put("Menu.selectionForeground", selFg);
        UIManager.put("MenuItem.background", bg);
        UIManager.put("MenuItem.foreground", fg);
        UIManager.put("MenuItem.selectionBackground", selBg);
        UIManager.put("MenuItem.selectionForeground", selFg);
        UIManager.put("MenuItem.acceleratorForeground", muted);
        UIManager.put("CheckBoxMenuItem.background", bg);
        UIManager.put("CheckBoxMenuItem.foreground", fg);
        UIManager.put("CheckBoxMenuItem.selectionBackground", selBg);
        UIManager.put("PopupMenu.background", bg);
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(line));
        UIManager.put("Separator.foreground", line);
        UIManager.put("Separator.background", bg);

        // 标签页
        UIManager.put("TabbedPane.background", dark ? new Color(0x3C, 0x3F, 0x41) : new Color(0xE9, 0xEC, 0xF0));
        UIManager.put("TabbedPane.foreground", fg);
        UIManager.put("TabbedPane.selected", tabActive());
        UIManager.put("TabbedPane.selectedForeground", fg);
        UIManager.put("TabbedPane.contentAreaColor", tabActive());
        UIManager.put("TabbedPane.light", header);
        UIManager.put("TabbedPane.highlight", header);
        UIManager.put("TabbedPane.shadow", line);
        UIManager.put("TabbedPane.darkShadow", line);
        UIManager.put("TabbedPane.focus", new Color(0, 0, 0, 0));
        UIManager.put("TabbedPane.tabAreaBackground", dark ? new Color(0x3C, 0x3F, 0x41) : new Color(0xE9, 0xEC, 0xF0));

        // 树 / 表 / 列表
        UIManager.put("Tree.background", dark ? new Color(0x3C, 0x3F, 0x41) : Color.WHITE);
        UIManager.put("Tree.foreground", fg);
        UIManager.put("Tree.selectionBackground", selBg);
        UIManager.put("Tree.selectionForeground", selFg);
        UIManager.put("Tree.hash", line);
        UIManager.put("Tree.rowHeight", Integer.valueOf(22));
        UIManager.put("Tree.line", line);
        UIManager.put("Table.background", dark ? new Color(0x3C, 0x3F, 0x41) : Color.WHITE);
        UIManager.put("Table.foreground", fg);
        UIManager.put("Table.selectionBackground", selBg);
        UIManager.put("Table.selectionForeground", selFg);
        UIManager.put("Table.gridColor", line);
        UIManager.put("Table.showGrid", Boolean.FALSE);
        UIManager.put("TableHeader.background", header);
        UIManager.put("TableHeader.foreground", fg);
        UIManager.put("List.background", dark ? new Color(0x3C, 0x3F, 0x41) : Color.WHITE);
        UIManager.put("List.foreground", fg);
        UIManager.put("List.selectionBackground", selBg);
        UIManager.put("List.selectionForeground", selFg);

        // 其它
        UIManager.put("ToolTip.background", dark ? new Color(0x4A, 0x4E, 0x51) : new Color(0xFF, 0xFF, 0xE1));
        UIManager.put("ToolTip.foreground", fg);
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(line));
        UIManager.put("ComboBox.background", fieldBg);
        UIManager.put("ComboBox.foreground", fg);
        UIManager.put("ComboBox.selectionBackground", selBg);
        UIManager.put("ComboBox.selectionForeground", selFg);
        UIManager.put("CheckBox.background", bg);
        UIManager.put("CheckBox.foreground", fg);
        UIManager.put("RadioButton.background", bg);
        UIManager.put("RadioButton.foreground", fg);
        UIManager.put("Spinner.background", fieldBg);
        UIManager.put("Spinner.foreground", fg);
        UIManager.put("FileChooser.background", bg);
        UIManager.put("FileChooser.foreground", fg);
        UIManager.put("OptionPane.messageForeground", fg);
        UIManager.put("ProgressBar.background", bg);
        UIManager.put("ProgressBar.foreground", accent());
        UIManager.put("ProgressBar.selectionBackground", fg);
        UIManager.put("ProgressBar.selectionForeground", bg);
    }

    /**
     * 刷新整棵组件树：先更新 UI 委托，再回调 {@link Themed}。
     *
     * @param root  窗口或任意容器
     * @param darkMode 目标主题
     */
    public static void refreshTree(Component root, boolean darkMode) {
        if (root == null) {
            return;
        }
        // 注意：这里必须用 Component 重载。JFrame 不是 JComponent，
        // 若写成 `instanceof JComponent` 再调用，窗口级的菜单栏/工具栏/标签页
        // 就不会换 UI 委托，表现为"只切了代码区"。
        javax.swing.SwingUtilities.updateComponentTreeUI(root);
        applyToComponent(root, darkMode);
    }

    private static void applyToComponent(Component component, boolean darkMode) {
        // 标签页 / 滚动条 / 菜单栏换成扁平实现，否则 Windows L&F 会用自己的
        // 渐变盖掉我们设置的深色，表现为"只切了代码区"。
        if (component instanceof javax.swing.JTabbedPane) {
            FlatTabbedPaneUI.install((javax.swing.JTabbedPane) component);
        } else if (component instanceof javax.swing.JScrollBar) {
            FlatScrollBarUI.install((javax.swing.JScrollBar) component);
        } else if (component instanceof javax.swing.JMenuBar) {
            javax.swing.JMenuBar bar = (javax.swing.JMenuBar) component;
            bar.setUI(new javax.swing.plaf.basic.BasicMenuBarUI());
            bar.setOpaque(true);
            bar.setBackground(panelHeader());
        } else if (component instanceof javax.swing.JMenu) {
            javax.swing.JMenu menu = (javax.swing.JMenu) component;
            menu.setOpaque(true);
            menu.setBackground(panelHeader());
            menu.setForeground(text());
        } else if (component instanceof javax.swing.JToolBar) {
            component.setBackground(panelBg());
        } else if (component instanceof javax.swing.JButton) {
            // Windows L&F 的按钮会画自己的渐变，忽略 setBackground；
            // 换成 Basic 实现后颜色才真正可控。
            javax.swing.JButton button = (javax.swing.JButton) component;
            if (!(button.getUI() instanceof javax.swing.plaf.basic.BasicButtonUI)) {
                button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
            }
            button.setOpaque(true);
            button.setContentAreaFilled(true);
            button.setBackground(darkMode ? new Color(0x4A, 0x4E, 0x51) : new Color(0xF2, 0xF4, 0xF7));
            button.setForeground(text());
        } else if (component instanceof javax.swing.JPanel) {
            // 仅对"没有自定义背景"的面板兜底，避免覆盖已精细设色的组件
            javax.swing.JPanel panel = (javax.swing.JPanel) component;
            if (panel.isOpaque() && panel.getClientProperty("keepBackground") == null
                    && panel.getBackground() != null
                    && isLightNeutral(panel.getBackground())) {
                panel.setBackground(panelBg());
            }
        }
        if (component instanceof Themed) {
            try {
                ((Themed) component).applyTheme(darkMode);
            } catch (RuntimeException ignored) {
                // 单个面板失败不影响整体
            }
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                applyToComponent(child, darkMode);
            }
        }
    }

    /** 判断是否是我们主题里的"浅色中性底"，用于安全地批量替换。 */
    private static boolean isLightNeutral(Color color) {
        if (color == null) {
            return false;
        }
        return color.equals(PANEL_BG) || color.equals(PANEL_HEADER) || color.equals(STATUS_BG)
                || color.equals(TAB_INACTIVE) || color.equals(Color.WHITE);
    }

    /**
     * 统一按钮外观：换成 Basic UI（Windows L&F 会忽略 setBackground），
     * 并按当前主题着色。
     */
    public static void styleButton(javax.swing.AbstractButton button) {
        if (button == null) {
            return;
        }
        if (!(button.getUI() instanceof javax.swing.plaf.basic.BasicButtonUI)) {
            button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        }
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBackground(dark ? new Color(0x4A, 0x4E, 0x51) : new Color(0xF2, 0xF4, 0xF7));
        button.setForeground(text());
        button.repaint();
    }

    /** 便捷：对整个窗口做一次完整切换。 */
    public static void switchGlobalTheme(Window window, boolean darkMode) {
        apply(darkMode);
        refreshTree(window, darkMode);
        if (window != null) {
            window.repaint();
        }
    }
}
