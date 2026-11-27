package com.xiaobai.ide.app;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * 示例项目生成器。
 *
 * <p>首次启动时在 {@code ~/XiaoBaiProjects/Lab02} 下创建一个可以直接体验的工程，包含：</p>
 * <pre>
 * Lab02/
 * ├── .xiaobai/lab.properties        项目与实验文档的绑定配置
 * ├── Lab02 Assignment.md            与项目绑定的实验文档（QQQ 的目标）
 * ├── assets/                       图片目录
 * ├── report-template.docx           实验报告模板
 * └── src/lab02/Main.java            带 QQQ / SSS / TTT 示例的源码
 * </pre>
 */
public final class SampleProject {

    private SampleProject() {
    }

    /** 确保示例项目存在并返回根目录。 */
    public static Path ensureSampleProject() {
        Path root = Paths.get(System.getProperty("user.home"), "XiaoBaiProjects", "Lab02");
        try {
            if (!Files.isDirectory(root)) {
                create(root);
            }
        } catch (IOException e) {
            com.xiaobai.ide.core.Log.error("创建示例项目失败", e);
        }
        return root;
    }

    private static void create(Path root) throws IOException {
        Files.createDirectories(root.resolve("src").resolve("lab02"));
        Files.createDirectories(root.resolve("assets"));
        Files.createDirectories(root.resolve(".xiaobai"));

        writeIfAbsent(root.resolve(".xiaobai").resolve("lab.properties"), LAB_PROPERTIES);
        writeIfAbsent(root.resolve("Lab02 Assignment.md"), MARKDOWN);
        writeIfAbsent(root.resolve("src").resolve("lab02").resolve("Main.java"), JAVA_SOURCE);
        copyTemplate(root.resolve("report-template.docx"));
        com.xiaobai.ide.core.Log.info("已创建示例项目: " + root);
    }

    private static void writeIfAbsent(Path file, String content) throws IOException {
        if (!Files.exists(file)) {
            Files.createDirectories(file.getParent());
            Files.write(file, content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    private static void copyTemplate(Path target) throws IOException {
        if (Files.exists(target)) {
            return;
        }
        InputStream in = SampleProject.class.getResourceAsStream("/templates/report-template.docx");
        if (in == null) {
            com.xiaobai.ide.core.Log.warn("未找到内置报告模板，跳过复制");
            return;
        }
        try {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            in.close();
        }
    }

    // ------------------------------------------------------------------ 模板内容

    private static final String LAB_PROPERTIES =
            "lab.name=Lab02\n"
                    + "doc.title=Lab 02 Assignment\n"
                    + "doc.file=Lab02 Assignment.md\n"
                    + "doc.assetsDir=assets\n"
                    + "report.template=report-template.docx\n"
                    + "report.output=Lab02 实验报告.docx\n"
                    + "meta.class=252100\n"
                    + "meta.studentId=25370000\n"
                    + "meta.studentName=BUAAer\n"
                    + "meta.date=\n";

    private static final String MARKDOWN =
            "# Lab 02 Assignment\n"
                    + "\n"
                    + "> 班级：252100\n"
                    + "> \n"
                    + "> 学号：25370000\n"
                    + "> \n"
                    + "> 姓名：BUAAer\n"
                    + "\n"
                    + "## Question 1\n"
                    + "\n"
                    + "## Question 2\n";

    private static final String JAVA_SOURCE =
            "package lab02;\n"
                    + "\n"
                    + "/**\n"
                    + " * 示例：在代码里写下实验文档与报告要点。\n"
                    + " *\n"
                    + " * <p>把光标放到任意位置，直接键入三个大写字母：</p>\n"
                    + " * <ul>\n"
                    + " *   <li>{@code QQQ} → 生成一个 Question 小节注释，写进右侧 Markdown 文档</li>\n"
                    + " *   <li>{@code SSS} → 生成“重点难点及解决方案”注释，写进 Word 报告</li>\n"
                    + " *   <li>{@code TTT} → 生成“心得”注释，写进 Word 报告</li>\n"
                    + " * </ul>\n"
                    + " */\n"
                    + "public class Main {\n"
                    + "\n"
                    + "    /*\n"
                    + "    ## Question 1\n"
                    + "    实现一个 Student 类，包含姓名、学号与三门课成绩，并计算平均分。\n"
                    + "    关键点是用封装把字段设为 private，通过 getter/setter 暴露。\n"
                    + "    */\n"
                    + "    static class Student {\n"
                    + "        private String name;\n"
                    + "        private String id;\n"
                    + "        private double[] scores;\n"
                    + "\n"
                    + "        Student(String name, String id, double... scores) {\n"
                    + "            this.name = name;\n"
                    + "            this.id = id;\n"
                    + "            this.scores = scores;\n"
                    + "        }\n"
                    + "\n"
                    + "        double average() {\n"
                    + "            if (scores.length == 0) {\n"
                    + "                return 0;\n"
                    + "            }\n"
                    + "            double sum = 0;\n"
                    + "            for (double score : scores) {\n"
                    + "                sum += score;\n"
                    + "            }\n"
                    + "            return sum / scores.length;\n"
                    + "        }\n"
                    + "\n"
                    + "        @Override\n"
                    + "        public String toString() {\n"
                    + "            return String.format(\"%s(%s) 平均分 %.2f\", name, id, average());\n"
                    + "        }\n"
                    + "    }\n"
                    + "\n"
                    + "    /*\n"
                    + "    ## Question 2\n"
                    + "    用继承与多态实现不同类型的学生（本科生 / 研究生），重写评分规则。\n"
                    + "    */\n"
                    + "    static class Graduate extends Student {\n"
                    + "        Graduate(String name, String id, double... scores) {\n"
                    + "            super(name, id, scores);\n"
                    + "        }\n"
                    + "\n"
                    + "        @Override\n"
                    + "        double average() {\n"
                    + "            return Math.min(100, super.average() * 1.1);\n"
                    + "        }\n"
                    + "    }\n"
                    + "\n"
                    + "    /*\n"
                    + "    重点难点及解决方案：\n"
                    + "    1. 难点是可变参数 double... 与数组的转换，一开始把 scores 当成 null 处理导致空指针。\n"
                    + "       解决方案：在构造器里做防御性检查，并在 average() 中先判断长度。\n"
                    + "    2. 难点是继承后重写 average() 时误用了 private 字段。\n"
                    + "       解决方案：改为 protected 或通过 getter 访问，理解访问修饰符的作用范围。\n"
                    + "    */\n"
                    + "\n"
                    + "    /*\n"
                    + "    心得：\n"
                    + "    通过这次实验，我第一次把封装、继承、多态用在同一个程序里，\n"
                    + "    也体会到 toString 与 String.format 对调试的帮助。\n"
                    + "    不足是对异常处理还不够熟练，后续会补上自定义异常与 try-with-resources。\n"
                    + "    */\n"
                    + "\n"
                    + "    public static void main(String[] args) {\n"
                    + "        Student undergraduate = new Student(\"张三\", \"25370001\", 88, 92, 79);\n"
                    + "        Student graduate = new Graduate(\"李四\", \"25370002\", 85, 90, 81);\n"
                    + "        System.out.println(undergraduate);\n"
                    + "        System.out.println(graduate);\n"
                    + "        System.out.println(\"Hello, Xiao_Bai_coding!\");\n"
                    + "    }\n"
                    + "}\n";
}
