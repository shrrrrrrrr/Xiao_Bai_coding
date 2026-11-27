package com.xiaobai.ide.selfcheck;

import com.xiaobai.ide.core.IoUtils;
import com.xiaobai.ide.core.Json;
import com.xiaobai.ide.core.KeyStrokes;
import com.xiaobai.ide.core.ProjectConfig;
import com.xiaobai.ide.core.Texts;
import com.xiaobai.ide.docx.DocxTemplate;
import com.xiaobai.ide.editor.lang.JavaLexer;
import com.xiaobai.ide.editor.lang.MagicMarkers;
import com.xiaobai.ide.editor.lang.Token;
import com.xiaobai.ide.editor.lang.TokenType;
import com.xiaobai.ide.magic.LabDocument;
import com.xiaobai.ide.magic.MagicBlock;
import com.xiaobai.ide.magic.MagicKind;
import com.xiaobai.ide.magic.MagicParser;
import com.xiaobai.ide.magic.MarkdownSyncService;
import com.xiaobai.ide.magic.SourceProvider;
import com.xiaobai.ide.report.OfflineAiService;
import com.xiaobai.ide.report.ReportContent;
import com.xiaobai.ide.report.ReportSection;
import com.xiaobai.ide.report.WordReportWriter;
import com.xiaobai.ide.api.AiService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 不依赖 JUnit 的自检程序。
 *
 * <p>为什么不用 JUnit：本项目承诺"零第三方依赖、一个 jar 双击即用"，
 * 引入测试框架会让没有网络的机器编译失败。这里用最简单的断言函数，
 * 覆盖从词法分析到 Word 写入的完整链路，`java -cp ... com.xiaobai.ide.selfcheck.SelfCheck`
 * 即可运行，返回码非 0 表示有失败项。</p>
 */
public final class SelfCheck {

    private static int passed;
    private static int failed;
    private static final List<String> failures = new ArrayList<String>();

    public static void main(String[] args) throws Exception {
        System.out.println("=== Xiao_Bai_coding 自检 ===");

        checkTexts();
        checkLexer();
        checkMagicMarkers();
        checkMagicParser();
        checkLabDocumentSorting();
        checkMarkdownSyncEndToEnd();
        checkDocxWriteAndRead();
        checkOfflineAi();
        checkJson();
        checkKeyStrokes();

        System.out.println();
        System.out.println("=== 结果：通过 " + passed + "，失败 " + failed + " ===");
        if (failed > 0) {
            for (String failure : failures) {
                System.out.println("  ✗ " + failure);
            }
            System.exit(1);
        }
        System.out.println("全部通过 ✔");
    }

