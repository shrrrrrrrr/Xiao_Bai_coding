package com.xiaobai.ide.docx;

import com.xiaobai.ide.core.Log;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Word（.docx）实验报告模板的读写器。
 *
 * <p>为什么不用 Apache POI：本项目要求"零第三方依赖、一个 jar 双击就能跑"，
 * 而这里需要的功能其实只有"找到表格里某一行，替换单元格里的段落"。
 * 因此采用<b>字符串级精确修补</b>：只替换目标 {@code <w:tc>} 的内容，
 * 其余 XML（样式、主题、页边距、命名空间声明）逐字节保留，Word 打开后
 * 字体字号与模板正文完全一致。</p>
 *
 * <p>对模板的要求：目标内容位于表格中、标签文字在行首单元格、不含嵌套表格
 * （北航实验报告模板正是如此）。</p>
 */
public final class DocxTemplate {

    private static final String W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final Pattern TEXT = Pattern.compile("<w:t(?:\\s[^>]*)?>(.*?)</w:t>", Pattern.DOTALL);

    private final ZipArchive archive;
    private String documentXml;

    private DocxTemplate(ZipArchive archive, String documentXml) {
        this.archive = archive;
        this.documentXml = documentXml;
    }

    /** 打开模板。 */
    public static DocxTemplate load(Path file) throws IOException {
        ZipArchive archive = ZipArchive.read(file);
        String xml = archive.getText("word/document.xml");
        if (xml == null) {
            throw new IOException("不是有效的 .docx 文件（缺少 word/document.xml）: " + file);
        }
        return new DocxTemplate(archive, xml);
    }

    // ================================================================== 读取

    /** 表格数量。 */
    public int tableCount() {
        return findElements(documentXml, "w:tbl").size();
    }

    /** 第 tableIndex 个表格的行数。 */
    public int rowCount(int tableIndex) {
        List<int[]> tables = findElements(documentXml, "w:tbl");
        if (tableIndex < 0 || tableIndex >= tables.size()) {
            return 0;
        }
        int[] table = tables.get(tableIndex);
        return findElements(documentXml.substring(table[0], table[1]), "w:tr").size();
    }

    /** 取某行首单元格的文字。 */
    public String firstCellText(int tableIndex, int rowIndex) {
        List<int[]> tables = findElements(documentXml, "w:tbl");
        if (tableIndex < 0 || tableIndex >= tables.size()) {
            return null;
        }
        int[] table = tables.get(tableIndex);
        String tableXml = documentXml.substring(table[0], table[1]);
        List<int[]> rows = findElements(tableXml, "w:tr");
        if (rowIndex < 0 || rowIndex >= rows.size()) {
            return null;
        }
        String rowXml = tableXml.substring(rows.get(rowIndex)[0], rows.get(rowIndex)[1]);
        List<int[]> cells = findElements(rowXml, "w:tc");
        if (cells.isEmpty()) {
            return null;
        }
        return cellText(rowXml.substring(cells.get(0)[0], cells.get(0)[1]));
    }

    /** 取第 tableIndex 张表、第 rowIndex 行、第 cellIndex 个单元格的文字。 */
    public String getCellText(int tableIndex, int rowIndex, int cellIndex) {
        List<int[]> tables = findElements(documentXml, "w:tbl");
        if (tableIndex < 0 || tableIndex >= tables.size()) {
            return null;
        }
        int[] table = tables.get(tableIndex);
        String tableXml = documentXml.substring(table[0], table[1]);
        List<int[]> rows = findElements(tableXml, "w:tr");
        if (rowIndex < 0 || rowIndex >= rows.size()) {
            return null;
        }
        String rowXml = tableXml.substring(rows.get(rowIndex)[0], rows.get(rowIndex)[1]);
        List<int[]> cells = findElements(rowXml, "w:tc");
        if (cellIndex < 0 || cellIndex >= cells.size()) {
            return null;
        }
        return cellText(rowXml.substring(cells.get(cellIndex)[0], cells.get(cellIndex)[1]));
    }

