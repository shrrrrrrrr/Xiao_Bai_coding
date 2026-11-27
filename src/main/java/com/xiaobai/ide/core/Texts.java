package com.xiaobai.ide.core;

import java.util.ArrayList;
import java.util.List;

/**
 * 纯文本处理工具，全部与 Swing 无关，方便单元自检。
 */
public final class Texts {

    private Texts() {
    }

    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public static String nvl(String s, String def) {
        return s == null ? def : s;
    }

    /** 计算文本行数（末尾换行不算新行）。 */
    public static int lineCount(String text) {
        if (text == null || text.isEmpty()) {
            return 1;
        }
        int count = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                count++;
            }
        }
        if (text.charAt(text.length() - 1) == '\n') {
            count--;
        }
        return Math.max(1, count);
    }

    /** 行首偏移（0 基）。 */
    public static int lineStartOffset(String text, int line) {
        int offset = 0;
        for (int i = 1; i < line; i++) {
            int idx = text.indexOf('\n', offset);
            if (idx < 0) {
                return offset;
            }
            offset = idx + 1;
        }
        return offset;
    }

    /** 行尾偏移（不含换行符）。 */
    public static int lineEndOffset(String text, int line) {
        int start = lineStartOffset(text, line);
        int idx = text.indexOf('\n', start);
        return idx < 0 ? text.length() : idx;
    }

    /** 给定偏移量所在行号（1 基）。 */
    public static int lineOfOffset(String text, int offset) {
        int line = 1;
        int limit = Math.min(offset, text.length());
        for (int i = 0; i < limit; i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    /** 给定偏移量所在行首与行尾。 */
    public static int[] lineRange(String text, int offset) {
        int start = offset;
        while (start > 0 && text.charAt(start - 1) != '\n') {
            start--;
        }
        int end = offset;
        while (end < text.length() && text.charAt(end) != '\n') {
            end++;
        }
        return new int[]{start, end};
    }

    /** 取行文本（1 基）。 */
    public static String lineAt(String text, int line) {
        int start = lineStartOffset(text, line);
        int end = lineEndOffset(text, line);
        return start >= text.length() ? "" : text.substring(start, Math.min(end, text.length()));
    }

    /** 行首空白。 */
    public static String indentOf(String line) {
        int i = 0;
        while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) {
            i++;
        }
        return line.substring(0, i);
    }

    /** 统计 tab 与空格混合时的可视列数（tab 按 tabSize 展开）。 */
    public static int visualColumn(String line, int tabSize) {
        int col = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\t') {
                col += tabSize - (col % tabSize);
            } else {
                col++;
            }
        }
        return col;
    }

    /** 把行首缩进统一展开为空格。 */
    public static String normalizeIndent(String indent, int tabSize) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < indent.length(); i++) {
            char c = indent.charAt(i);
            if (c == '\t') {
                int col = sb.length();
                int add = tabSize - (col % tabSize);
                for (int k = 0; k < add; k++) {
                    sb.append(' ');
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** 按行切分，保留空行。 */
    public static List<String> splitLines(String text) {
        List<String> lines = new ArrayList<String>();
        if (text == null) {
            return lines;
        }
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                int end = i;
                if (end > start && text.charAt(end - 1) == '\r') {
                    end--;
                }
                lines.add(text.substring(start, end));
                start = i + 1;
            }
        }
        lines.add(text.substring(start));
        return lines;
    }

    public static String join(List<String> lines, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                sb.append(sep);
            }
            sb.append(lines.get(i));
        }
        return sb.toString();
    }

    /** 去掉尾部空白。 */
    public static String rtrim(String s) {
        int end = s.length();
        while (end > 0 && Character.isWhitespace(s.charAt(end - 1))) {
            end--;
        }
        return s.substring(0, end);
    }

    /** 去掉首尾空白。 */
    public static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    /** 统一换行符为 \n。 */
    public static String normalizeNewlines(String s) {
        return s.replace("\r\n", "\n").replace('\r', '\n');
    }

    /** 猜一个适合显示的短文件名。 */
    public static String shortName(String path) {
        if (path == null) {
            return "";
        }
        int i = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return i < 0 ? path : path.substring(i + 1);
    }

    /** Java 标识符判定。 */
    public static boolean isJavaIdentifier(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        if (!Character.isJavaIdentifierStart(s.charAt(0))) {
            return false;
        }
        for (int i = 1; i < s.length(); i++) {
            if (!Character.isJavaIdentifierPart(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    /** 截断过长文本用于界面显示。 */
    public static String ellipsis(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, Math.max(0, max - 1)) + "…";
    }

    /** 把若干行文本按给定宽度折行（用于提示气泡）。 */
    public static List<String> wrap(String text, int width) {
        List<String> out = new ArrayList<String>();
        for (String line : splitLines(text)) {
            if (line.length() <= width) {
                out.add(line);
                continue;
            }
            int idx = 0;
            while (idx < line.length()) {
                int end = Math.min(line.length(), idx + width);
                if (end < line.length()) {
                    int space = line.lastIndexOf(' ', end);
                    if (space > idx + width / 2) {
                        end = space;
                    }
                }
                out.add(line.substring(idx, end));
                idx = end;
            }
        }
        return out;
    }
}
