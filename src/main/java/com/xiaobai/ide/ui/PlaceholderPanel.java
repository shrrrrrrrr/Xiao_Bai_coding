package com.xiaobai.ide.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;

/**
 * 占位面板：某个模块还没接入时显示它。
 *
 * <p>它不是一块空白，而是明确告诉使用者：这里是哪个接口、由谁实现、怎么接入。
 * 评审/答辩时能直观地看到"接口先定好、实现可插拔"这件事。</p>
 */
public final class PlaceholderPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public PlaceholderPanel(String title, Class<?> serviceType, String hint) {
        setLayout(new BorderLayout());
        setBackground(Theme.PANEL_BG);

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(Theme.ACCENT_LIGHT);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));

        JLabel name = new JLabel("「" + title + "」尚未接入");
        name.setFont(Theme.ui(Font.BOLD, 14));
        name.setForeground(Theme.ACCENT);
        header.add(name);
        header.add(Box.createVerticalStrut(6));

        JLabel api = new JLabel("对接接口：" + serviceType.getName());
        api.setFont(Theme.mono(12));
        api.setForeground(Theme.TEXT_MUTED);
        header.add(api);

        add(header, BorderLayout.NORTH);

        JTextArea body = new JTextArea();
        body.setEditable(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setFont(Theme.ui(Font.PLAIN, 12));
        body.setForeground(Theme.TEXT);
        body.setBackground(Theme.PANEL_BG);
        body.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        body.setText(
                (hint == null ? "" : hint + "\n\n")
                        + "接入方式（由该模块负责人在启动时注册即可，无需改动编辑器代码）：\n\n"
                        + "    ServiceRegistry.get().register(\n"
                        + "            " + serviceType.getSimpleName() + ".class,\n"
                        + "            new 你的实现());\n\n"
                        + "注册后本面板会自动替换为该模块的界面。");
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        add(scroll, BorderLayout.CENTER);
        setPreferredSize(new Dimension(360, 200));
        setBackground(new Color(0xF7, 0xF8, 0xFA));
    }
}
