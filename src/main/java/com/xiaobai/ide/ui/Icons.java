package com.xiaobai.ide.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

/**
 * 纯代码绘制的图标（不依赖任何图片资源，换主题也不会糊）。
 *
 * <p>用工厂方法按名字取图标，工具栏与菜单共用，保证观感统一。</p>
 */
public final class Icons {

    public enum Glyph {
        NEW_FILE, OPEN, SAVE, RUN, DEBUG, STOP, TERMINAL, CONSOLE,
        SEARCH, SETTINGS, PROJECT, MARKDOWN, WORD, AI, FOLDER, FILE_JAVA,
        COMMENT, FORMAT, ZOOM_IN, ZOOM_OUT, HELP, CLOSE
    }

    private Icons() {
    }

    public static Icon of(Glyph glyph) {
        return new VectorIcon(glyph, 16);
    }

    public static Icon of(Glyph glyph, int size) {
        return new VectorIcon(glyph, size);
    }

    /** 矢量图标实现。 */
    private static final class VectorIcon implements Icon {
        private final Glyph glyph;
        private final int size;

        VectorIcon(Glyph glyph, int size) {
            this.glyph = glyph;
            this.size = size;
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
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(x, y);
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                draw(g2);
            } finally {
                g2.dispose();
            }
        }

