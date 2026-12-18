package com.xiaobai.ide.editor.lang;

import com.xiaobai.ide.core.Texts;

import java.util.List;

/**
 * 魔法注释标记（QQQ / SSS / TTT）的常量与识别规则。
 *
 * <p>它们被 Java 词法分析器识别为 {@link TokenType#MAGIC_COMMENT}，从而在编辑器里
 * 以"注释 + 浅色底纹"的形态显示；同时又会被 {@code com.xiaobai.ide.magic} 包解析成
 * 结构化的实验文档内容。</p>
 *
 * <pre>
 * QQQ 生成：            SSS 生成：                      TTT 生成：
 * /*                    /*                             /*
 * ## Question         重点难点及解决方案：              心得：
 * *&#47;                  *&#47;                            *&#47;
 * </pre>
 */
public final class MagicMarkers {

    /** 触发键：实验文档小节。 */
    public static final String QQQ = "QQQ";
    /** 触发键：重点难点及解决方案。 */
    public static final String SSS = "SSS";
    /** 触发键：实验心得及总结。 */
    public static final String TTT = "TTT";

    /** Markdown 小节标题前缀。 */
    public static final String QUESTION_PREFIX = "## Question";

    /** Word 报告"重点难点及解决方案"栏目名（与模板单元格文字一致）。 */
    public static final String REPORT_DIFFICULTY_LABEL = "实验中的重点难点及解决方案";
    /** Word 报告"实验心得及总结"栏目名。 */
    public static final String REPORT_SUMMARY_LABEL = "实验心得及总结";

    /** 注释体内标识"重点难点"的标题行。 */
    public static final String DIFFICULTY_HEADER = "重点难点及解决方案：";
    /** 注释体内标识"心得"的标题行。 */
    public static final String SUMMARY_HEADER = "心得：";

    private MagicMarkers() {
    }

    /**
     * 判断一个块注释文本是否属于魔法注释块。
     *
     * @param blockComment 形如 {@code /* ... *}{@code /} 的完整注释文本
     */
    public static boolean isMagicBlock(String blockComment) {
        String inner = innerText(blockComment);
        if (Texts.isBlank(inner)) {
            return false;
        }
        String first = firstMeaningfulLine(inner);
        return isQuestionHeader(first) || isDifficultyHeader(first) || isSummaryHeader(first);
    }

    /** 去掉注释定界符，返回内部文本。 */
    public static String innerText(String blockComment) {
        if (blockComment == null) {
            return "";
        }
        String s = blockComment;
        if (s.startsWith("/*")) {
            s = s.substring(2);
        }
        if (s.endsWith("*/")) {
            s = s.substring(0, s.length() - 2);
        }
        return s;
    }

    /** 内部文本中第一行有内容的行（去掉行首空白与 {@code *} 前缀）。 */
    public static String firstMeaningfulLine(String inner) {
        for (String line : inner.split("\n", -1)) {
            String clean = cleanLine(line);
            if (!clean.isEmpty()) {
                return clean;
            }
        }
        return "";
    }

    /** 去掉行首空白和可选的 {@code *} 注释星号。 */
    public static String cleanLine(String line) {
        String s = line == null ? "" : line;
        int i = 0;
        while (i < s.length() && (s.charAt(i) == ' ' || s.charAt(i) == '\t')) {
            i++;
        }
        if (i < s.length() && s.charAt(i) == '*') {
            i++;
            if (i < s.length() && s.charAt(i) == ' ') {
                i++;
            }
        }
        return Texts.rtrim(s.substring(i));
    }

    /** {@code ## Question 3} → 3；不匹配返回 -1。 */
    public static int parseQuestionNumber(String line) {
        String clean = cleanLine(line);
        if (!clean.startsWith(QUESTION_PREFIX)) {
            return -1;
        }
        String rest = clean.substring(QUESTION_PREFIX.length()).trim();
        if (rest.isEmpty()) {
            return -1;
        }
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < rest.length(); i++) {
            char c = rest.charAt(i);
            if (Character.isDigit(c)) {
                digits.append(c);
            } else if (digits.length() > 0) {
                break;
            } else if (c == ' ' || c == '.' || c == ':') {
                continue;
            } else {
                return -1;
            }
        }
        if (digits.length() == 0) {
            return -1;
        }
        try {
            return Integer.parseInt(digits.toString());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static boolean isQuestionHeader(String line) {
        return parseQuestionNumber(line) >= 0;
    }

    public static boolean isDifficultyHeader(String line) {
        String clean = cleanLine(line);
        return clean.startsWith(DIFFICULTY_HEADER) || clean.startsWith("重点难点及解决方案");
    }

    public static boolean isSummaryHeader(String line) {
        String clean = cleanLine(line);
        return clean.equals("心得：") || clean.equals("心得:") || clean.startsWith("心得：")
                || clean.startsWith("心得:") || clean.startsWith("实验心得");
    }

    /** QQQ 展开后的模板（caret 位置见 {@link #QQQ_CARET_IN_TEMPLATE}）。 */
    public static final String QQQ_TEMPLATE = "/*\n" + QUESTION_PREFIX + " \n*/";
    /** QQQ 模板中光标应落的位置（"Question " 之后）。 */
    public static final int QQQ_CARET_IN_TEMPLATE = QQQ_TEMPLATE.indexOf(QUESTION_PREFIX) + QUESTION_PREFIX.length() + 1;

    /** SSS 展开后的模板。 */
    public static final String SSS_TEMPLATE = "/*\n" + DIFFICULTY_HEADER + "\n*/";
    /** SSS 模板中光标位置（标题行末尾）。 */
    public static final int SSS_CARET_IN_TEMPLATE = SSS_TEMPLATE.indexOf("\n*/");

    /** TTT 展开后的模板。 */
    public static final String TTT_TEMPLATE = "/*\n" + SUMMARY_HEADER + "\n*/";
    /** TTT 模板中光标位置。 */
    public static final int TTT_CARET_IN_TEMPLATE = TTT_TEMPLATE.indexOf("\n*/");

    /** 把若干 token 中的魔法块挑出来（调试/测试用）。 */
    public static int countMagicBlocks(List<Token> tokens) {
        int n = 0;
        for (Token t : tokens) {
            if (t.type == TokenType.MAGIC_COMMENT) {
                n++;
            }
        }
        return n;
    }

    /** 判断某个 token 是否属于"会被写进实验文档"的魔法注释。 */
    public static boolean isMagicToken(Token token) {
        return token != null && token.type == TokenType.MAGIC_COMMENT;
    }
}
