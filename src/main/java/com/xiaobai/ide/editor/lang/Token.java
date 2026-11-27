package com.xiaobai.ide.editor.lang;

/**
 * 词法单元：类型 + 在源文本中的 [start, end) 区间。
 */
public final class Token {

    public final TokenType type;
    public final int start;
    public final int end;

    public Token(TokenType type, int start, int end) {
        this.type = type;
        this.start = start;
        this.end = end;
    }

    public int length() {
        return end - start;
    }

    public boolean contains(int offset) {
        return offset >= start && offset < end;
    }

    @Override
    public String toString() {
        return type + "[" + start + "," + end + ")";
    }
}
