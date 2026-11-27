package com.xiaobai.ide.ui;

import com.xiaobai.ide.editor.theme.EditorTheme;

import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Font;

/**
 * 界面主题：颜色、字体与若干常用边框。
 *
 * <p>整体取 IntelliJ IDEA 浅色主题的观感：浅灰工具窗口、蓝色选中标签、
 * 细边框、无圆角的紧凑布局。</p>
 */
public final class Theme {

    private Theme() {
    }

    // ---------- 颜色 ----------
    /** 工具窗口背景。 */
    public static final Color PANEL_BG = new Color(0xF7, 0xF8, 0xFA);
    /** 工具窗口标题栏。 */
    public static final Color PANEL_HEADER = new Color(0xEC, 0xEF, 0xF3);
    /** 分隔线。 */
    public static final Color BORDER = new Color(0xD3, 0xD8, 0xDF);
    /** 强调色（选中、链接）。 */
    public static final Color ACCENT = new Color(0x35, 0x74, 0xC4);
    /** 强调色浅底。 */
    public static final Color ACCENT_LIGHT = new Color(0xE8, 0xF0, 0xFB);
    /** 主文字。 */
    public static final Color TEXT = new Color(0x1F, 0x23, 0x28);
    /** 次要文字。 */
    public static final Color TEXT_MUTED = new Color(0x75, 0x7F, 0x8B);
    /** 状态栏背景。 */
    public static final Color STATUS_BG = new Color(0xEC, 0xEF, 0xF3);
    /** 危险/警告。 */
    public static final Color WARNING = new Color(0xC0, 0x42, 0x2B);
    /** 成功。 */
    public static final Color SUCCESS = new Color(0x2E, 0x8B, 0x57);
    /** 编辑器标签选中背景。 */
    public static final Color TAB_ACTIVE = Color.WHITE;
    /** 编辑器标签未选中背景。 */
    public static final Color TAB_INACTIVE = new Color(0xE4, 0xE7, 0xEB);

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
        return BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER);
    }

    public static Border panelBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER),
                BorderFactory.createEmptyBorder(0, 0, 0, 0));
    }

    public static Border padded(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    /** 安装全局 UI 默认值（字体、颜色、紧凑度）。 */
    public static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // 保持默认
        }
        Font base = ui();
        String[] keys = {
                "Label.font", "Button.font", "ToggleButton.font", "RadioButton.font",
                "CheckBox.font", "ComboBox.font", "TextField.font", "TextArea.font",
                "Table.font", "TableHeader.font", "Tree.font", "List.font", "Menu.font",
                "MenuItem.font", "CheckBoxMenuItem.font", "RadioButtonMenuItem.font",
                "PopupMenu.font", "TabbedPane.font", "ToolTip.font", "OptionPane.font",
                "InternalFrame.titleFont", "TitledBorder.font", "Spinner.font", "FormattedTextField.font"
        };
        for (String key : keys) {
            UIManager.put(key, base);
        }
        UIManager.put("OptionPane.messageFont", base);
        UIManager.put("OptionPane.buttonFont", base);
        UIManager.put("ToolTip.font", ui(Font.PLAIN, 12));
        UIManager.put("MenuBar.background", PANEL_HEADER);
        UIManager.put("Menu.background", PANEL_HEADER);
        UIManager.put("Menu.selectionBackground", ACCENT_LIGHT);
        UIManager.put("MenuItem.selectionBackground", ACCENT_LIGHT);
        UIManager.put("MenuItem.selectionForeground", TEXT);
        UIManager.put("MenuBar.border", BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        UIManager.put("TabbedPane.font", ui());
        UIManager.put("SplitPane.background", PANEL_BG);
        UIManager.put("SplitPane.dividerSize", 5);
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
        UIManager.put("Table.showGrid", Boolean.FALSE);
        UIManager.put("Tree.rowHeight", Integer.valueOf(22));
        UIManager.put("ToolTip.background", new Color(0xFF, 0xFF, 0xE1));
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(BORDER));
    }
}
