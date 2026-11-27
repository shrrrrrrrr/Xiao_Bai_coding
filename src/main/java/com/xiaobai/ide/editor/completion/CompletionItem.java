package com.xiaobai.ide.editor.completion;

/**
 * 补全候选项。
 */
public final class CompletionItem implements Comparable<CompletionItem> {

    /** 类别，决定弹窗里的小标签与颜色。 */
    public enum Kind {
        KEYWORD("关键字"),
        TYPE("类型"),
        METHOD("方法"),
        FIELD("变量"),
        SNIPPET("模板"),
        MAGIC("实验文档");

        public final String label;

        Kind(String label) {
            this.label = label;
        }
    }

    /** 插入编辑器的文本（可含换行）。 */
    public final String insertText;
    /** 列表里显示的文字。 */
    public final String display;
    /** 右侧灰色说明。 */
    public final String detail;
    public final Kind kind;
    /** 插入后光标相对插入文本起点的偏移；-1 表示末尾。 */
    public final int caretOffset;

    public CompletionItem(String insertText, String display, String detail, Kind kind) {
        this(insertText, display, detail, kind, -1);
    }

    public CompletionItem(String insertText, String display, String detail, Kind kind, int caretOffset) {
        this.insertText = insertText;
        this.display = display == null ? insertText : display;
        this.detail = detail == null ? "" : detail;
        this.kind = kind;
        this.caretOffset = caretOffset;
    }

    /** 该候选项匹配前缀的程度：0 前缀精确、1 前缀、2 包含、99 不匹配。 */
    public int matchScore(String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            return 0;
        }
        String lower = display.toLowerCase();
        String p = prefix.toLowerCase();
        if (lower.equals(p)) {
            return 0;
        }
        if (lower.startsWith(p)) {
            return 1;
        }
        if (lower.contains(p)) {
            return 2;
        }
        return 99;
    }

    @Override
    public int compareTo(CompletionItem other) {
        int byKind = kind.ordinal() - other.kind.ordinal();
        return byKind != 0 ? byKind : display.compareToIgnoreCase(other.display);
    }

    @Override
    public String toString() {
        return display;
    }
}
