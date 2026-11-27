package com.xiaobai.ide.editor;

import com.xiaobai.ide.core.Texts;

import java.util.ArrayList;
import java.util.List;

/**
 * 编辑命令集合：所有"像 IDE 一样工作"的文本操作都在这里实现。
 *
 * <p>把它们写成静态方法而不是塞进 {@link JavaEditor}，是为了：</p>
 * <ul>
 *   <li>纯文本逻辑可独立测试（自检程序直接调用，不需要图形环境）；</li>
 *   <li>快捷键动作、右键菜单、工具栏按钮复用同一份实现。</li>
 * </ul>
 */
public final class EditorCommands {

    private EditorCommands() {
    }

    // ================================================================== 行注释

    /** Ctrl+/ ：切换选中行（或当前行）的行注释。 */
    public static void toggleLineComment(JavaEditor editor) {
        String text = editor.getText();
        int[] range = selectedLineRange(editor);
        int start = range[0];
        int end = range[1];
        String block = text.substring(start, end);
        List<String> lines = Texts.splitLines(block);

        boolean allCommented = true;
        boolean anyContent = false;
        for (String line : lines) {
            if (Texts.isBlank(line)) {
                continue;
            }
            anyContent = true;
            if (!Texts.trim(line).startsWith("//")) {
                allCommented = false;
                break;
            }
        }
        if (!anyContent) {
            return;
        }

        String minIndent = null;
        if (!allCommented) {
            for (String line : lines) {
                if (Texts.isBlank(line)) {
                    continue;
                }
                String indent = Texts.indentOf(line);
                if (minIndent == null || indent.length() < minIndent.length()) {
                    minIndent = indent;
                }
            }
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (i > 0) {
                sb.append('\n');
            }
            if (Texts.isBlank(line)) {
                sb.append(line);
                continue;
            }
            if (allCommented) {
                int idx = line.indexOf("//");
                String before = line.substring(0, idx);
                String after = line.substring(idx + 2);
                if (after.startsWith(" ")) {
                    after = after.substring(1);
                }
                sb.append(before).append(after);
            } else {
                int indentLen = minIndent == null ? 0 : Math.min(minIndent.length(), Texts.indentOf(line).length());
                sb.append(line, 0, indentLen).append("// ").append(line.substring(indentLen));
            }
        }
        editor.replaceRange(start, end, sb.toString());
        if (end > start) {
            editor.select(start, start + sb.length());
        }
    }

    // ================================================================== 块注释

    /** Ctrl+Shift+/ ：块注释切换。 */
    public static void toggleBlockComment(JavaEditor editor) {
        String text = editor.getText();
        int selStart = editor.getSelectionStart();
        int selEnd = editor.getSelectionEnd();
        if (selStart == selEnd) {
            // 无选中：在光标所在行首尾包裹
            int lineStart = Texts.lineStartOffset(text, Texts.lineOfOffset(text, selStart));
            int lineEnd = Texts.lineEndOffset(text, Texts.lineOfOffset(text, selStart));
            String line = text.substring(lineStart, lineEnd);
            String trimmed = line.trim();
            if (trimmed.startsWith("/*") && trimmed.endsWith("*/")) {
                int open = line.indexOf("/*");
                int close = line.lastIndexOf("*/");
                String inner = line.substring(open + 2, close);
                editor.replaceRange(lineStart, lineEnd, line.substring(0, open) + inner + line.substring(close + 2));
            } else {
                String indent = Texts.indentOf(line);
                editor.replaceRange(lineStart, lineEnd, indent + "/*" + line.substring(indent.length()) + "*/");
            }
            return;
        }
        String selected = text.substring(selStart, selEnd);
        String trimmed = selected.trim();
        if (trimmed.startsWith("/*") && trimmed.endsWith("*/")) {
            int open = selected.indexOf("/*");
            int close = selected.lastIndexOf("*/");
            String inner = selected.substring(open + 2, close);
            if (inner.startsWith(" ") && inner.endsWith(" ")) {
                inner = inner.substring(1, inner.length() - 1);
            }
            editor.replaceRange(selStart, selEnd, inner);
            editor.select(selStart, selStart + inner.length());
        } else {
            String wrapped = "/*" + selected + "*/";
            editor.replaceRange(selStart, selEnd, wrapped);
            editor.select(selStart, selStart + wrapped.length());
        }
    }