    // ================================================================== 断言

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("  ✓ " + name);
        } else {
            failed++;
            failures.add(name);
            System.out.println("  ✗ " + name);
        }
    }

    private static void checkEquals(String name, Object expected, Object actual) {
        boolean ok = expected == null ? actual == null : expected.equals(actual);
        if (!ok) {
            name = name + "（期望=" + expected + "，实际=" + actual + "）";
        }
        check(name, ok);
    }

    // ================================================================== 用例

    private static void checkTexts() {
        System.out.println("[Texts]");
        String text = "line1\nline2\nline3";
        checkEquals("行数", 3, Texts.lineCount(text));
        checkEquals("第2行起点", 6, Texts.lineStartOffset(text, 2));
        checkEquals("第2行终点", 11, Texts.lineEndOffset(text, 2));
        checkEquals("偏移所属行", 2, Texts.lineOfOffset(text, 7));
        checkEquals("缩进", "    ", Texts.indentOf("    x"));
        checkEquals("去尾空白", "a", Texts.rtrim("a   "));
        check("标识符判定", Texts.isJavaIdentifier("abc_1") && !Texts.isJavaIdentifier("1abc"));
    }

    private static void checkLexer() {
        System.out.println("[JavaLexer]");
        String source = "package a;\n// 注释\n/* 块 */\npublic class A {\n"
                + "  String s = \"QQQ\";\n  int n = 0x1F;\n  char c = 'x';\n}\n";
        List<Token> tokens = JavaLexer.tokenize(source);
        int keywords = 0;
        int strings = 0;
        int comments = 0;
        int numbers = 0;
        for (Token token : tokens) {
            switch (token.type) {
                case KEYWORD:
                    keywords++;
                    break;
                case STRING:
                    strings++;
                    break;
                case LINE_COMMENT:
                case BLOCK_COMMENT:
                    comments++;
                    break;
                case NUMBER:
                    numbers++;
                    break;
                default:
                    break;
            }
        }
        checkEquals("关键字数量", 5, keywords);   // package, public, class, int, char
        checkEquals("字符串数量", 1, strings);
        checkEquals("注释数量", 2, comments);
        checkEquals("数字数量", 1, numbers);      // 0x1F，字符常量不算数字
        // 字符串里的 QQQ 不能被当成魔法标记
        int qqq = source.indexOf("\"QQQ\"");
        check("字符串内不识别为注释", !JavaLexer.inComment(tokens, qqq + 2));
        check("字符串内判定为字面量", JavaLexer.inLiteral(tokens, qqq + 2));
    }

    private static void checkMagicMarkers() {
        System.out.println("[MagicMarkers]");
        checkEquals("QQQ 模板首行", "/*", MagicMarkers.QQQ_TEMPLATE.split("\n")[0]);
        check("QQQ 模板含 Question 标题", MagicMarkers.QQQ_TEMPLATE.contains("## Question"));
        check("SSS 模板含标题", MagicMarkers.SSS_TEMPLATE.contains(MagicMarkers.DIFFICULTY_HEADER));
        check("TTT 模板含标题", MagicMarkers.TTT_TEMPLATE.contains(MagicMarkers.SUMMARY_HEADER));
        check("QQQ 光标位置在 Question 之后",
                MagicMarkers.QQQ_CARET_IN_TEMPLATE == MagicMarkers.QQQ_TEMPLATE.indexOf("## Question") + 12);
        checkEquals("题号解析 1", 3, MagicMarkers.parseQuestionNumber("## Question 3"));
        checkEquals("题号解析 2", 12, MagicMarkers.parseQuestionNumber("* ## Question 12"));
        checkEquals("非标题返回 -1", -1, MagicMarkers.parseQuestionNumber("## 其他"));
        check("魔法块识别", MagicMarkers.isMagicBlock("/*\n## Question 1\n内容\n*/"));
        check("普通注释不是魔法块", !MagicMarkers.isMagicBlock("/* 随便写点什么 */"));
    }

    private static void checkMagicParser() {
        System.out.println("[MagicParser]");
        String source = "class T {\n"
                + "  /*\n  ## Question 3\n  第三题的内容\n  ![图](assets/q3-1.png)\n  */\n"
                + "  void f() {}\n"
                + "  /*\n  重点难点及解决方案：\n  难点一\n  */\n"
                + "  /*\n  心得：\n  收获很多\n  */\n"
                + "}\n";
        List<MagicBlock> blocks = MagicParser.parse(source, Paths.get("T.java"));
        checkEquals("解析出 3 个块", 3, blocks.size());
        MagicBlock question = blocks.get(0);
        checkEquals("第一块类型", MagicKind.QUESTION, question.kind);
        checkEquals("题号", 3, question.questionNumber);
        check("内容包含第一行", question.contentLines.contains("第三题的内容"));
        checkEquals("图片引用数量", 1, question.imageReferences().size());
        checkEquals("第二个块类型", MagicKind.DIFFICULTY, blocks.get(1).kind);
        checkEquals("第三个块类型", MagicKind.SUMMARY, blocks.get(2).kind);
        check("难度块内容非空", !blocks.get(1).isEmptyContent());
    }

    private static void checkLabDocumentSorting() {
        System.out.println("[LabDocument 排序]");
        LabDocument doc = new LabDocument();
        doc.addQuestion(3, java.util.Arrays.asList("第三题"), "A.java:1");
        doc.addQuestion(1, java.util.Arrays.asList("第一题"), "A.java:9");
        doc.addQuestion(2, java.util.Arrays.asList(), "A.java:20");
        String markdown = doc.render();
        int index1 = markdown.indexOf("## Question 1");
        int index2 = markdown.indexOf("## Question 2");
        int index3 = markdown.indexOf("## Question 3");
        check("按题号升序排列", index1 > 0 && index1 < index2 && index2 < index3);
        check("包含抬头班级", markdown.contains("> 班级："));
        check("包含一级标题", markdown.startsWith("# "));
        check("包含第三题内容", markdown.contains("第三题"));

        LabDocument parsed = LabDocument.parse(markdown);
        checkEquals("回读小节数", 3, parsed.getSections().size());
        checkEquals("回读标题", "Lab 02 Assignment", parsed.getTitle());
    }

    private static void checkMarkdownSyncEndToEnd() throws Exception {
        System.out.println("[Markdown 同步 端到端]");
        Path project = Files.createTempDirectory("xb-sync-");
        try {
            Files.createDirectories(project.resolve("src"));
            ProjectConfig config = ProjectConfig.load(project);
            config.set("doc.file", "Lab02 Assignment.md");
            config.save();

            final String source = "class A {\n"
                    + "/*\n## Question 2\n第二题：用继承实现多态\n*/\n"
                    + "/*\n## Question 1\n第一题：封装\n*/\n"
                    + "}\n";
            Path javaFile = project.resolve("src").resolve("A.java");
            IoUtils.writeUtf8(javaFile, source);

            MarkdownSyncService sync = new MarkdownSyncService(config);
            sync.setSourceProvider(new SourceProvider() {
                @Override
                public List<Snapshot> snapshots() {
                    List<Snapshot> list = new ArrayList<Snapshot>();
                    list.add(new Snapshot(javaFile, source, false));
                    return list;
                }
            });
            sync.initialize();

            Path markdown = config.getDocPath();
            check("Markdown 文件已生成", Files.isRegularFile(markdown));
            String content = IoUtils.readUtf8(markdown);
            int q1 = content.indexOf("## Question 1");
            int q2 = content.indexOf("## Question 2");
            check("同步内容按题号排序", q1 > 0 && q2 > q1);
            check("包含第一题正文", content.contains("第一题：封装"));
            check("包含第二题正文", content.contains("第二题：用继承实现多态"));

            // 再同步一次不应产生变化
            String before = IoUtils.readUtf8(markdown);
            sync.syncNow();
            check("重复同步结果稳定", before.equals(IoUtils.readUtf8(markdown)));
        } finally {
            deleteRecursively(project);
        }
    }

    private static void checkDocxWriteAndRead() throws Exception {
        System.out.println("[Word 写入]");
        java.io.InputStream in = SelfCheck.class.getResourceAsStream("/templates/report-template.docx");
        check("内置模板存在", in != null);
        if (in == null) {
            return;
        }
        Path work = Files.createTempDirectory("xb-docx-");
        try {
            Path template = work.resolve("template.docx");
            Files.copy(in, template, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            in.close();

            DocxTemplate docx = DocxTemplate.load(template);
            List<String> rows = docx.listRowLabels();
            check("模板含重点难点行", rows.toString().contains("重点难点"));
            check("模板含心得行", rows.toString().contains("心得"));

            Path output = work.resolve("out.docx");
            WordReportWriter.Result result = WordReportWriter.write(template, output,
                    "1. 难点：递归没有终止条件。\n解决方案：补充 base case。",
                    "本次实验收获很大。", null);
            check("写入成功", result.isOk());
            check("输出文件存在", Files.isRegularFile(output));

            DocxTemplate read = DocxTemplate.load(output);
            String all = read.getDocumentXml();
            check("重点难点文字已写入", all.contains("递归没有终止条件"));
            check("心得文字已写入", all.contains("本次实验收获很大"));
            check("未破坏表格结构", read.tableCount() == 1);
            check("段落样式继承正文（不含 pStyle）", !all.contains("<w:pStyle w:val=\"9\"/>"));
        } finally {
            deleteRecursively(work);
        }
    }

    private static void checkOfflineAi() throws Exception {
        System.out.println("[离线 AI]");
        OfflineAiService ai = new OfflineAiService();
        checkEquals("服务名", "离线启发式", ai.name());

        ReportContent content = new ReportContent();
        String source = "/*\n重点难点及解决方案：\n递归终止条件写错导致栈溢出。\n先在纸上画出递归树，确认 base case。\n*/\n"
                + "/*\n心得：\n第一次把封装和继承用在一起。\n异常处理还不熟练。\n*/\n";
        List<MagicBlock> blocks = MagicParser.parse(source, Paths.get("X.java"));
        content = ReportContent.from(java.util.Arrays.asList(
                new com.xiaobai.ide.magic.SourceProvider.Snapshot(Paths.get("X.java"), source, false)));

        check("提取到难点素材", content.has(ReportSection.DIFFICULTY));
        check("提取到心得素材", content.has(ReportSection.SUMMARY));

        String difficulty = ai.complete(new AiService.Request(
                com.xiaobai.ide.report.AiPromptBuilder.systemPrompt(ReportSection.DIFFICULTY),
                com.xiaobai.ide.report.AiPromptBuilder.userPrompt(ReportSection.DIFFICULTY, content, null)));
        check("生成重点难点文本", difficulty != null && difficulty.contains("递归"));
        check("带序号分条", difficulty.contains("1."));

        String summary = ai.complete(new AiService.Request(
                com.xiaobai.ide.report.AiPromptBuilder.systemPrompt(ReportSection.SUMMARY),
                com.xiaobai.ide.report.AiPromptBuilder.userPrompt(ReportSection.SUMMARY, content, null)));
        check("生成心得文本", summary != null && summary.length() > 20);
    }

    private static void checkJson() {
        System.out.println("[Json]");
        String json = "{\"choices\":[{\"message\":{\"content\":\"你好，世界\\n第二行\"}}],\"ok\":true,\"n\":3}";
        Map<String, Object> root = Json.parseObject(json);
        checkEquals("解析 choices 内容", "你好，世界\n第二行",
                Json.stringAt(root, "choices", "0", "message", "content"));
        checkEquals("解析布尔", "true", String.valueOf(root.get("ok")));
        String encoded = Json.stringify(root);
        Map<String, Object> again = Json.parseObject(encoded);
        check("序列化后再解析一致", "你好，世界\n第二行".equals(Json.stringAt(again, "choices", "0", "message", "content")));
        check("转义引号", Json.quote("a\"b").equals("\"a\\\"b\""));
    }

    private static void checkKeyStrokes() {
        System.out.println("[KeyStrokes]");
        check("Ctrl+Shift+F", KeyStrokes.parse("Ctrl+Shift+F") != null);
        check("Ctrl+/ 带修饰键时是按下事件",
                KeyStrokes.parse("Ctrl+/").getKeyCode() == java.awt.event.KeyEvent.VK_SLASH);
        check("F3 解析", KeyStrokes.parse("F3").getKeyCode() == java.awt.event.KeyEvent.VK_F3);
        check("Alt+Shift+Up 解析",
                KeyStrokes.parse("Alt+Shift+Up").getKeyCode() == java.awt.event.KeyEvent.VK_UP);
        checkEquals("格式化为文本", "Ctrl+D",
                KeyStrokes.format(KeyStrokes.parse("Ctrl+D")));
    }

    // ================================================================== 工具

    private static void deleteRecursively(Path path) {
        try {
            if (!Files.exists(path)) {
                return;
            }
            Files.walkFileTree(path, new java.nio.file.SimpleFileVisitor<Path>() {
                @Override
                public java.nio.file.FileVisitResult visitFile(Path file,
                        java.nio.file.attribute.BasicFileAttributes attrs) throws java.io.IOException {
                    Files.deleteIfExists(file);
                    return java.nio.file.FileVisitResult.CONTINUE;
                }

                @Override
                public java.nio.file.FileVisitResult postVisitDirectory(Path dir,
                        java.io.IOException exc) throws java.io.IOException {
                    Files.deleteIfExists(dir);
                    return java.nio.file.FileVisitResult.CONTINUE;
                }
            });
        } catch (Exception ignored) {
            // 清理失败不影响结果
        }
    }

    private SelfCheck() {
    }
}
