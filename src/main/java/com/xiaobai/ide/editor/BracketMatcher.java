package com.xiaobai.ide.editor;

import com.xiaobai.ide.editor.lang.Token;
import com.xiaobai.ide.editor.lang.TokenType;

import java.util.List;

/**
 * 括号匹配器：{@code ()} {@code []} {@code {}} 以及 {@code <>}（仅在明显是泛型时）。
 *
 * <p>扫描时会跳过注释与字符串中的括号，因此注释里写了半个括号也不会让高亮错乱。</p>
 */
public final class BracketMatcher {

    private BracketMatcher() {
    }

    private static final String OPEN = "([{";
    private static final String CLOSE = ")]}";

    public static boolean isOpen(char c) {
        return OPEN.indexOf(c) >= 0;
    }

    public static boolean isClose(char c) {
        return CLOSE.indexOf(c) >= 0;
    }

    public static boolean isBracket(char c) {
        return isOpen(c) || isClose(c);
    }

    private static char partner(char c) {
        switch (c) {
            case '(':
                return ')';
            case ')':
                return '(';
            case '[':
                return ']';
            case ']':
                return '[';
            case '{':
                return '}';
            case '}':
                return '{';
            default:
                return c;
        }
    }

    /**
     * 找出光标处的括号对。
     *
     * @param text   全文
     * @param caret  光标偏移
     * @param tokens 词法结果（可为 null，此时不跳过注释/字符串）
     * @return {@code [开括号位置, 闭括号位置]}，未找到返回 null
     */
    public static int[] findPairAt(String text, int caret, List<Token> tokens) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        // 优先看光标右边的字符，其次左边（IntelliJ 的行为）
        if (caret < text.length() && isBracket(text.charAt(caret))) {
            int[] pair = match(text, caret, tokens);
            if (pair != null) {
                return pair;
            }
        }
        if (caret - 1 >= 0 && caret - 1 < text.length() && isBracket(text.charAt(caret - 1))) {
            return match(text, caret - 1, tokens);
        }
        return null;
    }

    /** 从 position 处的括号出发找它的配对。 */
    public static int[] match(String text, int position, List<Token> tokens) {
        if (position < 0 || position >= text.length()) {
            return null;
        }
        char c = text.charAt(position);
        if (!isBracket(c)) {
            return null;
        }
        if (isInsideNonCode(tokens, position)) {
            return null;
        }
        boolean forward = isOpen(c);
        char target = partner(c);
        int depth = 0;
        if (forward) {
            int i = position;
            while (i < text.length()) {
                i = skipNonCode(text, i, tokens);
                if (i >= text.length()) {
                    break;
                }
                char ch = text.charAt(i);
                if (ch == c) {
                    depth++;
                } else if (ch == target) {
                    depth--;
                    if (depth == 0) {
                        return new int[]{position, i};
                    }
                }
                i++;
            }
        } else {
            int i = position;
            while (i >= 0) {
                i = skipNonCodeBackward(text, i, tokens);
                if (i < 0) {
                    break;
                }
                char ch = text.charAt(i);
                if (ch == c) {
                    depth++;
                } else if (ch == target) {
                    depth--;
                    if (depth == 0) {
                        return new int[]{i, position};
                    }
                }
                i--;
            }
        }
        return null;
    }

    private static boolean isInsideNonCode(List<Token> tokens, int offset) {
        if (tokens == null) {
            return false;
        }
        for (Token t : tokens) {
            if (t.start > offset) {
                return false;
            }
            if (t.contains(offset)) {
                return isNonCode(t.type);
            }
        }
        return false;
    }

    /** 若 i 落在注释/字符串里，跳到该 token 之后。 */
    private static int skipNonCode(String text, int i, List<Token> tokens) {
        if (tokens == null) {
            return i;
        }
        for (Token t : tokens) {
            if (t.end <= i) {
                continue;
            }
            if (t.start > i) {
                return i;
            }
            if (t.contains(i) && isNonCode(t.type)) {
                return t.end;
            }
            return i;
        }
        return i;
    }

    /** 反向版本：若 i 落在注释/字符串里，跳到该 token 之前。 */
    private static int skipNonCodeBackward(String text, int i, List<Token> tokens) {
        if (tokens == null) {
            return i;
        }
        for (Token t : tokens) {
            if (t.contains(i) && isNonCode(t.type)) {
                return t.start - 1;
            }
            if (t.start > i) {
                return i;
            }
        }
        return i;
    }

    private static boolean isNonCode(TokenType type) {
        return type == TokenType.LINE_COMMENT || type == TokenType.BLOCK_COMMENT
                || type == TokenType.JAVADOC || type == TokenType.MAGIC_COMMENT
                || type == TokenType.STRING || type == TokenType.CHAR || type == TokenType.TEXT_BLOCK;
    }

    /** 判断文本的括号是否配对完整（用于"补全语句"等启发）。 */
    public static boolean isBalanced(String text) {
        int depth = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth < 0) {
                    return false;
                }
            }
        }
        return depth == 0;
    }
}
