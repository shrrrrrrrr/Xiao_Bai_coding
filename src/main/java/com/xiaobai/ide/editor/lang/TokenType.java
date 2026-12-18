package com.xiaobai.ide.editor.lang;

/**
 * Java 词法单元类型，决定语法高亮的颜色分组。
 */
public enum TokenType {
    /** Java 关键字（public、class、if ...）。 */
    KEYWORD,
    /** 标识符。 */
    IDENTIFIER,
    /** 类名 / 接口名 / 枚举名（含声明与引用）。 */
    CLASS_NAME,
    /** 方法名（声明或调用）。 */
    METHOD,
    /** 字段（成员变量）访问。 */
    FIELD,
    /** 静态常量（全大写 + 下划线）。 */
    CONSTANT,
    /** 注解 {@code @Override}。 */
    ANNOTATION,
    /** 字符串字面量。 */
    STRING,
    /** 文本块（Java 15 的 {@code """..."""}）。 */
    TEXT_BLOCK,
    /** 字符字面量。 */
    CHAR,
    /** 数字字面量。 */
    NUMBER,
    /** 单行注释 {@code //...}。 */
    LINE_COMMENT,
    /** 块注释 {@code /*...*}{@code /}。 */
    BLOCK_COMMENT,
    /** 文档注释 {@code /**...*}{@code /}。 */
    JAVADOC,
    /** 魔法注释块（QQQ/SSS/TTT 生成的块），会额外加底色。 */
    MAGIC_COMMENT,
    /** 运算符。 */
    OPERATOR,
    /** 分隔符（括号、分号、逗号）。 */
    PUNCTUATION,
    /** 空白。 */
    WHITESPACE,
    /** 未闭合的字符串/注释等非法片段。 */
    INVALID
}
