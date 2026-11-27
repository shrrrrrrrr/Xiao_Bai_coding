package com.xiaobai.ide.report;

import com.xiaobai.ide.core.IoUtils;
import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.ProjectConfig;
import com.xiaobai.ide.core.Texts;
import com.xiaobai.ide.docx.DocxTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 把生成好的文字写进 Word 实验报告模板。
 *
 * <p>只做三件事：</p>
 * <ol>
 *   <li>按栏目名定位表格行，把正文写进该行右侧的合并单元格；</li>
 *   <li>顺便补全"实验名称 / 学生姓名 / 学号 / 班级 / 实验日期"（已有内容不覆盖）；</li>
 *   <li>另存为新的 docx，模板文件本身保持不变。</li>
 * </ol>
 *
 * <p>新段落不带 {@code pStyle}，继承文档默认正文样式，因此字体字号与报告其它部分一致。</p>
 */
public final class WordReportWriter {

    /** 写入结果。 */
    public static final class Result {
        public final Path output;
        public final boolean difficultyFilled;
        public final boolean summaryFilled;
        /**
         * 是否由 Word 编辑器模块（{@code WordViewService}）直接写入内存文档。
         *
         * <p>为 true 时磁盘上的 docx 还没有变化，IDE 不应再调用
         * {@code setDocument/reload}，否则会把用户未保存的编辑冲掉。</p>
         */
        public final boolean viaView;
        public final List<String> warnings = new ArrayList<String>();

        /** 由 Word 编辑器模块直接写入文档模型时使用（不经过 docx 文件）。 */
        static Result viaView(Path document, boolean difficultyFilled, boolean summaryFilled) {
            return new Result(document, difficultyFilled, summaryFilled, true);
        }

        Result(Path output, boolean difficultyFilled, boolean summaryFilled) {
            this(output, difficultyFilled, summaryFilled, false);
        }

        Result(Path output, boolean difficultyFilled, boolean summaryFilled, boolean viaView) {
            this.output = output;
            this.difficultyFilled = difficultyFilled;
            this.summaryFilled = summaryFilled;
            this.viaView = viaView;
        }

        public boolean isOk() {
            return difficultyFilled || summaryFilled;
        }
    }

    private WordReportWriter() {
    }

    /**
     * 写入报告。
     *
     * @param template       模板 docx
     * @param output         输出 docx
     * @param difficultyText 重点难点正文（可多段，用 \n 分隔）
     * @param summaryText    心得正文
     * @param config         项目配置（用于补全表头信息，可为 null）
     */
    public static Result write(Path template, Path output, String difficultyText, String summaryText,
                               ProjectConfig config) throws IOException {
        if (!Files.isRegularFile(template)) {
            throw new IOException("找不到 Word 报告模板：" + template
                    + "\n请把学院模板放到项目根目录并命名为 report-template.docx，"
                    + "或在 .xiaobai/lab.properties 里修改 report.template。");
        }
        DocxTemplate docx = DocxTemplate.load(template);
        List<String> difficultyParagraphs = paragraphs(difficultyText);
        List<String> summaryParagraphs = paragraphs(summaryText);

        boolean difficulty = false;
        boolean summary = false;
        if (!difficultyParagraphs.isEmpty()) {
            difficulty = docx.setRowContentByLabel(ReportSection.DIFFICULTY.keyword, difficultyParagraphs);
        }
        if (!summaryParagraphs.isEmpty()) {
            summary = docx.setRowContentByLabel(ReportSection.SUMMARY.keyword, summaryParagraphs);
        }

        Result result = new Result(output, difficulty, summary);
        if (!difficultyParagraphs.isEmpty() && !difficulty) {
            result.warnings.add("模板中没有找到“" + ReportSection.DIFFICULTY.label + "”这一行");
        }
        if (!summaryParagraphs.isEmpty() && !summary) {
            result.warnings.add("模板中没有找到“" + ReportSection.SUMMARY.label + "”这一行");
        }

        fillHeader(docx, config, result);
        docx.save(output);
        Log.info("实验报告已生成: " + output);
        return result;
    }

    /** 补全表头（只填空着的字段）。 */
    private static void fillHeader(DocxTemplate docx, ProjectConfig config, Result result) {
        if (config == null) {
            return;
        }
        try {
            String nameCell = docx.getCellText(0, 0, 0);
            if (needFill(nameCell, "学生姓名")) {
                docx.setCellText(0, 0, 0, "学生姓名：" + config.getStudentName());
            }
            String idCell = docx.getCellText(0, 0, 1);
            if (needFill(idCell, "学号")) {
                docx.setCellText(0, 0, 1, "学号：" + config.getStudentId());
            }
            String classCell = docx.getCellText(0, 0, 2);
            if (needFill(classCell, "班级")) {
                docx.setCellText(0, 0, 2, "班级：" + config.getClassName());
            }
            String dateCell = docx.getCellText(0, 0, 3);
            if (needFill(dateCell, "实验日期")) {
                docx.setCellText(0, 0, 3, "实验日期：" + config.getExperimentDate());
            }
            String labCell = docx.getCellText(0, 1, 1);
            if (labCell == null || labCell.trim().isEmpty() || labCell.toLowerCase().contains("lab0x")) {
                docx.setCellText(0, 1, 1, config.getLabName());
            }
        } catch (RuntimeException e) {
            result.warnings.add("补全表头失败：" + e.getMessage());
        }
    }

    /** 标签后是否没有实际内容。 */
    private static boolean needFill(String cellText, String label) {
        if (cellText == null) {
            return true;
        }
        String text = cellText.trim();
        if (text.isEmpty()) {
            return true;
        }
        String after = text;
        int colon = Math.max(text.indexOf('：'), text.indexOf(':'));
        if (colon >= 0) {
            after = text.substring(colon + 1).trim();
        } else if (text.startsWith(label)) {
            after = text.substring(label.length()).trim();
        }
        return after.isEmpty();
    }

    /** 按段切分（空行丢弃）。 */
    static List<String> paragraphs(String text) {
        List<String> list = new ArrayList<String>();
        if (text == null) {
            return list;
        }
        for (String line : Texts.splitLines(Texts.normalizeNewlines(text))) {
            String t = Texts.rtrim(line);
            if (!t.trim().isEmpty()) {
                list.add(t.trim());
            }
        }
        return list;
    }

    /** 便捷：生成一份"空报告"（只有表头），用于模板自检。 */
    public static Path preview(Path template, Path output, ProjectConfig config) throws IOException {
        Result result = write(template, output, "", "", config);
        return result.output;
    }

    /** 读取文本文件（供调试）。 */
    static String read(Path file) throws IOException {
        return IoUtils.readUtf8(file);
    }
}
