package com.xiaobai.ide.ui;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/**
 * 扁平滚动条：细、无箭头、颜色跟随主题。
 *
 * <p>Windows L&F 的滚动条是浅灰 3D 样式，在深色编辑器里非常突兀，
 * 而且同样忽略 {@code UIManager} 配色，所以单独实现一个。</p>
 */
public final class FlatScrollBarUI extends BasicScrollBarUI {

    @Override
    protected void configureScrollBarColors() {
        trackColor = Theme.panelBg();
        thumbColor = Theme.isDark() ? new Color(0x5A, 0x5F, 0x63) : new Color(0xC4, 0xCA, 0xD2);
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return zeroButton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return zeroButton();
    }

    private JButton zeroButton() {
        JButton button = new JButton();
        Dimension zero = new Dimension(0, 0);
        button.setPreferredSize(zero);
        button.setMinimumSize(zero);
        button.setMaximumSize(zero);
        button.setBorder(null);
        return button;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
        g.setColor(Theme.panelBg());
        g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
        if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.isDark() ? new Color(0x5A, 0x5F, 0x63) : new Color(0xC4, 0xCA, 0xD2));
            int arc = 8;
            g2.fillRoundRect(thumbBounds.x + 2, thumbBounds.y + 2,
                    Math.max(1, thumbBounds.width - 4), Math.max(1, thumbBounds.height - 4), arc, arc);
        } finally {
            g2.dispose();
        }
    }

    @Override
    protected Dimension getMinimumThumbSize() {
        return new Dimension(8, 30);
    }

    /** 套用到某个滚动条。 */
    public static void install(JScrollBar bar) {
        if (!(bar.getUI() instanceof FlatScrollBarUI)) {
            bar.setUI(new FlatScrollBarUI());
        }
        bar.setBackground(Theme.panelBg());
        bar.setUnitIncrement(16);
        bar.setOpaque(true);
    }
}
