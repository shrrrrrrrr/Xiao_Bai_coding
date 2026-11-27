package com.xiaobai.ide.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * 项目级配置：{@code <项目根>/.xiaobai/lab.properties}。
 *
 * <p>它把"项目"和"实验文档"绑定起来：一个 Java 项目对应一份固定的 Markdown 实验文档
 * 和一份 Word 实验报告模板。首次打开项目时若不存在该文件，会自动生成一份带默认值的配置。</p>
 *
 * <p>配置项：</p>
 * <pre>
 * lab.name            = Lab02                     # 实验编号，用于标题与报告"实验名称"
 * doc.title           = Lab 02 Assignment         # Markdown 一级标题
 * doc.file            = Lab02 Assignment.md       # 与项目绑定的 Markdown 文档
 * doc.assetsDir       = assets                    # 图片目录
 * report.template     = report-template.docx      # Word 实验报告模板
 * report.output       = Lab02 实验报告.docx        # AI 生成后的输出文件
 * meta.class          = 252100                    # 班级
 * meta.studentId      = 25370000                  # 学号
 * meta.studentName    = BUAAer                    # 姓名
 * meta.date           =                           # 实验日期（为空则填当天）
 * </pre>
 */
public final class ProjectConfig {

    public static final String DIR = ".xiaobai";
    public static final String FILE = "lab.properties";

    private final Path projectRoot;
    private final Path configFile;
    private final Properties properties = new Properties();

    private ProjectConfig(Path projectRoot) {
        this.projectRoot = projectRoot;
        this.configFile = projectRoot.resolve(DIR).resolve(FILE);
        applyDefaults();
    }

    /**
     * 加载（不存在则创建）项目配置。
     *
     * @param projectRoot 项目根目录
     */
    public static ProjectConfig load(Path projectRoot) {
        ProjectConfig config = new ProjectConfig(projectRoot);
        if (Files.isRegularFile(config.configFile)) {
            try (InputStream in = Files.newInputStream(config.configFile)) {
                Properties loaded = new Properties();
                loaded.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
                for (String name : loaded.stringPropertyNames()) {
                    config.properties.setProperty(name, loaded.getProperty(name));
                }
            } catch (IOException e) {
                Log.warn("读取项目配置失败: " + e.getMessage());
            }
        } else {
            config.save();
        }
        return config;
    }

    private void applyDefaults() {
        String folder = projectRoot.getFileName() == null ? "Lab" : projectRoot.getFileName().toString();
        String labName = guessLabName(folder);
        properties.setProperty("lab.name", labName);
        properties.setProperty("doc.title", "Lab " + labName.replaceAll("[^0-9]", "") + " Assignment");
        properties.setProperty("doc.file", labName + " Assignment.md");
        properties.setProperty("doc.assetsDir", "assets");
        properties.setProperty("report.template", "report-template.docx");
        properties.setProperty("report.output", labName + " 实验报告.docx");
        properties.setProperty("meta.class", "252100");
        properties.setProperty("meta.studentId", "25370000");
        properties.setProperty("meta.studentName", "BUAAer");
        properties.setProperty("meta.date", "");
    }

    private static String guessLabName(String folder) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?i)lab\\s*([0-9]{1,2})").matcher(folder);
        if (m.find()) {
            String n = m.group(1);
            if (n.length() == 1) {
                n = "0" + n;
            }
            return "Lab" + n;
        }
        return "Lab02";
    }

    public void save() {
        try {
            Files.createDirectories(configFile.getParent());
            try (OutputStream out = Files.newOutputStream(configFile)) {
                properties.store(new java.io.OutputStreamWriter(out, StandardCharsets.UTF_8),
                        "Xiao_Bai_coding project config");
            }
        } catch (IOException e) {
            Log.error("保存项目配置失败", e);
        }
    }

    // ------------------------------------------------------------------ 访问

    public Path getProjectRoot() {
        return projectRoot;
    }

    public Path getConfigFile() {
        return configFile;
    }

    public String get(String key, String def) {
        String v = properties.getProperty(key);
        return v == null ? def : v;
    }

    public void set(String key, String value) {
        properties.setProperty(key, value == null ? "" : value);
    }

    public String getLabName() {
        return get("lab.name", "Lab02");
    }

    public String getDocTitle() {
        return get("doc.title", "Lab " + getLabName().replaceAll("[^0-9]", "") + " Assignment");
    }

    public String getDocFileName() {
        return get("doc.file", getLabName() + " Assignment.md");
    }

    /** Markdown 实验文档的绝对路径（位于项目根）。 */
    public Path getDocPath() {
        return projectRoot.resolve(getDocFileName());
    }

    /** 图片资源目录。 */
    public Path getAssetsDir() {
        return projectRoot.resolve(get("doc.assetsDir", "assets"));
    }

    /** 图片在 Markdown 中的相对路径写法，例如 {@code assets/xxx.png}。 */
    public String getAssetsRelativePrefix() {
        return get("doc.assetsDir", "assets");
    }

    public Path getReportTemplatePath() {
        return projectRoot.resolve(get("report.template", "report-template.docx"));
    }

    public Path getReportOutputPath() {
        return projectRoot.resolve(get("report.output", getLabName() + " 实验报告.docx"));
    }

    public String getClassName() {
        return get("meta.class", "");
    }

    public String getStudentId() {
        return get("meta.studentId", "");
    }

    public String getStudentName() {
        return get("meta.studentName", "");
    }

    public String getExperimentDate() {
        String d = get("meta.date", "");
        if (Texts.isBlank(d)) {
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("yyyy-MM-dd");
            return fmt.format(new java.util.Date());
        }
        return d;
    }

    /** 项目内所有 Java 源文件。 */
    public List<Path> listJavaFiles() {
        return new ArrayList<Path>(IoUtils.listFiles(projectRoot, ".java"));
    }

    /** 额外需要扫描的目录名（默认 src）。 */
    public List<Path> getSourceRoots() {
        List<Path> roots = new ArrayList<Path>();
        for (String candidate : new String[]{"src", "src/main/java"}) {
            Path p = projectRoot.resolve(candidate);
            if (Files.isDirectory(p)) {
                roots.add(p);
            }
        }
        if (roots.isEmpty()) {
            roots.add(projectRoot);
        }
        return roots;
    }

    public static Path defaultProjectRoot() {
        return Paths.get(System.getProperty("user.home"), "XiaoBaiProjects");
    }
}
