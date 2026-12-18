package com.xiaobai.ide.ui;

import javax.swing.Icon;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.util.HashMap;
import java.util.Map;

/**
 * 图标工厂：把 {@link AntIcons} 里的官方 SVG 数据渲染成 Swing {@link Icon}。
 *
 * <p>设计要点：</p>
 * <ul>
 *   <li><b>不手绘</b>：几何形状来自 Ant Design 官方 {@code @ant-design/icons-svg}，
 *       与 <a href="https://ant.design/components/icon-cn">ant.design</a> 完全一致；</li>
 *   <li><b>零依赖</b>：不引入 jar，路径数据内嵌、用 {@link SvgPath} 解析；</li>
 *   <li><b>可换色</b>：同一形状按用途着色（运行绿、停止红、Word 蓝……）；</li>
 *   <li><b>可缩放</b>：矢量绘制，16/18/24 像素都清晰。</li>
 * </ul>
 */
public final class Icons {

    private Icons() {
    }

    /** 语义化图标名，调用方只认这些名字，不关心底层是哪个 Ant 图标。 */
    public enum Glyph {
        NEW_FILE("FileAddOutlined", 0x4A5563),
        OPEN("FolderOpenOutlined", 0x4A5563),
        SAVE("SaveOutlined", 0x4A5563),
        RUN("CaretRightOutlined", 0x2E8B57),
        DEBUG("BugOutlined", 0xC98A1B),
        STOP("StopOutlined", 0xD0422B),
        TERMINAL("CodeOutlined", 0x2B2B2B),
        CONSOLE("DesktopOutlined", 0x4A5563),
        SEARCH("SearchOutlined", 0x4A5563),
        SETTINGS("SettingOutlined", 0x4A5563),
        PROJECT("ProjectOutlined", 0x3574C4),
        MARKDOWN("FileMarkdownOutlined", 0x2F6F9F),
        WORD("FileWordOutlined", 0x2B579A),
        AI("RobotOutlined", 0x7B4FC4),
        FOLDER("FolderOutlined", 0xC98A1B),
        FILE_JAVA("FileOutlined", 0x4A5563),
        COMMENT("CommentOutlined", 0x2E8B57),
        FORMAT("AlignLeftOutlined", 0x4A5563),
        ZOOM_IN("ZoomInOutlined", 0x4A5563),
        ZOOM_OUT("ZoomOutOutlined", 0x4A5563),
        HELP("QuestionCircleOutlined", 0x3574C4),
        CLOSE("CloseOutlined", 0x4A5563),
        MAGIC("ExperimentOutlined", 0x7B4FC4),
        BOLT("ThunderboltOutlined", 0xC98A1B);

        final String antName;
        final Color color;

        Glyph(String antName, int rgb) {
            this.antName = antName;
            this.color = new Color(rgb);
        }
    }

    /** 解析过的路径缓存（形状与颜色无关，可复用）。 */
    private static final Map<String, Path2D.Double> PATH_CACHE = new HashMap<String, Path2D.Double>();
    private static final Map<String, double[]> VIEW_CACHE = new HashMap<String, double[]>();

    public static Icon of(Glyph glyph) {
        return of(glyph, 16);
    }

    public static Icon of(Glyph glyph, int size) {
        return of(glyph, size, colorFor(glyph));
    }

    /**
     * 深色主题下把图标调亮，否则深色图标在深色底上几乎看不见。
     *
     * <p>保留色相（运行仍是绿、停止仍是红），只提高亮度。</p>
     */
    private static Color colorFor(Glyph glyph) {
        if (!Theme.isDark()) {
            return glyph.color;
        }
        Color base = glyph.color;
        float[] hsb = Color.RGBtoHSB(base.getRed(), base.getGreen(), base.getBlue(), null);
        // 深色模式下统一提高亮度、略降饱和度，保证在 #2B2B2B 上有足够对比
        return Color.getHSBColor(hsb[0], Math.min(1f, hsb[1] * 0.75f), 0.92f);
    }

    public static Icon of(Glyph glyph, int size, Color color) {
        return new SvgIcon(glyph, size, color);
    }

    /** 按名字取（供调试/扩展使用）。 */
    public static Icon ofName(String antName, int size, Color color) {
        return new NamedIcon(antName, size, color);
    }

    // ------------------------------------------------------------------ 渲染

    private static Path2D.Double pathFor(String antName) {
        synchronized (PATH_CACHE) {
            Path2D.Double cached = PATH_CACHE.get(antName);
            if (cached != null) {
                return cached;
            }
            String[] row = findRow(antName);
            if (row == null) {
                return null;
            }
            Path2D.Double merged = new Path2D.Double(Path2D.WIND_NON_ZERO);
            for (int i = 2; i < row.length; i++) {
                merged.append(SvgPath.parse(row[i]), false);
            }
            PATH_CACHE.put(antName, merged);
            VIEW_CACHE.put(antName, parseViewBox(row[1]));
            return merged;
        }
    }

    private static double[] viewFor(String antName) {
        double[] cached = VIEW_CACHE.get(antName);
        return cached == null ? new double[]{0, 0, 1024} : cached;
    }

    private static String[] findRow(String antName) {
        for (String[] row : AntIcons.DATA) {
            if (row[0].equals(antName)) {
                return row;
            }
        }
        return null;
    }

    /** "64 64 896 896" → {minX, minY, width}。 */
    private static double[] parseViewBox(String viewBox) {
        String[] parts = viewBox.trim().split("\\s+");
        if (parts.length != 4) {
            return new double[]{0, 0, 1024};
        }
        try {
            return new double[]{Double.parseDouble(parts[0]), Double.parseDouble(parts[1]),
                    Double.parseDouble(parts[2])};
        } catch (NumberFormatException e) {
            return new double[]{0, 0, 1024};
        }
    }

    /** 通用 SVG 图标。 */
    private static class NamedIcon implements Icon {
        private final String antName;
        private final int size;
        private final Color color;

        NamedIcon(String antName, int size, Color color) {
            this.antName = antName;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Path2D.Double path = pathFor(antName);
            if (path == null) {
                return;
            }
            double[] view = viewFor(antName);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                double scale = size / Math.max(1.0, view[2]);
                AffineTransform transform = new AffineTransform();
                transform.translate(x, y);
                transform.scale(scale, scale);
                transform.translate(-view[0], -view[1]);
                g2.transform(transform);
                g2.setColor(color);
                g2.fill(path);
            } finally {
                g2.dispose();
            }
        }
    }

    /** 语义化图标（名字 + 默认色）。 */
    private static final class SvgIcon extends NamedIcon {
        SvgIcon(Glyph glyph, int size, Color color) {
            super(glyph.antName, size, color);
        }
    }

    /** 清空缓存（换主题时如果需要重算颜色可用；形状不变时其实不需要）。 */
    public static void clearCache() {
        synchronized (PATH_CACHE) {
            PATH_CACHE.clear();
            VIEW_CACHE.clear();
        }
    }
}