    /** 列出所有表格所有行首单元格的文字（用于调试与自检）。 */
    public List<String> listRowLabels() {
        List<String> labels = new ArrayList<String>();
        List<int[]> tables = findElements(documentXml, "w:tbl");
        for (int t = 0; t < tables.size(); t++) {
            int rows = rowCount(t);
            for (int r = 0; r < rows; r++) {
                labels.add(firstCellText(t, r));
            }
        }
        return labels;
    }

    /** 取单元格纯文本。 */
    public static String cellText(String cellXml) {
        StringBuilder sb = new StringBuilder();
        Matcher m = TEXT.matcher(cellXml);
        while (m.find()) {
            sb.append(unescape(m.group(1)));
        }
        return sb.toString();
    }

    // ================================================================== 写入

    /**
     * 按标签关键字找到某一行，并把它"值单元格"（该行最后一个单元格）的内容替换成给定段落。
     *
     * @param labelKeyword 首列文字中包含的关键字，例如 "重点难点"
     * @param paragraphs   段落文本，每个元素一段
     * @return 是否找到并写入
     */
    public boolean setRowContentByLabel(String labelKeyword, List<String> paragraphs) {
        List<int[]> tables = findElements(documentXml, "w:tbl");
        for (int t = 0; t < tables.size(); t++) {
            int[] table = tables.get(t);
            String tableXml = documentXml.substring(table[0], table[1]);
            List<int[]> rows = findElements(tableXml, "w:tr");
            for (int r = 0; r < rows.size(); r++) {
                int[] row = rows.get(r);
                String rowXml = tableXml.substring(row[0], row[1]);
                List<int[]> cells = findElements(rowXml, "w:tc");
                if (cells.size() < 2) {
                    continue;
                }
                String label = cellText(rowXml.substring(cells.get(0)[0], cells.get(0)[1]));
                if (label == null || !label.replaceAll("\\s", "").contains(labelKeyword)) {
                    continue;
                }
                int[] targetCell = cells.get(cells.size() - 1);
                String oldCell = rowXml.substring(targetCell[0], targetCell[1]);
                String newCell = rebuildCell(oldCell, paragraphs);
                String newRowXml = rowXml.substring(0, targetCell[0]) + newCell + rowXml.substring(targetCell[1]);
                documentXml = documentXml.substring(0, table[0] + row[0]) + newRowXml
                        + documentXml.substring(table[0] + row[1]);
                return true;
            }
        }
        Log.warn("未在模板中找到栏目: " + labelKeyword);
        return false;
    }

    /** 在第 tableIndex 张表第 rowIndex 行第 cellIndex 个单元格写入文字（保持原有前缀）。 */
    public boolean setCellText(int tableIndex, int rowIndex, int cellIndex, String text) {
        List<int[]> tables = findElements(documentXml, "w:tbl");
        if (tableIndex < 0 || tableIndex >= tables.size()) {
            return false;
        }
        int[] table = tables.get(tableIndex);
        String tableXml = documentXml.substring(table[0], table[1]);
        List<int[]> rows = findElements(tableXml, "w:tr");
        if (rowIndex < 0 || rowIndex >= rows.size()) {
            return false;
        }
        int[] row = rows.get(rowIndex);
        String rowXml = tableXml.substring(row[0], row[1]);
        List<int[]> cells = findElements(rowXml, "w:tc");
        if (cellIndex < 0 || cellIndex >= cells.size()) {
            return false;
        }
        int[] cell = cells.get(cellIndex);
        String oldCell = rowXml.substring(cell[0], cell[1]);
        List<String> paragraphs = new ArrayList<String>();
        paragraphs.add(text);
        String newCell = rebuildCell(oldCell, paragraphs);
        String newRowXml = rowXml.substring(0, cell[0]) + newCell + rowXml.substring(cell[1]);
        documentXml = documentXml.substring(0, table[0] + row[0]) + newRowXml
                + documentXml.substring(table[0] + row[1]);
        return true;
    }

