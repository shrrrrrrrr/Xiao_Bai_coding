package com.xiaobai.ide.ui;

import javax.swing.JTabbedPane;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.Rectangle;

/**
 * 扁平标签页 UI：自己画选中/未选中底色与细边框。
 *
 * <p>为什么需要它：Windows 的 System L&F 会用系统渐变绘制标签区，
 * 完全忽略 {@code UIManager} 里的颜色，导致切到深色主题时
 * "只有代码区变了、标签页还是白的"。换成这个 UI 后颜色由 {@link Theme} 决定。</p>
 */
public final class FlatTabbedPaneUI extends BasicTabbedPaneUI {

    @Override
    protected void installDefaults() {
        super.installDefaults();
        tabAreaInsets = new Insets(2, 4, 0, 4);
        tabInsets = new Insets(4, 10, 4, 10);
        selectedTabPadInsets = new Insets(0, 0, 0, 0);
    }

    @Override
    protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                                      int x, int y, int w, int h, boolean isSelected) {
        Color color = isSelected ? Theme.tabActive() : Theme.tabInactive();
        g.setColor(color);
        g.fillRect(x, y, w, h);
    }

    @Override
    protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                                  int x, int y, int w, int h, boolean isSelected) {
        g.setColor(Theme.border());
        g.drawLine(x, y + h - 1, x + w - 1, y + h - 1);
        if (isSelected) {
            g.setColor(Theme.accent());
            g.drawLine(x, y, x + w - 1, y);
        }
    }

    @Override
    protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects, int tabIndex,
                                       Rectangle iconRect, Rectangle textRect, boolean isSelected) {
        // 不画虚线焦点框，保持干净
    }

    @Override
    protected int getTabLabelShiftY(int tabPlacement, int tabIndex, boolean isSelected) {
        return 0;
    }

    /** 给整个标签面板套用本 UI。 */
    public static void install(JTabbedPane pane) {
        if (!(pane.getUI() instanceof FlatTabbedPaneUI)) {
            pane.setUI(new FlatTabbedPaneUI());
        }
        pane.setOpaque(true);
        pane.setBackground(Theme.panelBg());
        pane.setForeground(Theme.text());
    }
}
