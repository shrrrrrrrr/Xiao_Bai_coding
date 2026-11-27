package com.xiaobai.ide.core;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件读写工具。统一使用 UTF-8，并处理 BOM。
 *
 * <p>注意：Java 8 在中文 Windows 上默认字符集是 GBK，因此本项目所有文本 I/O
 * 都显式指定 {@link StandardCharsets#UTF_8}。</p>
 */
public final class IoUtils {

    public static final Charset UTF8 = StandardCharsets.UTF_8;

    private IoUtils() {
    }

    /** 读取文本，自动去除 UTF-8 BOM。 */
    public static String readUtf8(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        return decode(bytes);
    }

    /** 解码字节为字符串，自动去除 BOM。 */
    public static String decode(byte[] bytes) {
        int offset = 0;
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB
                && (bytes[2] & 0xFF) == 0xBF) {
            offset = 3;
        }
        return new String(bytes, offset, bytes.length - offset, UTF8);
    }

    /** 以 UTF-8 写入文本（覆盖）。 */
    public static void writeUtf8(Path file, String content) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(file, content.getBytes(UTF8));
    }

    /** 以 UTF-8 追加。 */
    public static void appendUtf8(Path file, String content) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(file, content.getBytes(UTF8), java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.APPEND);
    }

    public static void copy(Path from, Path to) throws IOException {
        Path parent = to.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
    }

    /** 递归列出目录下的指定后缀文件（不跟随符号链接）。 */
    public static List<Path> listFiles(Path root, String suffix) {
        List<Path> result = new ArrayList<Path>();
        if (root == null || !Files.isDirectory(root)) {
            return result;
        }
        try {
            Files.walkFileTree(root, new java.nio.file.SimpleFileVisitor<Path>() {
                @Override
                public java.nio.file.FileVisitResult visitFile(Path file,
                        java.nio.file.attribute.BasicFileAttributes attrs) {
                    String name = file.getFileName().toString();
                    if (suffix == null || name.endsWith(suffix)) {
                        result.add(file);
                    }
                    return java.nio.file.FileVisitResult.CONTINUE;
                }

                @Override
                public java.nio.file.FileVisitResult preVisitDirectory(Path dir,
                        java.nio.file.attribute.BasicFileAttributes attrs) {
                    String name = dir.getFileName() == null ? "" : dir.getFileName().toString();
                    if (name.startsWith(".") && !dir.equals(root)) {
                        return java.nio.file.FileVisitResult.SKIP_SUBTREE;
                    }
                    if ("build".equals(name) || "out".equals(name) || "target".equals(name)) {
                        return java.nio.file.FileVisitResult.SKIP_SUBTREE;
                    }
                    return java.nio.file.FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            Log.warn("遍历目录失败: " + root + " -> " + e.getMessage());
        }
        return result;
    }

    /** 生成不重名的文件路径。 */
    public static Path uniquePath(Path dir, String baseName, String suffix) {
        Path candidate = dir.resolve(baseName + suffix);
        int i = 1;
        while (Files.exists(candidate)) {
            candidate = dir.resolve(baseName + "-" + i + suffix);
            i++;
        }
        return candidate;
    }
}
