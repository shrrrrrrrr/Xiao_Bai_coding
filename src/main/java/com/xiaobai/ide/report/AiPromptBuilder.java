package com.xiaobai.ide.report;

import com.xiaobai.ide.core.ProjectConfig;

/**
 * 提示词构造器。
 *
 * <p>把"要写哪个栏目、素材是什么、格式要求"集中在一处，方便迭代调优；
 * 也是答辩时说明"AI 如何被约束输出"的依据。</p>
 */
public final class AiPromptBuilder {

    private AiPromptBuilder() {
    }

    /** 系统提示词：约束风格与格式。 */
    public static String systemPrompt(ReportSection section) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是北京航空航天大学《面向对象程序设计（Java）》课程的助教，");
        sb.append("负责把学生实验过程中随手记录的中文要点，整理成规范、书面、可直接粘贴进实验报告的文字。\n");
        sb.append("硬性要求：\n");
        sb.append("1. 只依据学生给出的素材，不得虚构没有出现过的技术细节；\n");
        sb.append("2. 输出纯文本，不要 Markdown 标记、不要代码块、不要标题；\n");
        if (section == ReportSection.DIFFICULTY) {
            sb.append("3. 分条陈述，每条以“1. ”“2. ”这样的序号开头，每条先指出难点，再给出解决方案；\n");
            sb.append("4. 总长度 150~400 字，条目数 3~5 条；\n");
            sb.append("5. 使用“我”的视角描述问题与做法，语气客观。\n");
        } else {
            sb.append("3. 写成 2~4 个自然段，不使用序号；\n");
            sb.append("4. 第一人称，谈收获、谈不足、谈改进方向，总长度 150~400 字；\n");
            sb.append("5. 不要出现“本文”“综上所述”这类套话。\n");
        }
        sb.append("不要提及 AI、模型、提示词、生成等字眼。");
        return sb.toString();
    }

    /** 用户提示词：素材 + 当前实验信息。 */
    public static String userPrompt(ReportSection section, ReportContent content, ProjectConfig config) {
        StringBuilder sb = new StringBuilder();
        if (config != null) {
            sb.append("实验名称：").append(config.getLabName()).append('\n');
        }
        sb.append("需要撰写的栏目：").append(section.label).append('\n');
        sb.append("学生记录的原始要点如下：\n\n");
        String material = content.materialFor(section);
        sb.append(material.isEmpty() ? "（暂无要点，请根据实验主题写一段通用但具体的体会）" : material);
        sb.append("\n\n请直接输出该栏目的正文。");
        return sb.toString();
    }
}