    // ================================================================== 行操作

    /** Ctrl+D ：复制当前行/选中行到下一行。 */
    public static void duplicateLine(JavaEditor editor) {
        String text = editor.getText();
        int[] range = selectedLineRange(editor);
        int start = range[0];
        int end = range[1];
        String block = text.substring(start, end);
        String insertion = "\n" + block;
        int insertAt = end;
        editor.beginCompound();
        try {
            if (insertAt >= text.length()) {
                // 文件末尾没有换行，补一个
                editor.replaceRange(insertAt, insertAt, "\n" + block);
            } else {
                editor.replaceRange(insertAt, insertAt, insertion);
            }
            int newCaret = editor.getCaretPosition() + insertion.length();
            editor.setCaretPosition(Math.min(newCaret, editor.getDocument().getLength()));
        } finally {
            editor.endCompound();
        }
        // 让复制出来的那一段被选中，符合 IntelliJ 的行为
        int selStart = Math.min(start + insertion.length(), editor.getDocument().getLength());
        if (range[2] == range[3]) {
            editor.setCaretPosition(selStart);
        } else {
            editor.select(selStart, Math.min(selStart + block.length(), editor.getDocument().getLength()));
        }
    }

    /** Ctrl+Y ：删除当前行/选中行。 */
    public static void deleteLine(JavaEditor editor) {
        String text = editor.getText();
        boolean hasSelection = editor.getSelectionStart() != editor.getSelectionEnd();
        if (hasSelection) {
            editor.replaceRange(editor.getSelectionStart(), editor.getSelectionEnd(), "");
            return;
        }
        int[] range = selectedLineRange(editor);
        int start = range[0];
        int end = range[1];
        int endWithNewline = end;
        if (endWithNewline < text.length() && text.charAt(endWithNewline) == '\n') {
            endWithNewline++;
        } else if (start > 0) {
            start--;
        }
        editor.replaceRange(start, endWithNewline, "");
    }

    /** Alt+Shift+↑/↓ ：上移/下移当前行或选中行。 */
    public static void moveLines(JavaEditor editor, boolean up) {
        String text = editor.getText();
        int[] range = selectedLineRange(editor);
        int blockStart = range[0];
        int blockEnd = range[1];
        int firstLine = range[2];
        int lastLine = range[3];
        String block = text.substring(blockStart, blockEnd);

        if (up) {
            if (firstLine <= 1) {
                return;
            }
            int prevStart = Texts.lineStartOffset(text, firstLine - 1);
            int prevEnd = Texts.lineEndOffset(text, firstLine - 1);
            String prevLine = text.substring(prevStart, prevEnd);
            String replacement = block + "\n" + prevLine;
            int caretShift = -(prevLine.length() + 1);
            int selS = editor.getSelectionStart();
            int selE = editor.getSelectionEnd();
            editor.beginCompound();
            try {
                editor.replaceRange(prevStart, blockEnd, replacement);
                editor.select(Math.max(0, selS + caretShift), Math.max(0, selE + caretShift));
            } finally {
                editor.endCompound();
            }
        } else {
            if (lastLine >= Texts.lineCount(text)) {
                return;
            }
            int nextStart = Texts.lineStartOffset(text, lastLine + 1);
            int nextEnd = Texts.lineEndOffset(text, lastLine + 1);
            if (nextEnd <= nextStart) {
                return;
            }
            String nextLine = text.substring(nextStart, nextEnd);
            String replacement = nextLine + "\n" + block;
            int caretShift = nextLine.length() + 1;
            int selS = editor.getSelectionStart();
            int selE = editor.getSelectionEnd();
            editor.beginCompound();
            try {
                editor.replaceRange(blockStart, nextEnd, replacement);
                editor.select(Math.min(selS + caretShift, editor.getDocument().getLength()),
                        Math.min(selE + caretShift, editor.getDocument().getLength()));
            } finally {
                editor.endCompound();
            }
        }
    }

    /** Ctrl+Shift+J ：把下一行合并到当前行。 */
    public static void joinLines(JavaEditor editor) {
        String text = editor.getText();
        int line = Texts.lineOfOffset(text, editor.getSelectionStart());
        int lineEnd = Texts.lineEndOffset(text, line);
        if (lineEnd >= text.length()) {
            return;
        }
        int nextStart = lineEnd + 1;
        int nextEnd = Texts.lineEndOffset(text, line + 1);
        String next = Texts.trim(text.substring(nextStart, nextEnd));
        if (next.isEmpty()) {
            editor.replaceRange(lineEnd, nextStart, "");
            return;
        }
        String joiner = Texts.rtrim(text.substring(Texts.lineStartOffset(text, line), lineEnd)).endsWith(";") ? " " : " ";
        editor.replaceRange(lineEnd, nextStart, joiner);
    }

