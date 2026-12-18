package com.xiaobai.ide.editor.theme;

import com.xiaobai.ide.core.Settings;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 编辑器配色与字体。
 *
 * <p>内置两套主题：浅色（IntelliJ 默认浅色）与深色（Darcula 风格）。
 * 颜色只在这里定义，语法高亮器与各组件统一读取，避免散落的魔法数字。</p>
 */
public final class EditorTheme {

    public final String name;
    public final boolean dark;

    public final Color background;
    public final Color foreground;
    public final Color caret;
    public final Color selection;
    public final Color currentLine;
    public final Color gutterBackground;
    public final Color gutterForeground;
    public final Color gutterCurrentLine;
    public final Color gutterBorder;
    public final Color matchedBracket;
    public final Color unmatchedBracket;
    public final Color keyword;
    public final Color identifier;
    public final Color className;
    public final Color method;
    public final Color field;
    public final Color constant;
    public final Color annotation;
    public final Color string;
    public final Color textBlock;
    public final Color charLiteral;
    public final Color number;
    public final Color lineComment;
    public final Color blockComment;
    public final Color javadoc;
    public final Color magicBackground;
    public final Color magicForeground;
    public final Color operator;
    public final Color punctuation;
    public final Color invalid;
    public final Color lineHighlightStripe;
    public final Color searchMatch;

    private EditorTheme(String name, boolean dark,
                        Color background, Color foreground, Color caret, Color selection,
                        Color currentLine, Color gutterBackground, Color gutterForeground,
                        Color gutterCurrentLine, Color gutterBorder, Color matchedBracket,
                        Color unmatchedBracket, Color keyword, Color identifier, Color className,
                        Color method, Color field, Color constant, Color annotation,
                        Color string, Color textBlock, Color charLiteral, Color number,
                        Color lineComment, Color blockComment, Color javadoc, Color magicBackground,
                        Color magicForeground, Color operator, Color punctuation, Color invalid,
                        Color lineHighlightStripe, Color searchMatch) {
        this.name = name;
        this.dark = dark;
        this.background = background;
        this.foreground = foreground;
        this.caret = caret;
        this.selection = selection;
        this.currentLine = currentLine;
        this.gutterBackground = gutterBackground;
        this.gutterForeground = gutterForeground;
        this.gutterCurrentLine = gutterCurrentLine;
        this.gutterBorder = gutterBorder;
        this.matchedBracket = matchedBracket;
        this.unmatchedBracket = unmatchedBracket;
        this.keyword = keyword;
        this.identifier = identifier;
        this.className = className;
        this.method = method;
        this.field = field;
        this.constant = constant;
        this.annotation = annotation;
        this.string = string;
        this.textBlock = textBlock;
        this.charLiteral = charLiteral;
        this.number = number;
        this.lineComment = lineComment;
        this.blockComment = blockComment;
        this.javadoc = javadoc;
        this.magicBackground = magicBackground;
        this.magicForeground = magicForeground;
        this.operator = operator;
        this.punctuation = punctuation;
        this.invalid = invalid;
        this.lineHighlightStripe = lineHighlightStripe;
        this.searchMatch = searchMatch;
    }

    /** IntelliJ 浅色主题。 */
    public static final EditorTheme LIGHT = new EditorTheme(
            "IDEA Light", false,
            new Color(0xFB, 0xFB, 0xFB),   // background
            new Color(0x1F, 0x1F, 0x1F),   // foreground
            new Color(0x1F, 0x1F, 0x1F),   // caret
            new Color(0xA6, 0xD3, 0xFF),   // selection
            new Color(0xF2, 0xF6, 0xFF),   // current line
            new Color(0xF7, 0xF7, 0xF7),   // gutter background
            new Color(0x99, 0x99, 0x99),   // gutter foreground
            new Color(0x2B, 0x2B, 0x2B),   // gutter current line
            new Color(0xE4, 0xE4, 0xE4),   // gutter border
            new Color(0xCB, 0xE3, 0xC8),   // matched bracket
            new Color(0xFF, 0xB4, 0xB4),   // unmatched bracket
            new Color(0x00, 0x33, 0xB3),   // keyword
            new Color(0x1F, 0x1F, 0x1F),   // identifier
            new Color(0x00, 0x00, 0x00),   // className（IDEA Light: 类名黑色）
            new Color(0x00, 0x62, 0x7A),   // method（IDEA Light: 方法调用深青）
            new Color(0x87, 0x10, 0x94),   // field（IDEA Light: 字段紫）
            new Color(0x87, 0x10, 0x94),   // constant（IDEA Light: 静态常量紫，斜体）
            new Color(0x9E, 0x88, 0x0D),   // annotation
            new Color(0x06, 0x7D, 0x17),   // string
            new Color(0x06, 0x7D, 0x17),   // text block
            new Color(0x06, 0x7D, 0x17),   // char
            new Color(0x17, 0x50, 0xEB),   // number
            new Color(0x8C, 0x8C, 0x8C),   // line comment
            new Color(0x8C, 0x8C, 0x8C),   // block comment
            new Color(0x3D, 0x5D, 0x8C),   // javadoc
            new Color(0xEF, 0xF7, 0xFF),   // magic background
            new Color(0x2E, 0x5B, 0x9E),   // magic foreground
            new Color(0x1F, 0x1F, 0x1F),   // operator
            new Color(0x1F, 0x1F, 0x1F),   // punctuation
            new Color(0xD0, 0x00, 0x00),   // invalid
            new Color(0xF2, 0xF6, 0xFF),   // line highlight stripe
            new Color(0xFF, 0xF2, 0x9E));  // search match

