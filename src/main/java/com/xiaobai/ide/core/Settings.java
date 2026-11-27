package com.xiaobai.ide.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * 全局用户设置（IDE 外观、编辑器行为、AI 接入参数等）。
 *
 * <p>配置文件位于 {@code ~/.xiaobai-ide/settings.properties}，纯文本，便于答辩演示时现场修改。
 * 项目级设置请使用 {@code .xiaobai/lab.properties}（见 {@link ProjectConfig}）。</p>
 */
public final class Settings {

    private static final String DIR_NAME = ".xiaobai-ide";
    private static final String FILE_NAME = "settings.properties";

    private static final Settings INSTANCE = new Settings();

    private final Properties properties = new Properties();
    private Path file;

    private Settings() {
        load();
    }

    public static Settings get() {
        return INSTANCE;
    }

    // ------------------------------------------------------------------ 默认值

    /** 字号默认值。 */
    public static final int DEFAULT_FONT_SIZE = 15;

    private void applyDefaults() {
        properties.setProperty("editor.font.family", defaultMonoFont());
        properties.setProperty("editor.font.size", String.valueOf(DEFAULT_FONT_SIZE));
        properties.setProperty("editor.tab.size", "4");
        properties.setProperty("editor.show.lineNumbers", "true");
        properties.setProperty("editor.show.whitespace", "false");
        properties.setProperty("editor.auto.completion", "true");
        properties.setProperty("editor.auto.closeBrackets", "true");
        properties.setProperty("editor.highlight.currentLine", "true");
        properties.setProperty("editor.theme", "light");

        properties.setProperty("magic.qqq.enabled", "true");
        properties.setProperty("magic.markdown.sync", "true");

        properties.setProperty("ai.provider", "offline");
        properties.setProperty("ai.baseUrl", "https://api.openai.com/v1");
        properties.setProperty("ai.model", "gpt-4o-mini");
        properties.setProperty("ai.apiKey", "");
        properties.setProperty("ai.timeoutSeconds", "60");
    }

    private static String defaultMonoFont() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return "Consolas";
        }
        if (os.contains("mac")) {
            return "Menlo";
        }
        return "Monospaced";
    }

    // ------------------------------------------------------------------ 读写

    private void load() {
        applyDefaults();
        Path dir = Paths.get(System.getProperty("user.home"), DIR_NAME);
        file = dir.resolve(FILE_NAME);
        if (!Files.isRegularFile(file)) {
            return;
        }
        try (InputStream in = Files.newInputStream(file)) {
            Properties loaded = new Properties();
            loaded.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
            for (String name : loaded.stringPropertyNames()) {
                properties.setProperty(name, loaded.getProperty(name));
            }
        } catch (IOException e) {
            Log.warn("读取设置失败，使用默认值: " + e.getMessage());
        }
    }

    /** 保存到磁盘。 */
    public synchronized void save() {
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(new java.io.OutputStreamWriter(out, StandardCharsets.UTF_8),
                        "Xiao_Bai_coding IDE settings");
            }
        } catch (IOException e) {
            Log.error("保存设置失败", e);
        }
    }

    // ------------------------------------------------------------------ 访问器

    public String getString(String key, String def) {
        String v = properties.getProperty(key);
        return v == null ? def : v;
    }

    public void setString(String key, String value) {
        if (value == null) {
            properties.remove(key);
        } else {
            properties.setProperty(key, value);
        }
    }

    public int getInt(String key, int def) {
        try {
            return Integer.parseInt(properties.getProperty(key, String.valueOf(def)).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public void setInt(String key, int value) {
        properties.setProperty(key, String.valueOf(value));
    }

    public boolean getBoolean(String key, boolean def) {
        String v = properties.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    public void setBoolean(String key, boolean value) {
        properties.setProperty(key, String.valueOf(value));
    }

    /** 最近打开的项目列表（换行分隔）。 */
    public List<String> getRecentProjects() {
        String raw = getString("recent.projects", "");
        List<String> list = new ArrayList<String>();
        for (String line : raw.split("\\r?\\n")) {
            if (!line.trim().isEmpty()) {
                list.add(line.trim());
            }
        }
        return list;
    }

    public void pushRecentProject(String path) {
        List<String> list = getRecentProjects();
        list.remove(path);
        list.add(0, path);
        while (list.size() > 10) {
            list.remove(list.size() - 1);
        }
        StringBuilder sb = new StringBuilder();
        for (String s : list) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(s);
        }
        setString("recent.projects", sb.toString());
        save();
    }

    public List<String> keys() {
        List<String> keys = new ArrayList<String>(properties.stringPropertyNames());
        Collections.sort(keys);
        return keys;
    }

    public Path getFile() {
        return file;
    }
}
