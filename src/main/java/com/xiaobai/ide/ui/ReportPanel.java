package com.xiaobai.ide.ui;

import com.xiaobai.ide.api.IdeServices;
import com.xiaobai.ide.api.WordViewService;
import com.xiaobai.ide.core.EventBus;
import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.ProjectConfig;
import com.xiaobai.ide.core.events.Events;
import com.xiaobai.ide.report.ReportContent;
import com.xiaobai.ide.report.ReportSection;
import com.xiaobai.ide.report.ReportService;
import com.xiaobai.ide.report.WordReportWriter;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 实验报告面板：把 SSS / TTT 注释变成 Word 报告里的两段文字。
 *
 * <p>界面上只有三个动作，对应需求里的三个环节：</p>
 * <ol>
 *   <li><b>提取要点</b>：扫描项目内所有 Java 文件的 SSS/TTT 注释；</li>
 *   <li><b>AI 总结</b>：把要点交给 AI（未配置则用离线启发式）生成报告文字；</li>
 *   <li><b>写入报告</b>：写进 Word 模板对应单元格，并通知 Word 编辑器刷新。</li>
 * </ol>
 *
 * <p>文字框可手工微调，避免"AI 写得不合适只能重来"。</p>
 */
public final class ReportPanel extends JPanel implements Themed {

    private static final long serialVersionUID = 1L;

    private final ReportService service;
    private final JTextArea difficultyArea = new JTextArea(6, 30);
    private final JTextArea summaryArea = new JTextArea(6, 30);
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel sourceLabel = new JLabel(" ");
    private final JButton extractButton = new JButton("提取要点");
    private final JButton aiButton = new JButton("AI 总结");
    private final JButton writeButton = new JButton("写入 Word 报告");
    private final JButton openButton = new JButton("打开报告");
    private ReportContent content = new ReportContent();

