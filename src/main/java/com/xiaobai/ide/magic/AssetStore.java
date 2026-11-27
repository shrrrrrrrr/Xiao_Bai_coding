package com.xiaobai.ide.magic;

import com.xiaobai.ide.core.Log;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 图片资源仓库：把编辑器里粘贴/插入的图片保存到项目的 {@code assets/} 目录，
 * 并返回可写进 Markdown 的相对路径。
 *
 * <p>命名规则：{@code q<题号>-<yyMMdd-HHmmss>.png}，既方便人工辨认，也不会重名。</p>
 */
public final class AssetStore {

    private final Path assetsDir;
    private final String relativePrefix;

    public AssetStore(Path assetsDir, String relativePrefix) {
        this.assetsDir = assetsDir;
        this.relativePrefix = relativePrefix == null ? "assets" : relativePrefix;
    }

    public Path getAssetsDir() {
        return assetsDir;
    }

    /**
     * 保存图片。
     *
     * @param image     图片
     * @param hint      名字提示，例如 {@code q3}
     * @param extension 扩展名，传 null 时用 png
     * @return 相对路径（用 {@code /} 分隔），例如 {@code assets/q3-251127-011230.png}
     */
    public String save(Image image, String hint, String extension) throws IOException {
        Files.createDirectories(assetsDir);
        String ext = extension == null || extension.isEmpty() ? "png" : extension.toLowerCase();
        String stamp = new SimpleDateFormat("yyMMdd-HHmmss").format(new Date());
        String base = (hint == null || hint.isEmpty() ? "img" : hint) + "-" + stamp;
        Path target = assetsDir.resolve(base + "." + ext);
        int i = 1;
        while (Files.exists(target)) {
            target = assetsDir.resolve(base + "-" + i + "." + ext);
            i++;
        }
        BufferedImage buffered = toBufferedImage(image);
        if (!ImageIO.write(buffered, ext.equals("jpg") ? "jpg" : ext, target.toFile())) {
            throw new IOException("无法写入图片格式: " + ext);
        }
        Log.info("图片已保存: " + target);
        return relativePath(target);
    }

    /** 把已有图片文件复制进 assets。 */
    public String importFile(Path source) throws IOException {
        Files.createDirectories(assetsDir);
        String name = source.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String stamp = new SimpleDateFormat("yyMMdd-HHmmss").format(new Date());
        String base = (dot > 0 ? name.substring(0, dot) : name) + "-" + stamp;
        String ext = dot > 0 ? name.substring(dot + 1) : "png";
        Path target = assetsDir.resolve(base + "." + ext);
        int i = 1;
        while (Files.exists(target)) {
            target = assetsDir.resolve(base + "-" + i + "." + ext);
            i++;
        }
        Files.copy(source, target);
        Log.info("图片已导入: " + target);
        return relativePath(target);
    }

    /** 绝对路径转 Markdown 用的相对路径。 */
    public String relativePath(Path file) {
        String rel;
        try {
            rel = assetsDir.getParent() == null ? file.getFileName().toString()
                    : assetsDir.getParent().relativize(file).toString();
        } catch (RuntimeException e) {
            rel = relativePrefix + "/" + file.getFileName().toString();
        }
        return rel.replace('\\', '/');
    }

    /** 把任意 Image 转成可写出 PNG 的 BufferedImage（处理透明通道）。 */
    public static BufferedImage toBufferedImage(Image image) {
        if (image instanceof BufferedImage) {
            return (BufferedImage) image;
        }
        int w = Math.max(1, image.getWidth(null));
        int h = Math.max(1, image.getHeight(null));
        BufferedImage buffered = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = buffered.createGraphics();
        try {
            g.drawImage(image, 0, 0, null);
        } finally {
            g.dispose();
        }
        return buffered;
    }
}
