package com.xiaobai.ide.docx;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * 极简 zip 容器读写（.docx / .xlsx 本质都是 zip + XML）。
 *
 * <p>整个包读进内存，修改其中某个条目后原样写回：其余条目（样式、主题、关系表）
 * 逐字节保持不变，因此 Word 打开时看到的排版与模板完全一致。</p>
 */
public final class ZipArchive {

    private final Map<String, byte[]> entries = new LinkedHashMap<String, byte[]>();
    private final List<String> order = new ArrayList<String>();

    private ZipArchive() {
    }

    public static ZipArchive read(Path file) throws IOException {
        ZipArchive archive = new ZipArchive();
        try (InputStream in = Files.newInputStream(file);
             ZipInputStream zin = new ZipInputStream(in, java.nio.charset.StandardCharsets.UTF_8)) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zin.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                int read;
                while ((read = zin.read(buffer)) > 0) {
                    out.write(buffer, 0, read);
                }
                archive.entries.put(entry.getName(), out.toByteArray());
                archive.order.add(entry.getName());
            }
        }
        return archive;
    }

    public boolean contains(String name) {
        return entries.containsKey(name);
    }

    public byte[] get(String name) {
        return entries.get(name);
    }

    public String getText(String name) {
        byte[] data = entries.get(name);
        return data == null ? null : new String(data, java.nio.charset.StandardCharsets.UTF_8);
    }

    public void put(String name, byte[] data) {
        if (!entries.containsKey(name)) {
            order.add(name);
        }
        entries.put(name, data);
    }

    public void putText(String name, String text) {
        put(name, text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /** 写出到目标文件。 */
    public void write(Path target) throws IOException {
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tmp = Files.createTempFile("xiaobai-docx", ".tmp");
        try (ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(tmp))) {
            for (String name : order) {
                byte[] data = entries.get(name);
                if (data == null) {
                    continue;
                }
                ZipEntry entry = new ZipEntry(name);
                zout.putNextEntry(entry);
                zout.write(data);
                zout.closeEntry();
            }
        }
        Files.move(tmp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    public List<String> entryNames() {
        return new ArrayList<String>(order);
    }
}