    public ReportPanel(ReportService service) {
        this.service = service;
        setLayout(new BorderLayout());
        setBackground(Theme.PANEL_BG);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.PANEL_HEADER);
        header.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 6));
        JLabel title = new JLabel("实验报告（Word）");
        title.setFont(Theme.ui(Font.BOLD, 12));
        header.add(title, BorderLayout.WEST);
        JLabel tip = new JLabel("SSS / TTT 注释 → AI → 模板");
        tip.setFont(Theme.ui(Font.PLAIN, 11));
        tip.setForeground(Theme.TEXT_MUTED);
        header.add(tip, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // 按钮条
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        toolbar.setBackground(Theme.PANEL_BG);
        styleButton(extractButton);
        styleButton(aiButton);
        styleButton(writeButton);
        styleButton(openButton);
        extractButton.setToolTipText("扫描代码里的 SSS / TTT 注释（Ctrl+Alt+R）");
        aiButton.setToolTipText("把要点交给 AI 生成正文");
        writeButton.setToolTipText("写入 .docx 模板的两个栏目");
        toolbar.add(extractButton);
        toolbar.add(aiButton);
        toolbar.add(writeButton);
        toolbar.add(openButton);
        add(toolbar, BorderLayout.BEFORE_FIRST_LINE);

        // 两个编辑区
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.ui(Font.PLAIN, 12));
        tabs.addTab("重点难点及解决方案", wrapArea(difficultyArea, ReportSection.DIFFICULTY));
        tabs.addTab("实验心得及总结", wrapArea(summaryArea, ReportSection.SUMMARY));

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(Theme.PANEL_BG);
        center.add(tabs, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        // 底部状态
        JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBackground(Theme.PANEL_BG);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        statusLabel.setFont(Theme.ui(Font.PLAIN, 12));
        statusLabel.setForeground(Theme.TEXT_MUTED);
        sourceLabel.setFont(Theme.ui(Font.PLAIN, 11));
        sourceLabel.setForeground(Theme.TEXT_MUTED);
        footer.add(statusLabel);
        footer.add(Box.createVerticalStrut(2));
        footer.add(sourceLabel);
        add(footer, BorderLayout.SOUTH);

        extractButton.addActionListener(e -> extract());
        aiButton.addActionListener(e -> runAi());
        writeButton.addActionListener(e -> writeWord());
        openButton.addActionListener(e -> openReport());

        setPreferredSize(new Dimension(440, 420));
    }

    private void styleButton(JButton button) {
        button.setFont(Theme.ui(Font.PLAIN, 12));
        button.setFocusable(false);
    }

    private JPanel wrapArea(JTextArea area, ReportSection section) {
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.ui(Font.PLAIN, 13));
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        area.setBackground(Color.WHITE);
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.PANEL_BG);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(null);
        panel.add(scroll, BorderLayout.CENTER);
        JLabel hint = new JLabel("  " + section.label + "：可直接修改，再点“写入 Word 报告”");
        hint.setFont(Theme.ui(Font.PLAIN, 11));
        hint.setForeground(Theme.TEXT_MUTED);
        hint.setBorder(BorderFactory.createEmptyBorder(2, 4, 4, 4));
        panel.add(hint, BorderLayout.SOUTH);
        return panel;
    }

    /** 设置项目（切换项目时重置面板）。 */
    public void setProject(ProjectConfig config) {
        // service 由外部注入，这里只刷新显示
        difficultyArea.setText("");
        summaryArea.setText("");
        content = new ReportContent();
        statusLabel.setText(" ");
        sourceLabel.setText("项目：" + (config == null ? "-" : config.getProjectRoot()));
    }

    // ------------------------------------------------------------------ 动作

    /** 提取 SSS / TTT 要点。 */
    public void extract() {
        content = service.collect();
        int difficulties = content.notesFor(ReportSection.DIFFICULTY).size();
        int summaries = content.notesFor(ReportSection.SUMMARY).size();
        statusLabel.setText("已提取：重点难点 " + difficulties + " 条，心得 " + summaries + " 条");
        statusLabel.setForeground(Theme.TEXT);
        sourceLabel.setText(describeSources());
        if (difficulties == 0 && summaries == 0) {
            EventBus.get().publish(new Events.StatusMessageEvent(
                    "没有找到 SSS / TTT 注释：先在代码里敲 SSS 或 TTT 记录要点", true));
        }
        updateButtons();
    }

    private String describeSources() {
        StringBuilder sb = new StringBuilder("来源：");
        List<ReportContent.Note> difficulty = content.notesFor(ReportSection.DIFFICULTY);
        List<ReportContent.Note> summary = content.notesFor(ReportSection.SUMMARY);
        if (difficulty.isEmpty() && summary.isEmpty()) {
            return "来源：无";
        }
        java.util.LinkedHashSet<String> files = new java.util.LinkedHashSet<String>();
        for (ReportContent.Note note : difficulty) {
            files.add(note.source.split(":")[0]);
        }
        for (ReportContent.Note note : summary) {
            files.add(note.source.split(":")[0]);
        }
        sb.append(String.join("、", files));
        return sb.toString();
    }

    /** 调 AI 生成（后台线程，避免卡界面）。 */
    public void runAi() {
        if (content.isEmpty()) {
            extract();
        }
        if (content.isEmpty()) {
            return;
        }
        setBusy(true, "AI 正在生成，请稍候…");
        final ReportContent snapshot = content;
        new SwingWorker<ReportService.Result, Void>() {
            @Override
            protected ReportService.Result doInBackground() {
                return service.generateAll(snapshot);
            }

            @Override
            protected void done() {
                try {
                    ReportService.Result result = get();
                    if (!result.difficulty.isEmpty()) {
                        difficultyArea.setText(result.difficulty);
                    }
                    if (!result.summary.isEmpty()) {
                        summaryArea.setText(result.summary);
                    }
                    String aiName = service.resolveAi().name();
                    if (result.hasText()) {
                        setBusy(false, "已生成（" + aiName + "），可修改后写入报告");
                    } else {
                        setBusy(false, result.errors.isEmpty() ? "没有可生成的内容" : result.errors.get(0));
                    }
                    if (!result.errors.isEmpty() && result.hasText()) {
                        sourceLabel.setText(result.errors.get(0));
                    }
                    EventBus.get().publish(new Events.StatusMessageEvent(
                            result.hasText() ? "AI 总结完成" : "AI 总结未生成内容", !result.hasText()));
                } catch (Exception e) {
                    Log.error("AI 生成失败", e);
                    setBusy(false, "生成失败：" + e.getMessage());
                }
                updateButtons();
            }
        }.execute();
    }

    /** 写入 Word。 */
    public void writeWord() {
        String difficulty = difficultyArea.getText().trim();
        String summary = summaryArea.getText().trim();
        if (difficulty.isEmpty() && summary.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "两个栏目都还是空的。\n请先点“AI 总结”，或手工填写后再写入。",
                    "写入报告", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            WordReportWriter.Result result = service.writeToWordPreferView(difficulty, summary);
            StringBuilder message = new StringBuilder("已生成：" + result.output.getFileName());
            if (!result.warnings.isEmpty()) {
                message.append("\n\n注意：\n");
                for (String warning : result.warnings) {
                    message.append("· ").append(warning).append('\n');
                }
            }
            statusLabel.setText("已写入 " + result.output.getFileName());
            statusLabel.setForeground(Theme.SUCCESS);
            // 只有"退回直接改 docx"时才需要让 Word 编辑器重新读盘；
            // 走 Word 编辑器通道时文档还在内存里，重新 setDocument 会冲掉未保存编辑。
            if (!result.viaView) {
                IdeServices.find(WordViewService.class).ifPresent(service -> {
                    service.setDocument(result.output);
                    service.reload();
                    service.revealSection(ReportSection.DIFFICULTY.label);
                });
            }
            EventBus.get().publish(new Events.StatusMessageEvent(
                    "实验报告已生成：" + result.output.getFileName().toString()));
            JOptionPane.showMessageDialog(this, message.toString(), "写入完成",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            Log.error("写入 Word 失败", e);
            statusLabel.setText("写入失败");
            statusLabel.setForeground(Theme.WARNING);
            JOptionPane.showMessageDialog(this, "写入失败：\n" + e.getMessage(),
                    "写入报告", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** 打开生成的报告。 */
    public void openReport() {
        Path output = service.getOutputPath();
        if (!Files.isRegularFile(output)) {
            JOptionPane.showMessageDialog(this, "报告还没有生成：" + output, "打开报告",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            Desktop.getDesktop().open(output.toFile());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "无法打开文件：\n" + e.getMessage(), "打开报告",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    /** 外部（菜单/快捷键）触发。 */
    public void focusPanel() {
        requestFocusInWindow();
    }

    private void setBusy(boolean busy, String message) {
        extractButton.setEnabled(!busy);
        aiButton.setEnabled(!busy);
        writeButton.setEnabled(!busy);
        statusLabel.setText(message);
        statusLabel.setForeground(busy ? Theme.ACCENT : Theme.TEXT_MUTED);
    }

    private void updateButtons() {
        aiButton.setEnabled(!content.isEmpty());
        writeButton.setEnabled(!content.isEmpty()
                || !difficultyArea.getText().trim().isEmpty()
                || !summaryArea.getText().trim().isEmpty());
    }

    public ReportContent getContent() {
        return content;
    }

    /** 供主窗口在保存后自动刷新。 */
    public void refreshSources() {
        if (isShowing()) {
            extract();
        }
    }

    @Override
    public void applyTheme(boolean dark) {
        setBackground(Theme.panelBg());
        java.awt.Color fieldBg = dark ? new java.awt.Color(0x2B, 0x2B, 0x2B) : java.awt.Color.WHITE;
        for (JTextArea area : new JTextArea[]{difficultyArea, summaryArea}) {
            area.setBackground(fieldBg);
            area.setForeground(Theme.text());
            area.setCaretColor(Theme.text());
            area.setSelectionColor(Theme.accentLight());
        }
        for (JLabel label : new JLabel[]{statusLabel, sourceLabel}) {
            label.setForeground(Theme.textMuted());
        }
        for (JButton button : new JButton[]{extractButton, aiButton, writeButton, openButton}) {
            Theme.styleButton(button);
        }
        for (java.awt.Component child : getComponents()) {
            if (child instanceof JPanel) {
                child.setBackground(Theme.panelHeader());
                for (java.awt.Component grand : ((JPanel) child).getComponents()) {
                    if (grand instanceof JPanel) {
                        grand.setBackground(Theme.panelBg());
                    }
                }
            }
        }
        repaint();
    }
}