    /**
     * 重建单元格：保留 {@code <w:tcPr>}（列宽、合并、边框），把段落换成新的。
     *
     * <p>新段落不带 {@code pStyle}，直接继承文档默认的正文样式，
     * 因而字体、字号与报告正文其它部分保持一致。</p>
     */
    private static String rebuildCell(String cellXml, List<String> paragraphs) {
        int openEnd = cellXml.indexOf('>');
        if (openEnd < 0) {
            return cellXml;
        }
        String openTag = cellXml.substring(0, openEnd + 1);
        String tcPr = "";
        int tcPrStart = cellXml.indexOf("<w:tcPr");
        if (tcPrStart >= 0 && tcPrStart < openEnd + 8) {
            int tcPrEnd = cellXml.indexOf("</w:tcPr>", tcPrStart);
            if (tcPrEnd > 0) {
                tcPr = cellXml.substring(tcPrStart, tcPrEnd + "</w:tcPr>".length());
            }
        }
        String pPr = "<w:pPr><w:jc w:val=\"left\"/><w:rPr><w:rFonts w:hint=\"eastAsia\"/></w:rPr></w:pPr>";

        StringBuilder sb = new StringBuilder();
        sb.append(openTag);
        sb.append(tcPr);
        List<String> effective = new ArrayList<String>();
        for (String p : paragraphs) {
            if (p != null) {
                effective.add(p);
            }
        }
        if (effective.isEmpty()) {
            sb.append("<w:p>").append("<w:pPr><w:jc w:val=\"left\"/><w:rPr><w:rFonts w:hint=\"eastAsia\"/>")
                    .append("</w:rPr></w:pPr></w:p>");
        } else {
            for (String text : effective) {
                sb.append("<w:p>").append(pPr)
                        .append("<w:r><w:rPr><w:rFonts w:hint=\"eastAsia\"/></w:rPr><w:t xml:space=\"preserve\">")
                        .append(escape(text))
                        .append("</w:t></w:r></w:p>");
            }
        }
        sb.append("</w:tc>");
        return sb.toString();
    }

    // ================================================================== 保存

    /** 保存为新的 docx。 */
    public void save(Path target) throws IOException {
        archive.putText("word/document.xml", documentXml);
        archive.write(target);
    }

    /** 当前文档 XML（调试用）。 */
    public String getDocumentXml() {
        return documentXml;
    }

    // ================================================================== 工具

    /**
     * 找出某种标签的全部成对出现区间（不支持同名嵌套）。
     *
     * @return 每个元素为 {start, end}，end 指向结束标签之后
     */
    static List<int[]> findElements(String xml, String tag) {
        List<int[]> result = new ArrayList<int[]>();
        String open = "<" + tag;
        String close = "</" + tag + ">";
        int from = 0;
        while (true) {
            int start = xml.indexOf(open, from);
            if (start < 0) {
                break;
            }
            char after = start + open.length() < xml.length() ? xml.charAt(start + open.length()) : ' ';
            if (after != ' ' && after != '>' && after != '\n' && after != '\r' && after != '\t') {
                from = start + open.length();
                continue;
            }
            int tagOpenEnd = xml.indexOf('>', start);
            if (tagOpenEnd < 0) {
                break;
            }
            boolean selfClosing = xml.charAt(tagOpenEnd - 1) == '/';
            if (selfClosing) {
                result.add(new int[]{start, tagOpenEnd + 1});
                from = tagOpenEnd + 1;
                continue;
            }
            int end = xml.indexOf(close, tagOpenEnd);
            if (end < 0) {
                break;
            }
            result.add(new int[]{start, end + close.length()});
            from = end + close.length();
        }
        return result;
    }

    static String escape(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                default:
                    sb.append(c);
                    break;
            }
        }
        return sb.toString();
    }

    static String unescape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&apos;", "'")
                .replace("&amp;", "&");
    }

    /** 模板结构摘要，用于状态栏/日志/自检。 */
    public String describe() {
        StringBuilder sb = new StringBuilder();
        List<int[]> tables = findElements(documentXml, "w:tbl");
        sb.append("表格数: ").append(tables.size()).append('\n');
        List<String> labels = listRowLabels();
        for (String label : labels) {
            sb.append("  - ").append(label).append('\n');
        }
        return sb.toString();
    }

    /** 命名空间常量（供外部生成 XML 时使用）。 */
    public static String wordNamespace() {
        return W_NS;
    }

    /** 只读空段列表（避免外部修改）。 */
    public static List<String> emptyParagraphs() {
        return Collections.emptyList();
    }
}
