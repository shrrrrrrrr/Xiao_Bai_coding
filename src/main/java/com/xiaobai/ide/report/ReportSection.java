package com.xiaobai.ide.report;

import com.xiaobai.ide.magic.MagicKind;

/**
 * 实验报告的两个可填写栏目。
 *
 * <p>栏目名与学院模板表格左列的文字保持一致，替换时按关键字匹配，
 * 因此模板哪怕调整了列宽/合并方式也能正确填充。</p>
 */
public enum ReportSection {

    /** 实验中的重点难点及解决方案（对应 SSS 注释）。 */
    DIFFICULTY("实验中的重点难点及解决方案", "重点难点", MagicKind.DIFFICULTY),

    /** 实验心得及总结（对应 TTT 注释）。 */
    SUMMARY("实验心得及总结", "心得", MagicKind.SUMMARY);

    /** 完整栏目名（写进 Word 的标签）。 */
    public final String label;
    /** 在模板中匹配用的关键字。 */
    public final String keyword;
    /** 对应的魔法注释类型。 */
    public final MagicKind kind;

    ReportSection(String label, String keyword, MagicKind kind) {
        this.label = label;
        this.keyword = keyword;
        this.kind = kind;
    }
}