    /** Ctrl+Shift+U ：大小写切换。 */
    public static void toggleCase(JavaEditor editor) {
        String text = editor.getText();
        int selStart = editor.getSelectionStart();
        int selEnd = editor.getSelectionEnd();
        if (selStart == selEnd) {
            // 无选中：切换光标所在单词
            int[] word = wordRange(text, selStart);
            if (word == null) {
                return;
            }
            selStart = word[0];
            selEnd = word[1];
        }
        String selected = text.substring(selStart, selEnd);
        StringBuilder sb = new StringBuilder(selected.length());
        for (int i = 0; i < selected.length(); i++) {
            char c = selected.charAt(i);
            sb.append(Character.isUpperCase(c) ? Character.toLowerCase(c) : Character.toUpperCase(c));
        }
        editor.replaceRange(selStart, selEnd, sb.toString());
        editor.select(selStart, selEnd);
    }

    // ================================================================== 输入增强

    /** 智能回车：自动缩进、大括号展开、注释行续行。 */
    public static void smartEnter(JavaEditor editor) {
        String text = editor.getText();
        int caret = editor.getSelectionStart();
        if (editor.getSelectionStart() != editor.getSelectionEnd()) {
            editor.replaceRange(editor.getSelectionStart(), editor.getSelectionEnd(), "");
            caret = editor.getCaretPosition();
        }
        int lineStart = Texts.lineStartOffset(text, Texts.lineOfOffset(text, caret));
        String beforeCaret = text.substring(lineStart, caret);
        String indent = Texts.indentOf(beforeCaret);
        String trimmed = beforeCaret.trim();
        int tab = editor.getTabSize();
        String unit = spaces(tab);
        int caretLine = Texts.lineOfOffset(text, caret);
        int lineEnd = Texts.lineEndOffset(text, caretLine);
        String afterCaret = text.substring(caret, Math.min(lineEnd, text.length()));

        // 1) 行尾是 { ：缩进增加一级，如果下一行是 } 再补一行
        if (trimmed.endsWith("{")) {
            String inner = indent + unit;
            String closingNext = afterCaret.trim().startsWith("}") ? indent : null;
            if (closingNext != null) {
                String insert = "\n" + inner + "\n" + closingNext;
                editor.replaceRange(caret, caret, insert);
                editor.setCaretPosition(caret + 1 + inner.length());
            } else {
                String insert = "\n" + inner;
                editor.replaceRange(caret, caret, insert);
                editor.setCaretPosition(caret + insert.length());
            }
            return;
        }

        // 2) 注释行续行：// 或 *
        if (trimmed.startsWith("//")) {
            String insert = "\n" + indent + "// ";
            editor.replaceRange(caret, caret, insert);
            editor.setCaretPosition(caret + insert.length());
            return;
        }
        if (trimmed.startsWith("*") && !trimmed.startsWith("*/")) {
            String insert = "\n" + indent + "* ";
            editor.replaceRange(caret, caret, insert);
            editor.setCaretPosition(caret + insert.length());
            return;
        }

        // 3) 默认：沿用当前行缩进；若上一行以 ( 结尾再加一级
        String extra = trimmed.endsWith("(") || trimmed.endsWith(",") ? unit : "";
        String insert = "\n" + indent + extra;
        editor.replaceRange(caret, caret, insert);
        editor.setCaretPosition(caret + insert.length());
    }

    /** Shift+Enter：在当前行上方新起一行，光标留在新行。 */
    public static void newlineBefore(JavaEditor editor) {
        String text = editor.getText();
        int caret = editor.getSelectionStart();
        int lineStart = Texts.lineStartOffset(text, Texts.lineOfOffset(text, caret));
        String line = Texts.lineAt(text, Texts.lineOfOffset(text, caret));
        String indent = Texts.indentOf(line);
        editor.beginCompound();
        try {
            editor.replaceRange(lineStart, lineStart, indent + "\n");
            editor.setCaretPosition(lineStart + indent.length());
        } finally {
            editor.endCompound();
        }
    }

