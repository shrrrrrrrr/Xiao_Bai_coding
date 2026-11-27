package com.xiaobai.ide.magic;

/**
 * 魔法注释的三种类型。
 */
public enum MagicKind {
    /** QQQ 生成的实验文档小节，带题目序号。 */
    QUESTION("QQQ", "Question 小节"),
    /** SSS 生成的重点难点及解决方案。 */
    DIFFICULTY("SSS", "重点难点及解决方案"),
    /** TTT 生成的实验心得及总结。 */
    SUMMARY("TTT", "实验心得及总结");

    /** 触发键。 */
    public final String trigger;
    /** 中文名。 */
    public final String label;

    MagicKind(String trigger, String label) {
        this.trigger = trigger;
        this.label = label;
    }
}