    /** Darcula 风格深色主题。 */
    public static final EditorTheme DARK = new EditorTheme(
            "Darcula", true,
            new Color(0x2B, 0x2B, 0x2B),
            new Color(0xA9, 0xB7, 0xC6),
            new Color(0xA9, 0xB7, 0xC6),
            new Color(0x21, 0x46, 0x6E),
            new Color(0x32, 0x32, 0x32),
            new Color(0x31, 0x33, 0x35),
            new Color(0x60, 0x63, 0x66),
            new Color(0xA9, 0xB7, 0xC6),
            new Color(0x40, 0x40, 0x40),
            new Color(0x3D, 0x5A, 0x30),
            new Color(0x7F, 0x33, 0x33),
            new Color(0xCC, 0x78, 0x32),
            new Color(0xA9, 0xB7, 0xC6),
            new Color(0xA9, 0xB7, 0xC6),
            new Color(0xFF, 0xC6, 0x6D),
            new Color(0x98, 0x76, 0xAA),
            new Color(0x98, 0x76, 0xAA),
            new Color(0xBB, 0xA0, 0x3C),
            new Color(0x6A, 0x87, 0x59),
            new Color(0x6A, 0x87, 0x59),
            new Color(0x6A, 0x87, 0x59),
            new Color(0x68, 0x97, 0xBB),
            new Color(0x7A, 0x7A, 0x7A),
            new Color(0x7A, 0x7A, 0x7A),
            new Color(0x62, 0x93, 0xBB),
            new Color(0x2E, 0x38, 0x4A),
            new Color(0x9F, 0xB8, 0xE0),
            new Color(0xA9, 0xB7, 0xC6),
            new Color(0xA9, 0xB7, 0xC6),
            new Color(0xE0, 0x6C, 0x75),
            new Color(0x32, 0x32, 0x32),
            new Color(0x4B, 0x5C, 0x3F));

    private static EditorTheme current = LIGHT;

    public static EditorTheme current() {
        return current;
    }

    public static void setCurrent(EditorTheme theme) {
        current = theme == null ? LIGHT : theme;
    }

    /** 按设置初始化当前主题。 */
    public static void initFromSettings() {
        String name = Settings.get().getString("editor.theme", "light");
        current = "dark".equalsIgnoreCase(name) ? DARK : LIGHT;
    }

    public static EditorTheme byName(String name) {
        return "dark".equalsIgnoreCase(name) ? DARK : LIGHT;
    }

    // ------------------------------------------------------------------ 字体

    private static final Set<String> MONO_CANDIDATES = new HashSet<String>(Arrays.asList(
            "JetBrains Mono", "Cascadia Code", "Cascadia Mono", "Consolas", "Menlo",
            "DejaVu Sans Mono", "Source Code Pro", "Fira Code", "Monospaced"));

    /**
     * 选择一个当前系统真正存在的等宽字体，避免中文环境下出现方块字。
     */
    public static String resolveMonoFamily(String preferred) {
        Set<String> available = new HashSet<String>();
        try {
            Font[] fonts = GraphicsEnvironment.getLocalGraphicsEnvironment().getAllFonts();
            for (Font f : fonts) {
                available.add(f.getFamily());
            }
        } catch (RuntimeException ignored) {
            // 无图形环境（例如自检）时直接返回首选
        }
        if (preferred != null && !preferred.isEmpty() && available.contains(preferred)) {
            return preferred;
        }
        for (String candidate : MONO_CANDIDATES) {
            if (available.contains(candidate)) {
                return candidate;
            }
        }
        return preferred == null || preferred.isEmpty() ? "Monospaced" : preferred;
    }

    /** 编辑器正文等宽字体。 */
    public static Font editorFont() {
        Settings s = Settings.get();
        String family = resolveMonoFamily(s.getString("editor.font.family", "Consolas"));
        int size = s.getInt("editor.font.size", Settings.DEFAULT_FONT_SIZE);
        return new Font(family, Font.PLAIN, Math.max(9, Math.min(48, size)));
    }

    /** 界面字体（中文优先使用系统 UI 字体）。 */
    public static Font uiFont(int style, int size) {
        String os = System.getProperty("os.name", "").toLowerCase();
        String family = os.contains("win") ? "Microsoft YaHei UI" : "SansSerif";
        Font f = new Font(family, style, size);
        if (!f.getFamily().equalsIgnoreCase(family)) {
            f = new Font("Dialog", style, size);
        }
        return f;
    }

    /** 高亮用的颜色映射。 */
    public Color colorFor(com.xiaobai.ide.editor.lang.TokenType type) {
        switch (type) {
            case KEYWORD:
                return keyword;
            case ANNOTATION:
                return annotation;
            case STRING:
                return string;
            case TEXT_BLOCK:
                return textBlock;
            case CHAR:
                return charLiteral;
            case NUMBER:
                return number;
            case LINE_COMMENT:
                return lineComment;
            case BLOCK_COMMENT:
                return blockComment;
            case JAVADOC:
                return javadoc;
            case MAGIC_COMMENT:
                return magicForeground;
            case OPERATOR:
                return operator;
            case PUNCTUATION:
                return punctuation;
            case INVALID:
                return invalid;
            case CLASS_NAME:
                return className;
            case METHOD:
                return method;
            case FIELD:
                return field;
            case CONSTANT:
                return constant;
            case IDENTIFIER:
            default:
                return identifier;
        }
    }
}
