package com.xiaobai.ide.editor.lang;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 手写的 Java 词法分析器。
 *
 * <p>不依赖任何第三方库，纯状态机扫描，输出带区间的 token 列表，供语法高亮、
 * 光标上下文判断（例如"当前是否在字符串/注释里"，决定 QQQ 是否展开）、
 * 以及括号匹配等服务使用。</p>
 *
 * <p>支持：关键字、标识符、注解、字符串（含转义）、文本块 {@code """}、字符、
 * 数字（十进制/十六进制/二进制/下划线/指数/后缀）、单行注释、块注释、Javadoc、
 * 魔法注释块识别、运算符与分隔符。</p>
 */
public final class JavaLexer {

    private static final Set<String> KEYWORDS = new HashSet<String>(Arrays.asList(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class",
            "const", "continue", "default", "do", "double", "else", "enum", "extends", "final",
            "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int",
            "interface", "long", "native", "new", "package", "private", "protected", "public",
            "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this",
            "throw", "throws", "transient", "try", "void", "volatile", "while", "var", "record",
            "sealed", "permits", "yield", "non-sealed"));

    private static final Set<String> LITERALS = new HashSet<String>(Arrays.asList(
            "true", "false", "null"));

    private static final String OPERATOR_CHARS = "+-*/%=<>!&|^~?:";
    private static final String PUNCT_CHARS = "(){}[];,.";

    private JavaLexer() {
    }

    /** 词法分析入口。 */
    public static List<Token> tokenize(String text) {
        List<Token> tokens = new ArrayList<Token>(Math.max(16, text.length() / 4));
        int n = text.length();
        int i = 0;
        while (i < n) {
            char c = text.charAt(i);

            // ---- 空白 ----
            if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                int start = i;
                while (i < n && isWhitespace(text.charAt(i))) {
                    i++;
                }
                tokens.add(new Token(TokenType.WHITESPACE, start, i));
                continue;
            }

            // ---- 注释 ----
            if (c == '/' && i + 1 < n) {
                char next = text.charAt(i + 1);
                if (next == '/') {
                    int start = i;
                    i += 2;
                    while (i < n && text.charAt(i) != '\n') {
                        i++;
                    }
                    tokens.add(new Token(TokenType.LINE_COMMENT, start, i));
                    continue;
                }
                if (next == '*') {
                    int start = i;
                    boolean javadoc = i + 2 < n && text.charAt(i + 2) == '*' && !(i + 3 < n && text.charAt(i + 3) == '/');
                    i += 2;
                    boolean closed = false;
                    while (i + 1 < n) {
                        if (text.charAt(i) == '*' && text.charAt(i + 1) == '/') {
                            i += 2;
                            closed = true;
                            break;
                        }
                        i++;
                    }
                    if (!closed) {
                        i = n;
                        tokens.add(new Token(TokenType.INVALID, start, i));
                        continue;
                    }
                    String body = text.substring(start, i);
                    if (MagicMarkers.isMagicBlock(body)) {
                        tokens.add(new Token(TokenType.MAGIC_COMMENT, start, i));
                    } else if (javadoc) {
                        tokens.add(new Token(TokenType.JAVADOC, start, i));
                    } else {
                        tokens.add(new Token(TokenType.BLOCK_COMMENT, start, i));
                    }
                    continue;
                }
            }

            // ---- 文本块 ----
            if (c == '"' && i + 2 < n && text.charAt(i + 1) == '"' && text.charAt(i + 2) == '"') {
                int start = i;
                i += 3;
                boolean closed = false;
                while (i + 2 < n) {
                    if (text.charAt(i) == '\\') {
                        i += 2;
                        continue;
                    }
                    if (text.charAt(i) == '"' && text.charAt(i + 1) == '"' && text.charAt(i + 2) == '"') {
                        i += 3;
                        closed = true;
                        break;
                    }
                    i++;
                }
                if (!closed) {
                    i = n;
                    tokens.add(new Token(TokenType.INVALID, start, i));
                } else {
                    tokens.add(new Token(TokenType.TEXT_BLOCK, start, i));
                }
                continue;
            }

            // ---- 字符串 ----
            if (c == '"') {
                int start = i;
                i++;
                boolean closed = false;
                while (i < n) {
                    char ch = text.charAt(i);
                    if (ch == '\\' && i + 1 < n) {
                        i += 2;
                        continue;
                    }
                    if (ch == '"') {
                        i++;
                        closed = true;
                        break;
                    }
                    if (ch == '\n') {
                        break;
                    }
                    i++;
                }
                tokens.add(new Token(closed ? TokenType.STRING : TokenType.INVALID, start, i));
                continue;
            }

            // ---- 字符 ----
            if (c == '\'') {
                int start = i;
                i++;
                boolean closed = false;
                while (i < n) {
                    char ch = text.charAt(i);
                    if (ch == '\\' && i + 1 < n) {
                        i += 2;
                        continue;
                    }
                    if (ch == '\'') {
                        i++;
                        closed = true;
                        break;
                    }
                    if (ch == '\n') {
                        break;
                    }
                    i++;
                }
                tokens.add(new Token(closed ? TokenType.CHAR : TokenType.INVALID, start, i));
                continue;
            }

            // ---- 数字 ----
            if (Character.isDigit(c) || (c == '.' && i + 1 < n && Character.isDigit(text.charAt(i + 1)))) {
                int start = i;
                i = scanNumber(text, i);
                tokens.add(new Token(TokenType.NUMBER, start, i));
                continue;
            }

            // ---- 注解 ----
            if (c == '@' && i + 1 < n && Character.isJavaIdentifierStart(text.charAt(i + 1))) {
                int start = i;
                i++;
                while (i < n && Character.isJavaIdentifierPart(text.charAt(i))) {
                    i++;
                }
                while (i + 1 < n && text.charAt(i) == '.' && Character.isJavaIdentifierStart(text.charAt(i + 1))) {
                    i++;
                    while (i < n && Character.isJavaIdentifierPart(text.charAt(i))) {
                        i++;
                    }
                }
                tokens.add(new Token(TokenType.ANNOTATION, start, i));
                continue;
            }

            // ---- 标识符 / 关键字 ----
            if (Character.isJavaIdentifierStart(c)) {
                int start = i;
                i++;
                while (i < n && Character.isJavaIdentifierPart(text.charAt(i))) {
                    i++;
                }
                String word = text.substring(start, i);
                TokenType type = KEYWORDS.contains(word) || LITERALS.contains(word)
                        ? TokenType.KEYWORD : TokenType.IDENTIFIER;
                tokens.add(new Token(type, start, i));
                continue;
            }

            // ---- 运算符 ----
            if (OPERATOR_CHARS.indexOf(c) >= 0) {
                int start = i;
                i = scanOperator(text, i);
                tokens.add(new Token(TokenType.OPERATOR, start, i));
                continue;
            }

            // ---- 分隔符 ----
            if (PUNCT_CHARS.indexOf(c) >= 0) {
                if (c == '.' && i + 2 < n && text.charAt(i + 1) == '.' && text.charAt(i + 2) == '.') {
                    tokens.add(new Token(TokenType.OPERATOR, i, i + 3));
                    i += 3;
                } else {
                    tokens.add(new Token(TokenType.PUNCTUATION, i, i + 1));
                    i++;
                }
                continue;
            }

            // ---- 其它（中文、全角符号等）----
            tokens.add(new Token(TokenType.INVALID, i, i + 1));
            i++;
        }
        return tokens;
    }

    private static boolean isWhitespace(char c) {
        return c == ' ' || c == '\t' || c == '\r' || c == '\n';
    }

    private static int scanNumber(String text, int start) {
        int n = text.length();
        int i = start;
        if (text.charAt(i) == '0' && i + 1 < n) {
            char next = Character.toLowerCase(text.charAt(i + 1));
            if (next == 'x') {
                i += 2;
                while (i < n && (isHexDigit(text.charAt(i)) || text.charAt(i) == '_')) {
                    i++;
                }
                i = scanNumberSuffix(text, i);
                return i;
            }
            if (next == 'b') {
                i += 2;
                while (i < n && (text.charAt(i) == '0' || text.charAt(i) == '1' || text.charAt(i) == '_')) {
                    i++;
                }
                i = scanNumberSuffix(text, i);
                return i;
            }
        }
        boolean dot = false;
        boolean exponent = false;
        while (i < n) {
            char ch = text.charAt(i);
            if (Character.isDigit(ch) || ch == '_') {
                i++;
            } else if (ch == '.' && !dot && !exponent) {
                // 避免把 1.toString() 或 1.. 当成小数
                if (i + 1 < n && text.charAt(i + 1) == '.') {
                    break;
                }
                dot = true;
                i++;
            } else if ((ch == 'e' || ch == 'E') && !exponent) {
                int j = i + 1;
                if (j < n && (text.charAt(j) == '+' || text.charAt(j) == '-')) {
                    j++;
                }
                if (j < n && Character.isDigit(text.charAt(j))) {
                    exponent = true;
                    i = j;
                    while (i < n && (Character.isDigit(text.charAt(i)) || text.charAt(i) == '_')) {
                        i++;
                    }
                } else {
                    break;
                }
            } else {
                break;
            }
        }
        return scanNumberSuffix(text, i);
    }

    private static int scanNumberSuffix(String text, int i) {
        int n = text.length();
        while (i < n) {
            char ch = text.charAt(i);
            if ("lLfFdD".indexOf(ch) >= 0) {
                i++;
                break;
            }
            break;
        }
        return i;
    }

    private static boolean isHexDigit(char c) {
        return Character.isDigit(c) || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
    }

    private static int scanOperator(String text, int start) {
        int n = text.length();
        String[] three = {">>>", "<<=", ">>=", "...", "->>", "==="};
        String[] two = {"->", "::", "==", "!=", "<=", ">=", "&&", "||", "++", "--", "+=", "-=",
                "*=", "/=", "%=", "&=", "|=", "^=", "<<", ">>"};
        if (start + 3 <= n) {
            String s3 = text.substring(start, start + 3);
            for (String op : three) {
                if (op.equals(s3)) {
                    return start + 3;
                }
            }
        }
        if (start + 2 <= n) {
            String s2 = text.substring(start, start + 2);
            for (String op : two) {
                if (op.equals(s2)) {
                    return start + 2;
                }
            }
        }
        return start + 1;
    }

    // ------------------------------------------------------------------ 查询辅助

    /**
     * 返回指定偏移处 token 的类型；偏移在文本末尾时返回最后一个 token 的类型。
     */
    public static TokenType typeAt(List<Token> tokens, int offset) {
        for (Token t : tokens) {
            if (t.contains(offset)) {
                return t.type;
            }
            if (offset == t.end) {
                return t.type;
            }
        }
        return TokenType.WHITESPACE;
    }

    /** 判断偏移是否处于注释中（含魔法注释）。 */
    public static boolean inComment(List<Token> tokens, int offset) {
        TokenType t = typeAt(tokens, offset);
        return t == TokenType.LINE_COMMENT || t == TokenType.BLOCK_COMMENT
                || t == TokenType.JAVADOC || t == TokenType.MAGIC_COMMENT;
    }

    /** 判断偏移是否处于字符串/字符字面量中。 */
    public static boolean inLiteral(List<Token> tokens, int offset) {
        TokenType t = typeAt(tokens, offset);
        return t == TokenType.STRING || t == TokenType.CHAR || t == TokenType.TEXT_BLOCK;
    }

    /** 判断关键字/字面量。 */
    public static boolean isKeyword(String word) {
        return KEYWORDS.contains(word) || LITERALS.contains(word);
    }
}
