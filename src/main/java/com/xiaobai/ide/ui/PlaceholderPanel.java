package com.xiaobai.ide.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * 占位面板：某个模块还没接入时显示它。
 *
 * <p>它不是一块空白，而是明确告诉使用者：这里是哪个接口、由谁实现、怎么接入。
 * 评审/答辩时能直观看到"接口先定好、实现可插拔"。</p>
 */
public final class PlaceholderPanel extends JPanel implements Themed {

    private static final long serialVersionUID = 1L;

    private final JPanel header = new JPanel(new GridLayout(2, 1, 0, 2));
    private final JLabel nameLabel;
    private final JLabel apiLabel;
    private final JTextArea body = new JTextArea();

    public PlaceholderPanel(String title, Class<?> serviceType, String hint) {
        setLayout(new BorderLayout());
        setBackground(Theme.panelBg());

        header.setBackground(Theme.accentLight());
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.border()),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));

        nameLabel = new JLabel("「" + title + "」尚未接入");
        nameLabel.setFont(Theme.ui(Font.BOLD, 13));
        nameLabel.setForeground(Theme.accent());
        apiLabel = new JLabel("对接接口：" + serviceType.getName());
        apiLabel.setFont(Theme.mono(11));
        apiLabel.setForeground(Theme.textMuted());
        header.add(nameLabel);
        header.add(apiLabel);
        add(header, BorderLayout.NORTH);

        body.setEditable(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setFont(Theme.ui(Font.PLAIN, 12));
        body.setForeground(Theme.text());
        body.setBackground(Theme.panelBg());
        body.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        body.setText((hint == null ? "" : hint + "\n\n")
                + "接入方式（由该模块负责人在启动时注册即可，无需改动编辑器代码）：\n\n"
                + "    ServiceRegistry.get().register(\n"
                + "            " + serviceType.getSimpleName() + ".class,\n"
                + "            你的实现实例);\n\n"
                + "注册后本面板会自动替换为该模块的界面。");
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.panelBg());
        add(scroll, BorderLayout.CENTER);
        setPreferredSize(new Dimension(360, 220));
        setMinimumSize(new Dimension(120, 60));
    }

    @Override
    public void applyTheme(boolean dark) {
        setBackground(Theme.panelBg());
        header.setBackground(Theme.accentLight());
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.border()),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        nameLabel.setForeground(Theme.accent());
        apiLabel.setForeground(Theme.textMuted());
        body.setBackground(Theme.panelBg());
        body.setForeground(Theme.text());
        body.setCaretColor(Theme.text());
        for (java.awt.Component child : getComponents()) {
            if (child instanceof JScrollPane) {
                ((JScrollPane) child).getViewport().setBackground(Theme.panelBg());
            }
        }
        repaint();
    }
}