    /** 键入自动闭合的括号/引号。 */
    public static void handleTypedCharacter(JavaEditor editor, char typed) {
        String text = editor.getText();
        int selStart = editor.getSelectionStart();
        int selEnd = editor.getSelectionEnd();

        // 有选中内容时，用配对符号包裹选区（IntelliJ 行为）
        if (selStart != selEnd) {
            char close = closingFor(typed);
            if (close != 0) {
                String selected = text.substring(selStart, selEnd);
                editor.beginCompound();
                try {
                    editor.replaceRange(selStart, selEnd, typed + selected + close);
                    editor.select(selStart + 1, selStart + 1 + selected.length());
                } finally {
                    editor.endCompound();
                }
                return;
            }
            editor.replaceRange(selStart, selEnd, String.valueOf(typed));
            return;
        }

        // 输入右括号时，如果紧跟相同字符则直接跳过（type-over）
        if (isClosing(typed) && selStart < text.length() && text.charAt(selStart) == typed) {
            editor.setCaretPosition(selStart + 1);
            return;
        }

        if (!com.xiaobai.ide.core.Settings.get().getBoolean("editor.auto.closeBrackets", true)) {
            editor.replaceRange(selStart, selStart, String.valueOf(typed));
            return;
        }

        char close = closingFor(typed);
        if (close != 0) {
            editor.beginCompound();
            try {
                editor.replaceRange(selStart, selStart, typed + "" + close);
                editor.setCaretPosition(selStart + 1);
            } finally {
                editor.endCompound();
            }
            return;
        }

        // 输入 } 时自动对齐到块首缩进
        if (typed == '}') {
            int lineStart = Texts.lineStartOffset(text, Texts.lineOfOffset(text, selStart));
            String beforeOnLine = text.substring(lineStart, selStart);
            if (beforeOnLine.trim().isEmpty()) {
                int targetCol = Math.max(0, beforeOnLine.length() - editor.getTabSize());
                String newIndent = spaces(targetCol);
                editor.replaceRange(lineStart, selStart, newIndent);
                editor.setCaretPosition(lineStart + newIndent.length());
            }
            editor.replaceRange(editor.getCaretPosition(), editor.getCaretPosition(), "}");
            return;
        }

        editor.replaceRange(selStart, selStart, String.valueOf(typed));
    }

    private static boolean isClosing(char c) {
        return c == ')' || c == ']' || c == '}' || c == '"' || c == '\'';
    }

    private static char closingFor(char c) {
        switch (c) {
            case '(':
                return ')';
            case '[':
                return ']';
            case '{':
                return '}';
            case '"':
                return '"';
            case '\'':
                return '\'';
            default:
                return 0;
        }
    }

    // ================================================================== 缩进

