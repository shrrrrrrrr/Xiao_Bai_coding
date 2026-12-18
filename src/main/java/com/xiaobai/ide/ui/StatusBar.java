package com.xiaobai.ide.ui;

import com.xiaobai.ide.core.EventBus;
import com.xiaobai.ide.core.Settings;
import com.xiaobai.ide.core.events.Events;
import com.xiaobai.ide.editor.JavaEditor;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * 底部状态栏：光标位置、缩进、编码、魔法注释统计、AI 服务状态与临时提示。
 */
public final class StatusBar extends JPanel implements Themed {

    private static final long serialVersionUID = 1L;

    private final JLabel messageLabel = new JLabel("就绪");
    private final JLabel positionLabel = new JLabel("行 1, 列 1");
    private final JLabel indentLabel = new JLabel("空格: 4");
    private final JLabel fileLabel = new JLabel("无文件");
    private final JLabel magicLabel = new JLabel("Question: 0");
    private final JLabel aiLabel = new JLabel("AI: 离线");
    private final JLabel encodingLabel = new JLabel("UTF-8");
    private final Timer messageTimer;

    public StatusBar() {
        setLayout(new BorderLayout());
        setBackground(Theme.STATUS_BG);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(3, 10, 3, 10)));
        Font font = Theme.ui(Font.PLAIN, 12);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        messageLabel.setFont(font);
        messageLabel.setForeground(Theme.TEXT);
        left.add(messageLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        for (JLabel label : new JLabel[]{positionLabel, indentLabel, fileLabel, magicLabel, aiLabel, encodingLabel}) {
            label.setFont(font);
            label.setForeground(Theme.TEXT_MUTED);
            right.add(label);
        }
        right.add(Box.createHorizontalStrut(2));

        add(left, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);

        messageTimer = new Timer(6000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                messageLabel.setText("就绪");
                messageLabel.setForeground(Theme.TEXT);
            }
        });
        messageTimer.setRepeats(false);

        EventBus.get().subscribe(Events.StatusMessageEvent.class, new java.util.function.Consumer<Events.StatusMessageEvent>() {
            @Override
            public void accept(Events.StatusMessageEvent event) {
                showMessage(event.message, event.warning);
            }
        });
        EventBus.get().subscribe(Events.CaretMovedEvent.class, new java.util.function.Consumer<Events.CaretMovedEvent>() {
            @Override
            public void accept(Events.CaretMovedEvent event) {
                positionLabel.setText("行 " + event.line + ", 列 " + event.column);
            }
        });
    }

    /** 临时消息（6 秒后恢复"就绪"）。 */
    public void showMessage(String message, boolean warning) {
        messageLabel.setText(message == null ? "" : message);
        messageLabel.setForeground(warning ? Theme.WARNING : Theme.TEXT);
        messageTimer.restart();
    }

    /** 根据当前编辑器刷新右侧信息。 */
    public void updateForEditor(JavaEditor editor) {
        if (editor == null) {
            fileLabel.setText("无文件");
            indentLabel.setText("空格: " + Settings.get().getInt("editor.tab.size", 4));
            return;
        }
        fileLabel.setText(editor.getDisplayName());
        indentLabel.setText("空格: " + editor.getTabSize());
        positionLabel.setText("行 " + editor.getCaretLine() + ", 列 " + editor.getCaretColumn());
        // 行数/字符数：用于快速判断"内容是不是真的少了"，
        // 而不是渲染没刷新（曾经出现过整片不发光的疑似截断）
        int lines = com.xiaobai.ide.core.Texts.lineCount(editor.getText());
        int chars = editor.getDocument().getLength();
        fileLabel.setText(editor.getDisplayName() + "  " + lines + " 行 / " + chars + " 字符");
    }

    /** 魔法注释统计。 */
    public void setMagicStats(int questions, int images) {
        magicLabel.setText("Question: " + questions + (images > 0 ? " · 图片: " + images : ""));
    }

    /** AI 服务名。 */
    public void setAiService(String name) {
        aiLabel.setText("AI: " + (name == null ? "离线" : name));
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width, 26);
    }

    /** 设置状态条颜色（深浅主题切换时）。 */
    public void setDark(boolean dark) {
        Color bg = dark ? new Color(0x3C, 0x3F, 0x41) : Theme.STATUS_BG;
        setBackground(bg);
        messageLabel.setForeground(dark ? new Color(0xD5, 0xD9, 0xDD) : Theme.TEXT);
        for (JLabel label : new JLabel[]{positionLabel, indentLabel, fileLabel, magicLabel, aiLabel, encodingLabel}) {
            label.setForeground(dark ? new Color(0x8B, 0x95, 0x9F) : Theme.TEXT_MUTED);
        }
        repaint();
    }

    @Override
    public void applyTheme(boolean dark) {
        setDark(dark);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.border()),
                BorderFactory.createEmptyBorder(3, 10, 3, 10)));
    }
}
