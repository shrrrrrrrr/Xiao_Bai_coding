package com.xiaobai.ide.magic;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Markdown 图片语法的极简工具：识别 {@code ![alt](path)}。
 */
public final class MarkdownImages {

    private static final Pattern IMAGE = Pattern.compile("!\\[([^\\]]*)\\]\\(([^)]+)\\)");

    private MarkdownImages() {
    }

    /** 提取一行中第一个图片的路径，没有则返回 null。 */
    public static String extractPath(String line) {
        if (line == null) {
            return null;
        }
        Matcher m = IMAGE.matcher(line);
        return m.find() ? m.group(2).trim() : null;
    }

    /** 是否是纯图片行（除图片外没有其它内容）。 */
    public static boolean isImageOnlyLine(String line) {
        if (line == null) {
            return false;
        }
        String trimmed = line.trim();
        if (!trimmed.startsWith("![")) {
            return false;
        }
        Matcher m = IMAGE.matcher(trimmed);
        return m.find() && m.end() == trimmed.length();
    }

    /** 生成图片 Markdown。 */
    public static String toMarkdown(String alt, String relativePath) {
        String a = alt == null ? "" : alt.replace("]", "）");
        return "![" + a + "](" + relativePath + ")";
    }

    /** 把图片路径转成可读的替代文字。 */
    public static String altFromPath(String path) {
        if (path == null) {
            return "图片";
        }
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        String name = slash >= 0 ? path.substring(slash + 1) : path;
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }
}