    /** Tab：选区多行则整体缩进，否则插入到下一个制表位。 */
    public static void indent(JavaEditor editor) {
        String text = editor.getText();
        int selStart = editor.getSelectionStart();
        int selEnd = editor.getSelectionEnd();
        int tab = editor.getTabSize();
        if (selStart != selEnd) {
            int[] range = selectedLineRange(editor);
            List<String> lines = Texts.splitLines(text.substring(range[0], range[1]));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.size(); i++) {
                if (i > 0) {
                    sb.append('\n');
                }
                String line = lines.get(i);
                sb.append(Texts.isBlank(line) ? line : spaces(tab) + line);
            }
            editor.replaceRange(range[0], range[1], sb.toString());
            editor.select(range[0], range[0] + sb.length());
            return;
        }
        int lineStart = Texts.lineStartOffset(text, Texts.lineOfOffset(text, selStart));
        int col = selStart - lineStart;
        int add = tab - (col % tab);
        editor.replaceRange(selStart, selStart, spaces(add));
    }

    /** Shift+Tab：反缩进。 */
    public static void unindent(JavaEditor editor) {
        String text = editor.getText();
        int[] range = selectedLineRange(editor);
        List<String> lines = Texts.splitLines(text.substring(range[0], range[1]));
        int tab = editor.getTabSize();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            String line = lines.get(i);
            int remove = 0;
            while (remove < line.length() && remove < tab && line.charAt(remove) == ' ') {
                remove++;
            }
            if (remove == 0 && !line.isEmpty() && line.charAt(0) == '\t') {
                remove = 1;
            }
            sb.append(line.substring(remove));
        }
        editor.replaceRange(range[0], range[1], sb.toString());
        editor.select(range[0], range[0] + sb.length());
    }

    // ================================================================== 格式化

    /** Ctrl+Alt+L ：简单重排缩进（只调整行首空白，不改动代码本身）。 */
    public static void reformat(JavaEditor editor) {
        String text = editor.getText();
        List<String> lines = Texts.splitLines(text);
        int tab = editor.getTabSize();
        int depth = 0;
        StringBuilder sb = new StringBuilder();
        boolean inBlockComment = false;
        int caretLine = Texts.lineOfOffset(text, editor.getSelectionStart());
        int caretCol = editor.getSelectionStart() - Texts.lineStartOffset(text, caretLine);

        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i);
            String trimmed = raw.trim();
            if (i > 0) {
                sb.append('\n');
            }
            if (trimmed.isEmpty()) {
                continue;
            }
            if (inBlockComment) {
                sb.append(trimmed.startsWith("*") ? spaces(depth * tab) + " " + trimmed : spaces(depth * tab) + trimmed);
                if (trimmed.contains("*/")) {
                    inBlockComment = false;
                }
                continue;
            }
            int leadingClosers = 0;
            for (int k = 0; k < trimmed.length(); k++) {
                char c = trimmed.charAt(k);
                if (c == '}') {
                    leadingClosers++;
                } else if (c == ' ') {
                    continue;
                } else {
                    break;
                }
            }
            int lineDepth = Math.max(0, depth - leadingClosers);
            if (trimmed.startsWith("case ") || trimmed.startsWith("default:")) {
                lineDepth = Math.max(0, lineDepth - 1);
            }
            String indent = spaces(lineDepth * tab);
            sb.append(indent).append(trimmed);

            if (trimmed.startsWith("/*") && !trimmed.contains("*/")) {
                inBlockComment = true;
            }

            // 重新计算下一行的深度
            depth = Math.max(0, depth - leadingClosers);
            for (int k = 0; k < trimmed.length(); k++) {
                char c = trimmed.charAt(k);
                if (c == '{') {
                    depth++;
                } else if (c == '}') {
                    if (k > 0 && trimmed.charAt(k - 1) != '}') {
                        depth--;
                    }
                }
            }
            depth = Math.max(0, depth);
        }
        String formatted = sb.toString();
        if (formatted.equals(text)) {
            return;
        }
        editor.replaceAllText(formatted);
        // 尽量把光标恢复到原来的行号
        String after = editor.getText();
        int target = Texts.lineStartOffset(after, Math.min(caretLine, Texts.lineCount(after)));
        editor.setCaretPosition(Math.min(after.length(), target + Math.min(caretCol, 80)));
    }

    /** 去掉行尾空白。 */
    public static void trimTrailingWhitespace(JavaEditor editor) {
        String text = editor.getText();
        List<String> lines = Texts.splitLines(text);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(Texts.rtrim(lines.get(i)));
        }
        String result = sb.toString();
        if (!result.equals(text)) {
            editor.replaceAllText(result);
        }
    }

    /** Ctrl+Shift+Enter ：补全语句（补分号）。 */
    public static void completeStatement(JavaEditor editor) {
        String text = editor.getText();
        int caret = editor.getSelectionStart();
        int lineStart = Texts.lineStartOffset(text, Texts.lineOfOffset(text, caret));
        int lineEnd = Texts.lineEndOffset(text, Texts.lineOfOffset(text, caret));
        String line = text.substring(lineStart, lineEnd);
        String trimmed = line.trim();
        if (trimmed.isEmpty()) {
            return;
        }
        char last = trimmed.charAt(trimmed.length() - 1);
        if (last == ';' || last == '{' || last == '}' || last == ':' || last == ',') {
            return;
        }
        if (Texts.trim(line).startsWith("//") || Texts.trim(line).startsWith("*")) {
            return;
        }
        editor.replaceRange(lineEnd, lineEnd, ";");
        editor.setCaretPosition(lineEnd + 1);
    }

    // ================================================================== 选择

    /** 选中当前行。 */
    public static void selectLine(JavaEditor editor) {
        String text = editor.getText();
        int[] range = selectedLineRange(editor);
        int start = range[0];
        int end = Math.min(text.length(), range[1] + 1);
        editor.select(start, end);
    }

    /** Ctrl+W ：扩大选择（词 → 行 → 全文）。 */
    public static void extendSelection(JavaEditor editor) {
        String text = editor.getText();
        int selStart = editor.getSelectionStart();
        int selEnd = editor.getSelectionEnd();
        if (selStart == selEnd) {
            int[] word = wordRange(text, selStart);
            if (word != null) {
                editor.select(word[0], word[1]);
            } else {
                selectLine(editor);
            }
            return;
        }
        int lineStart = Texts.lineStartOffset(text, Texts.lineOfOffset(text, selStart));
        int lineEnd = Texts.lineEndOffset(text, Texts.lineOfOffset(text, Math.max(selStart, selEnd - 1)));
        if (selStart == lineStart && selEnd >= lineEnd) {
            editor.select(0, text.length());
            return;
        }
        editor.select(lineStart, Math.min(text.length(), lineEnd + 1));
    }

    /** Ctrl+Shift+W ：缩小选择。 */
    public static void shrinkSelection(JavaEditor editor) {
        String text = editor.getText();
        int selStart = editor.getSelectionStart();
        int selEnd = editor.getSelectionEnd();
        if (selStart == selEnd) {
            return;
        }
        int lineStart = Texts.lineStartOffset(text, Texts.lineOfOffset(text, selStart));
        int lineEnd = Texts.lineEndOffset(text, Texts.lineOfOffset(text, Math.max(selStart, selEnd - 1)));
        if (selStart == 0 && selEnd >= text.length()) {
            editor.select(lineStart, lineEnd);
            return;
        }
        if (selStart <= lineStart && selEnd >= lineEnd) {
            int[] word = wordRange(text, lineStart);
            if (word != null) {
                editor.select(word[0], word[1]);
            } else {
                editor.setCaretPosition(selStart);
            }
            return;
        }
        editor.setCaretPosition(selStart);
    }

    // ================================================================== 工具

    /** 选中行范围：{起始偏移, 结束偏移(不含换行), 首行号, 末行号}。 */
    static int[] selectedLineRange(JavaEditor editor) {
        String text = editor.getText();
        int selStart = editor.getSelectionStart();
        int selEnd = editor.getSelectionEnd();
        int firstLine = Texts.lineOfOffset(text, selStart);
        int lastLine = Texts.lineOfOffset(text, Math.max(selStart, selEnd));
        if (selEnd > selStart && lastLine > firstLine) {
            int lastLineStart = Texts.lineStartOffset(text, lastLine);
            if (selEnd == lastLineStart) {
                lastLine--;
            }
        }
        int start = Texts.lineStartOffset(text, firstLine);
        int end = Texts.lineEndOffset(text, Math.max(firstLine, lastLine));
        if (end < start) {
            end = start;
        }
        return new int[]{start, end, firstLine, lastLine};
    }

    /** 光标处的单词范围。 */
    static int[] wordRange(String text, int offset) {
        if (text.isEmpty()) {
            return null;
        }
        int pos = Math.min(offset, text.length() - 1);
        if (!Character.isJavaIdentifierPart(text.charAt(pos))) {
            if (pos > 0 && Character.isJavaIdentifierPart(text.charAt(pos - 1))) {
                pos--;
            } else {
                return null;
            }
        }
        int start = pos;
        while (start > 0 && Character.isJavaIdentifierPart(text.charAt(start - 1))) {
            start--;
        }
        int end = pos;
        while (end < text.length() && Character.isJavaIdentifierPart(text.charAt(end))) {
            end++;
        }
        return new int[]{start, end};
    }

    static String spaces(int n) {
        StringBuilder sb = new StringBuilder(Math.max(0, n));
        for (int i = 0; i < n; i++) {
            sb.append(' ');
        }
        return sb.toString();
    }

    /** 计算缩进级别（用于状态栏显示）。 */
    public static int indentColumn(JavaEditor editor) {
        String text = editor.getText();
        int caret = editor.getSelectionStart();
        int lineStart = Texts.lineStartOffset(text, Texts.lineOfOffset(text, caret));
        return Texts.visualColumn(text.substring(lineStart, caret), editor.getTabSize());
    }

    /** 供补全使用：把光标处的前缀单词取出来。 */
    public static List<String> linesOf(JavaEditor editor) {
        return new ArrayList<String>(Texts.splitLines(editor.getText()));
    }
}
