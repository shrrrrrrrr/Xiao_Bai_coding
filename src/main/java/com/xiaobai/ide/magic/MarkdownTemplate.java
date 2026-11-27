package com.xiaobai.ide.magic;

import com.xiaobai.ide.core.ProjectConfig;

/**
 * 实验文档模板：与需求里给出的固定格式保持一致。
 *
 * <pre>
 * # Lab 02 Assignment
 *
 * &gt; 班级：252100
 * &gt;
 * &gt; 学号：25370000
 * &gt;
 * &gt; 姓名：BUAAer
 *
 * ## Question 1
 *
 * ## Question 2
 * </pre>
 */
public final class MarkdownTemplate {

    private MarkdownTemplate() {
    }

    /** 生成项目初始的实验文档。 */
    public static String defaultContent(ProjectConfig config) {
        return defaultContent(config.getDocTitle(), config.getClassName(),
                config.getStudentId(), config.getStudentName());
    }

    /** 生成实验文档文本。 */
    public static String defaultContent(String title, String className, String studentId, String studentName) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(title == null ? "Lab 02 Assignment" : title).append('\n');
        sb.append('\n');
        sb.append("> 班级：").append(className == null ? "" : className).append('\n');
        sb.append("> ").append('\n');
        sb.append("> 学号：").append(studentId == null ? "" : studentId).append('\n');
        sb.append("> ").append('\n');
        sb.append("> 姓名：").append(studentName == null ? "" : studentName).append('\n');
        sb.append('\n');
        sb.append("## Question 1\n");
        sb.append('\n');
        sb.append("## Question 2\n");
        return sb.toString();
    }
}
