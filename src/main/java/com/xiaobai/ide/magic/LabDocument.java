package com.xiaobai.ide.magic;

import com.xiaobai.ide.core.ProjectConfig;
import com.xiaobai.ide.core.Texts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * 实验文档（Markdown）的结构化模型。
 *
 * <p>它把"文档"拆成三部分：</p>
 * <ol>
 *   <li><b>抬头</b>：{@code # Lab 02 Assignment} 与"班级/学号/姓名"引用块；</li>
 *   <li><b>小节</b>：以 {@code ## Question N} 开头，按 N 升序排列；</li>
 *   <li><b>小节内容</b>：来自 Java 源码中 QQQ 注释块的正文，图片以 Markdown 语法内联。</li>
 * </ol>
 *
 * <p>排序只发生在渲染时——用户在 Java 里先写 Question 3 再写 Question 1，文档里
 * 依然会按 1、3 排列，这正是需求里"自动按照 question 后面的数字排序"。</p>
 */
public final class LabDocument {

    /** 一个小节。 */
    public static final class Section {
        public final int number;
        public final List<String> lines = new ArrayList<String>();
        /** 内容来源（用于在文档里回溯到 Java 代码位置）。 */
        public final List<String> sources = new ArrayList<String>();

        Section(int number) {
            this.number = number;
        }

        public boolean isEmpty() {
            for (String line : lines) {
                if (!line.trim().isEmpty()) {
                    return false;
                }
            }
            return true;
        }
    }

    private String title = "Lab 02 Assignment";
    private String className = "252100";
    private String studentId = "25370000";
    private String studentName = "BUAAer";

    private final TreeMap<Integer, Section> sections = new TreeMap<Integer, Section>();
    private final TreeSet<Integer> stubNumbers = new TreeSet<Integer>();

    public LabDocument() {
    }

    // ------------------------------------------------------------------ 构造

    /** 用项目配置生成默认文档（对应需求里给的固定格式）。 */
    public static LabDocument defaults(ProjectConfig config) {
        LabDocument doc = new LabDocument();
        doc.title = config.getDocTitle();
        doc.className = config.getClassName();
        doc.studentId = config.getStudentId();
        doc.studentName = config.getStudentName();
        doc.stubNumbers.add(1);
        doc.stubNumbers.add(2);
        return doc;
    }

    /** 解析已有的 Markdown 文档（保留抬头与小节顺序）。 */
    public static LabDocument parse(String markdown) {
        return parse(markdown, true);
    }

    /**
     * 只解析"抬头 + 小节编号"，丢弃正文。
     *
     * <p>同步时用它读取磁盘上的文档：格式（班级/学号/姓名）以文档为准，
     * 正文则始终以 Java 注释为唯一来源，避免同一段内容被累加两次。</p>
     */
    public static LabDocument parseTemplate(String markdown) {
        return parse(markdown, false);
    }

    private static LabDocument parse(String markdown, boolean keepContent) {
        LabDocument doc = new LabDocument();
        List<String> lines = Texts.splitLines(Texts.normalizeNewlines(markdown == null ? "" : markdown));
        Section current = null;
        for (String rawLine : lines) {
            String line = rawLine;
            String trimmed = line.trim();
            if (trimmed.startsWith("# ") && !trimmed.startsWith("## ")) {
                doc.title = trimmed.substring(2).trim();
                current = null;
                continue;
            }
            if (trimmed.startsWith(">")) {
                String content = trimmed.substring(1).trim();
                if (content.startsWith("班级")) {
                    doc.className = valueAfterColon(content, doc.className);
                } else if (content.startsWith("学号")) {
                    doc.studentId = valueAfterColon(content, doc.studentId);
                } else if (content.startsWith("姓名")) {
                    doc.studentName = valueAfterColon(content, doc.studentName);
                }
                continue;
            }
            if (trimmed.startsWith("## Question")) {
                int n = parseQuestionHeading(trimmed);
                if (n > 0) {
                    doc.stubNumbers.add(n);
                    if (!doc.sections.containsKey(n)) {
                        doc.sections.put(n, new Section(n));
                    }
                    current = doc.sections.get(n);
                    continue;
                }
            }
            if (trimmed.startsWith("## ")) {
                current = null;
                continue;
            }
            if (keepContent && current != null && !trimmed.isEmpty()) {
                current.lines.add(line);
            }
        }
        if (keepContent) {
            for (Section s : doc.sections.values()) {
                trimTrailingBlank(s.lines);
            }
        }
        return doc;
    }

    private static String valueAfterColon(String text, String def) {
        int idx = Math.max(text.indexOf('：'), text.indexOf(':'));
        if (idx < 0) {
            return def;
        }
        String v = text.substring(idx + 1).trim();
        return v.isEmpty() ? def : v;
    }

    private static int parseQuestionHeading(String line) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^##\\s*Question\\s*(\\d+)", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(line);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException e) {
                return -1;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ 修改

    /** 追加一个小节的内容（同号合并）。 */
    public void addQuestion(int number, List<String> content, String source) {
        if (number <= 0) {
            return;
        }
        Section section = sections.get(number);
        if (section == null) {
            section = new Section(number);
            sections.put(number, section);
        }
        boolean hasContent = false;
        for (String line : content) {
            if (!line.trim().isEmpty()) {
                hasContent = true;
                break;
            }
        }
        if (!hasContent) {
            stubNumbers.add(number);
            return;
        }
        if (!section.lines.isEmpty()) {
            section.lines.add("");
        }
        section.lines.addAll(content);
        section.sources.add(source);
        stubNumbers.add(number);
    }

    /** 登记一个空小节（模板里预置的 Question 1/2）。 */
    public void addStub(int number) {
        stubNumbers.add(number);
    }

    // ------------------------------------------------------------------ 渲染

    /** 生成 Markdown 文本。 */
    public String render() {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(Texts.nvl(title, "Lab 02 Assignment")).append('\n');
        sb.append('\n');
        sb.append("> 班级：").append(Texts.nvl(className, "")).append('\n');
        sb.append("> ").append('\n');
        sb.append("> 学号：").append(Texts.nvl(studentId, "")).append('\n');
        sb.append("> ").append('\n');
        sb.append("> 姓名：").append(Texts.nvl(studentName, "")).append('\n');
        sb.append('\n');

        TreeSet<Integer> numbers = new TreeSet<Integer>();
        numbers.addAll(stubNumbers);
        numbers.addAll(sections.keySet());

        for (Integer n : numbers) {
            sb.append("## Question ").append(n).append('\n');
            sb.append('\n');
            Section section = sections.get(n);
            if (section != null && !section.isEmpty()) {
                for (String line : section.lines) {
                    sb.append(Texts.rtrim(line)).append('\n');
                }
                sb.append('\n');
            }
        }
        // 末尾保留一个换行
        String result = sb.toString();
        while (result.endsWith("\n\n")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    // ------------------------------------------------------------------ 访问

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getClassName() {
        return className;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setHeader(String className, String studentId, String studentName) {
        this.className = className;
        this.studentId = studentId;
        this.studentName = studentName;
    }

    /** 按题号升序的小节列表。 */
    public List<Section> sortedSections() {
        List<Section> list = new ArrayList<Section>(sections.values());
        Collections.sort(list, new java.util.Comparator<Section>() {
            @Override
            public int compare(Section a, Section b) {
                return Integer.compare(a.number, b.number);
            }
        });
        return list;
    }

    public Map<Integer, Section> getSections() {
        return new LinkedHashMap<Integer, Section>(sections);
    }

    public boolean hasContent() {
        for (Section s : sections.values()) {
            if (!s.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** 小节数量（含空模板小节）。 */
    public int questionCount() {
        TreeSet<Integer> all = new TreeSet<Integer>(stubNumbers);
        all.addAll(sections.keySet());
        return all.size();
    }

    /** 图片总数，用于状态提示。 */
    public int imageCount() {
        int count = 0;
        for (Section s : sections.values()) {
            for (String line : s.lines) {
                if (MarkdownImages.extractPath(line) != null) {
                    count++;
                }
            }
        }
        return count;
    }

    private static void trimTrailingBlank(List<String> lines) {
        while (!lines.isEmpty() && lines.get(lines.size() - 1).trim().isEmpty()) {
            lines.remove(lines.size() - 1);
        }
    }

    /** 渲染出用于展示的小节标题。 */
    public static String sectionTitle(int number) {
        return "## Question " + number;
    }
}
