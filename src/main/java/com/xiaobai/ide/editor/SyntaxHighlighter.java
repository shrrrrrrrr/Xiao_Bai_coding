package com.xiaobai.ide.editor;

import com.xiaobai.ide.editor.lang.JavaLexer;
import com.xiaobai.ide.editor.lang.Token;
import com.xiaobai.ide.editor.lang.TokenType;
import com.xiaobai.ide.editor.theme.EditorTheme;

import javax.swing.text.AttributeSet;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 语法高亮器：把 {@link JavaLexer} 的结果写成 {@link StyledDocument} 的字符属性。
 *
 * <p>属性集按 token 类型缓存复用（{@link SimpleAttributeSet} 是不可变共享的安全做法），
 * 因此整篇重新着色也只需要很少的临时对象。</p>
 *
 * <p>魔法注释块（QQQ/SSS/TTT 生成的）额外加一层浅色底纹，让"这段注释会被写进实验文档"
 * 这件事一眼可见——这是本项目在视觉上的一个小心机。</p>
 */
public final class SyntaxHighlighter {

    private final StyledDocument document;
    private EditorTheme theme;
    private final Map<TokenType, AttributeSet> cache = new HashMap<TokenType, AttributeSet>();

    /** 当前文本的 token 列表，供其它功能（补全、括号匹配）复用，避免重复扫描。 */
    private List<Token> tokens;

    public SyntaxHighlighter(StyledDocument document, EditorTheme theme) {
        this.document = document;
        this.theme = theme;
        rebuildStyles();
    }

    public void setTheme(EditorTheme theme) {
        this.theme = theme;
        rebuildStyles();
    }

    public EditorTheme getTheme() {
        return theme;
    }

    private void rebuildStyles() {
        cache.clear();
        for (TokenType type : TokenType.values()) {
            SimpleAttributeSet attrs = new SimpleAttributeSet();
            StyleConstants.setForeground(attrs, theme.colorFor(type));
            switch (type) {
                case KEYWORD:
                    StyleConstants.setBold(attrs, true);
                    break;
                case METHOD:
                    // IDEA 里方法调用略加粗，视觉上更"跳"
                    StyleConstants.setBold(attrs, false);
                    break;
                case CONSTANT:
                    StyleConstants.setItalic(attrs, true);
                    break;
                case LINE_COMMENT:
                case BLOCK_COMMENT:
                case JAVADOC:
                    StyleConstants.setItalic(attrs, true);
                    break;
                case MAGIC_COMMENT:
                    if (!Boolean.getBoolean("xb.nomagicbg")) {
                        StyleConstants.setBackground(attrs, theme.magicBackground);
                    }
                    break;
                default:
                    break;
            }
            if (type == TokenType.INVALID) {
                StyleConstants.setUnderline(attrs, true);
            }
            cache.put(type, attrs);
        }
    }

    /**
     * 全文重新着色。调用方（{@link JavaEditor}）负责防抖。
     */
    public void highlight() {
        String text;
        try {
            text = document.getText(0, document.getLength());
        } catch (javax.swing.text.BadLocationException e) {
            return;
        }
        tokens = JavaLexer.tokenize(text);
        if (Boolean.getBoolean("xb.nohl")) {
            // 诊断开关：完全不上色，用于判断"文字不显示"是否由属性引起
            return;
        }
        // 先整体重置为默认样式，再按 token 上色；重置范围覆盖全文，避免残留旧属性
        SimpleAttributeSet base = new SimpleAttributeSet();
        StyleConstants.setForeground(base, theme.foreground);
        StyleConstants.setBackground(base, theme.background);
        StyleConstants.setBold(base, false);
        StyleConstants.setItalic(base, false);
        StyleConstants.setUnderline(base, false);
        document.setCharacterAttributes(0, document.getLength(), base, true);

        for (Token token : tokens) {
            if (token.type == TokenType.WHITESPACE) {
                continue;
            }
            AttributeSet attrs = cache.get(token.type);
            if (attrs == null) {
                continue;
            }
            document.setCharacterAttributes(token.start, token.length(), attrs, true);
        }
    }

    /** 最近一次高亮得到的 token 列表（可能为 null）。 */
    public List<Token> getTokens() {
        return tokens;
    }

    /** 供外部（如魔法注释同步）强制刷新。 */
    public void invalidate() {
        tokens = null;
    }

    /** 便捷方法：把主题前景色用于某个区间（查找高亮等）。 */
    public void applyBackground(int start, int length, Color color) {
        SimpleAttributeSet attrs = new SimpleAttributeSet();
        StyleConstants.setBackground(attrs, color);
        document.setCharacterAttributes(start, length, attrs, false);
    }
}