        private void draw(Graphics2D g) {
            int s = size;
            Color ink = new Color(0x4A, 0x55, 0x63);
            Color accent = new Color(0x35, 0x74, 0xC4);
            Color green = new Color(0x2E, 0x8B, 0x57);
            Color red = new Color(0xD0, 0x42, 0x2B);
            Color amber = new Color(0xC9, 0x8A, 0x1B);
            switch (glyph) {
                case NEW_FILE: {
                    g.setColor(ink);
                    g.drawRect(s / 5, s / 8, s * 3 / 5, s * 3 / 4);
                    g.setColor(accent);
                    g.drawLine(s / 2, s / 3, s / 2, s * 2 / 3);
                    g.drawLine(s / 3, s / 2, s * 2 / 3, s / 2);
                    break;
                }
                case OPEN: {
                    g.setColor(ink);
                    g.drawRect(s / 8, s / 4, s * 3 / 4, s / 2);
                    g.drawLine(s / 8, s / 4, s * 3 / 8, s / 8);
                    g.drawLine(s * 3 / 8, s / 8, s * 5 / 8, s / 8);
                    g.drawLine(s * 5 / 8, s / 8, s * 5 / 8, s / 4);
                    break;
                }
                case SAVE: {
                    g.setColor(ink);
                    g.drawRect(s / 6, s / 6, s * 2 / 3, s * 2 / 3);
                    g.setColor(accent);
                    g.fillRect(s / 3, s / 6, s / 3, s / 4);
                    g.setColor(ink);
                    g.drawRect(s / 4, s / 2, s / 2, s / 3);
                    break;
                }
                case RUN: {
                    g.setColor(green);
                    Path2D p = new Path2D.Float();
                    p.moveTo(s * 0.3, s * 0.22);
                    p.lineTo(s * 0.8, s * 0.5);
                    p.lineTo(s * 0.3, s * 0.78);
                    p.closePath();
                    g.fill(p);
                    break;
                }
                case DEBUG: {
                    g.setColor(amber);
                    g.fillOval(s / 4, s / 4, s / 2, s / 2);
                    g.setColor(ink);
                    g.drawLine(s / 2, s / 8, s / 2, s / 4);
                    g.drawLine(s / 8, s / 2, s / 4, s / 2);
                    g.drawLine(s * 3 / 4, s / 2, s * 7 / 8, s / 2);
                    break;
                }
                case STOP: {
                    g.setColor(red);
                    g.fillRect(s / 4, s / 4, s / 2, s / 2);
                    break;
                }
                case TERMINAL: {
                    g.setColor(new Color(0x2B, 0x2B, 0x2B));
                    g.fillRect(s / 8, s / 5, s * 3 / 4, s * 3 / 5);
                    g.setColor(new Color(0x7C, 0xE3, 0x8B));
                    g.drawString(">_", 3, (int) (s * 0.66));
                    break;
                }
                case CONSOLE: {
                    g.setColor(ink);
                    g.drawRect(s / 8, s / 5, s * 3 / 4, s * 3 / 5);
                    g.setColor(accent);
                    g.drawLine(s / 4, s / 2, s * 3 / 4, s / 2);
                    g.drawLine(s / 4, s / 2 + 3, s / 2, s / 2 + 3);
                    break;
                }
                case SEARCH: {
                    g.setColor(ink);
                    g.drawOval(s / 6, s / 6, s / 2, s / 2);
                    g.drawLine(s * 11 / 16, s * 11 / 16, s * 7 / 8, s * 7 / 8);
                    break;
                }
                case SETTINGS: {
                    g.setColor(ink);
                    g.drawOval(s / 4, s / 4, s / 2, s / 2);
                    for (int i = 0; i < 6; i++) {
                        double angle = Math.PI * i / 3;
                        int x1 = (int) (s / 2 + Math.cos(angle) * s * 0.28);
                        int y1 = (int) (s / 2 + Math.sin(angle) * s * 0.28);
                        int x2 = (int) (s / 2 + Math.cos(angle) * s * 0.42);
                        int y2 = (int) (s / 2 + Math.sin(angle) * s * 0.42);
                        g.drawLine(x1, y1, x2, y2);
                    }
                    break;
                }
                case PROJECT: {
                    g.setColor(accent);
                    g.drawRect(s / 8, s / 3, s * 3 / 4, s / 2);
                    g.drawRect(s / 8, s / 8, s / 2, s / 5);
                    break;
                }
                case MARKDOWN: {
                    g.setColor(new Color(0x33, 0x33, 0x33));
                    g.drawRect(s / 10, s / 4, s * 4 / 5, s / 2);
                    g.setColor(accent);
                    g.drawString("M", s / 4, (int) (s * 0.68));
                    break;
                }
                case WORD: {
                    g.setColor(new Color(0x2B, 0x57, 0x9A));
                    g.drawRect(s / 8, s / 6, s * 3 / 4, s * 2 / 3);
                    g.setColor(Color.WHITE);
                    g.drawString("W", s / 4, (int) (s * 0.68));
                    break;
                }
                case AI: {
                    g.setColor(new Color(0x7B, 0x4F, 0xC4));
                    g.drawOval(s / 8, s / 8, s * 3 / 4, s * 3 / 4);
                    g.setColor(Color.WHITE);
                    g.drawString("AI", s / 5, (int) (s * 0.65));
                    break;
                }
                case FOLDER: {
                    g.setColor(amber);
                    g.fillRect(s / 8, s / 3, s * 3 / 4, s / 2);
                    g.setColor(amber.darker());
                    g.drawRect(s / 8, s / 3, s * 3 / 4, s / 2);
                    break;
                }
                case FILE_JAVA: {
                    g.setColor(ink);
                    g.drawRect(s / 4, s / 8, s / 2, s * 3 / 4);
                    g.setColor(new Color(0xC8, 0x5B, 0x2B));
                    g.drawString("J", s * 5 / 12, (int) (s * 0.7));
                    break;
                }
                case COMMENT: {
                    g.setColor(green);
                    g.drawLine(s / 6, s / 3, s * 5 / 6, s / 3);
                    g.drawLine(s / 6, s / 2, s * 5 / 6, s / 2);
                    g.drawLine(s / 6, s * 2 / 3, s * 2 / 3, s * 2 / 3);
                    break;
                }
                case FORMAT: {
                    g.setColor(ink);
                    g.drawLine(s / 6, s / 4, s * 5 / 6, s / 4);
                    g.drawLine(s / 3, s / 2, s * 5 / 6, s / 2);
                    g.drawLine(s / 6, s * 3 / 4, s * 2 / 3, s * 3 / 4);
                    break;
                }
                case ZOOM_IN:
                case ZOOM_OUT: {
                    g.setColor(ink);
                    g.drawOval(s / 6, s / 6, s / 2, s / 2);
                    g.drawLine(s * 11 / 16, s * 11 / 16, s * 7 / 8, s * 7 / 8);
                    g.setColor(accent);
                    g.drawLine(s / 4, s * 5 / 16, s * 7 / 16, s * 5 / 16);
                    if (glyph == Glyph.ZOOM_IN) {
                        g.drawLine(s * 5 / 16, s / 4, s * 5 / 16, s * 7 / 16);
                    }
                    break;
                }
                case HELP: {
                    g.setColor(accent);
                    g.drawOval(s / 8, s / 8, s * 3 / 4, s * 3 / 4);
                    g.drawString("?", s * 5 / 12, (int) (s * 0.68));
                    break;
                }
                case CLOSE:
                default: {
                    g.setColor(ink);
                    g.drawLine(s / 4, s / 4, s * 3 / 4, s * 3 / 4);
                    g.drawLine(s * 3 / 4, s / 4, s / 4, s * 3 / 4);
                    break;
                }
            }
        }
    }
}
