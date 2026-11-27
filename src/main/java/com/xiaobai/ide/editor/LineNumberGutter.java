package com.xiaobai.ide.editor;

import com.xiaobai.ide.editor.theme.EditorTheme;

import javax.swing.JComponent;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.Element;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/**
 * 行号栏。
 *
 * <p>绘制在编辑器的左侧（作为 JScrollPane 的 rowHeader），同时承担"当前行号高亮"
 * 与"行号栏分隔线"的绘制。行号宽度随总行数变化，超过 9999 行也不会错位。</p>
 */
public final class LineNumberGutter extends JComponent {

    private static final long serialVersionUID = 1L;

    private final JavaEditor editor;
    private int currentLine = 1;

    public LineNumberGutter(JavaEditor editor) {
        this.editor = editor;
        setOpaque(true);
        setFont(editor.getFont());
    }

    /** 由编辑器在光标移动时调用。 */
    public void setCurrentLine(int line) {
        if (this.currentLine != line) {
            this.currentLine = line;
            repaint();
        }
    }

    private int lineCount() {
        Document doc = editor.getDocument();
        Element root = doc.getDefaultRootElement();
        return Math.max(1, root.getElementCount());
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int digits = String.valueOf(lineCount()).length();
        int width = fm.charWidth('0') * Math.max(2, digits) + 18;
        return new Dimension(width, editor.getHeight());
    }

    @Override
    public void setFont(Font font) {
        super.setFont(font);
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            EditorTheme theme = EditorTheme.current();
            int width = getWidth();
            int height = getHeight();
            g2.setColor(theme.gutterBackground);
            g2.fillRect(0, 0, width, height);

            FontMetrics fm = g2.getFontMetrics(getFont());
            int lineHeight = editor.getLineHeight();
            if (lineHeight <= 0) {
                lineHeight = fm.getHeight();
            }

            Rectangle clip = g2.getClipBounds();
            if (clip == null) {
                clip = new Rectangle(0, 0, width, height);
            }

            Document doc = editor.getDocument();
            Element root = doc.getDefaultRootElement();
            int count = root.getElementCount();

            // 计算可视区域对应的行范围
            int firstLine = Math.max(1, (clip.y - editor.getInsets().top) / lineHeight + 1);
            int lastLine = Math.min(count, (clip.y + clip.height) / lineHeight + 2);

            for (int line = firstLine; line <= lastLine; line++) {
                Element el = root.getElement(line - 1);
                int y;
                try {
                    Rectangle r = editor.modelToView(el.getStartOffset());
                    if (r == null) {
                        continue;
                    }
                    y = r.y;
                } catch (BadLocationException e) {
                    continue;
                }
                boolean current = line == currentLine;
                if (current) {
                    g2.setColor(theme.dark ? theme.currentLine : new Color(0xED, 0xF2, 0xFE));
                    g2.fillRect(0, y, width - 1, lineHeight);
                }
                g2.setColor(current ? theme.gutterCurrentLine : theme.gutterForeground);
                String text = String.valueOf(line);
                int textWidth = fm.stringWidth(text);
                g2.drawString(text, width - textWidth - 8, y + fm.getAscent() + 1);
            }

            g2.setColor(theme.gutterBorder);
            g2.drawLine(width - 1, 0, width - 1, height);
        } finally {
            g2.dispose();
        }
    }
}
