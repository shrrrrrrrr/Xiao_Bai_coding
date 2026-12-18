package com.xiaobai.ide.ui;

import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.ProjectConfig;
import com.xiaobai.ide.magic.LabDocument;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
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
 * 实验文档（Markdown）面板的内置实现。
 *
 * <p>负责两件事：</p>
 * <ol>
 *   <li>把 QQQ 投影出来的 Markdown <b>渲染</b>成可读的文档（图片直接显示）；</li>
 *   <li>提供"查看源码"页签，方便确认生成结果与原文件一致。</li>
 * </ol>
 *
 * <p>当负责 Markdown 编辑器的同学接入 {@code MarkdownViewService} 后，
 * 主窗口会换成对方的组件，这里作为对照/兜底保留。</p>
 */
public final class MarkdownPreview extends JPanel implements Themed {

    private static final long serialVersionUID = 1L;

    private final JEditorPane viewer = new JEditorPane();
    private final JTextArea source = new JTextArea();
    private final JTabbedPane inner = new JTabbedPane();
    private final JLabel info = new JLabel("尚未同步");
    private JPanel headerPanel;
    private JPanel footerPanel;
    private ProjectConfig config;
    private String lastMarkdown = "";

    public MarkdownPreview() {
        setLayout(new BorderLayout());
        setBackground(Theme.PANEL_BG);

        JPanel header = new JPanel(new BorderLayout());
        headerPanel = header;
        header.setBackground(Theme.panelHeader());
        header.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 6));
        JLabel title = new JLabel("实验文档（Markdown）");
        title.setFont(Theme.ui(Font.BOLD, 12));
        header.add(title, BorderLayout.WEST);
        info.setFont(Theme.ui(Font.PLAIN, 11));
        info.setForeground(Theme.TEXT_MUTED);
        header.add(info, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        viewer.setEditable(false);
        viewer.setContentType("text/html");
        viewer.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        viewer.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        source.setEditable(false);
        source.setFont(Theme.mono(12));
        source.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        inner.setFont(Theme.ui(Font.PLAIN, 12));
        inner.addTab("预览", new JScrollPane(viewer));
        inner.addTab("源码", new JScrollPane(source));
        add(inner, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        footerPanel = footer;
        footer.setBackground(Theme.PANEL_BG);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));
        JButton open = new JButton("用外部编辑器打开");
        open.setFont(Theme.ui(Font.PLAIN, 12));
        open.setFocusable(false);
        open.addActionListener(e -> openExternal());
        footer.add(open);
        JButton refresh = new JButton("重新同步");
        refresh.setFont(Theme.ui(Font.PLAIN, 12));
        refresh.setFocusable(false);
        refresh.addActionListener(e -> {
            if (config != null) {
                com.xiaobai.ide.magic.MarkdownSyncService sync = new com.xiaobai.ide.magic.MarkdownSyncService(config);
                sync.initialize();
                render(config.getDocPath());
            }
        });
        footer.add(refresh);
        add(footer, BorderLayout.SOUTH);
        setPreferredSize(new Dimension(420, 400));
    }

    public void setConfig(ProjectConfig config) {
        this.config = config;
    }

    /** 用结构化文档刷新预览。 */
    public void render(LabDocument document) {
        if (document == null) {
            return;
        }
        lastMarkdown = document.render();
        source.setText(lastMarkdown);
        source.setCaretPosition(0);
        String html = toHtml(lastMarkdown);
        viewer.setText(html);
        viewer.setCaretPosition(0);
        info.setText(document.questionCount() + " 个 Question · " + document.imageCount() + " 张图片");
    }

    /** 直接渲染一份 Markdown 文本。 */
    public void render(String markdown) {
        lastMarkdown = markdown == null ? "" : markdown;
        source.setText(lastMarkdown);
        source.setCaretPosition(0);
        viewer.setText(toHtml(lastMarkdown));
        viewer.setCaretPosition(0);
    }

    /** 读取磁盘上的文档并渲染。 */
    public void render(Path markdownFile) {
        try {
            render(com.xiaobai.ide.core.IoUtils.readUtf8(markdownFile));
            info.setText("已同步 " + markdownFile.getFileName());
        } catch (Exception e) {
            Log.warn("读取 Markdown 失败: " + e.getMessage());
            info.setText("读取失败");
        }
    }

    public String getMarkdown() {
        return lastMarkdown;
    }

    private void openExternal() {
        if (config == null) {
            return;
        }
        Path doc = config.getDocPath();
        try {
            if (!Files.isRegularFile(doc)) {
                com.xiaobai.ide.core.IoUtils.writeUtf8(doc,
                        com.xiaobai.ide.magic.MarkdownTemplate.defaultContent(config));
            }
            Desktop.getDesktop().open(doc.toFile());
        } catch (Exception e) {
            Log.warn("无法打开文档: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ Markdown → HTML

    /** 极简 Markdown 渲染（标题、引用、图片、段落、粗体）。 */
    private String toHtml(String markdown) {
        boolean dark = com.xiaobai.ide.editor.theme.EditorTheme.current().dark;
        String bodyBg = dark ? "#2B2B2B" : "#FBFBFB";
        String fg = dark ? "#C9D1D9" : "#1F2328";
        String h1 = dark ? "#8FB8E8" : "#1B3A66";
        String h2 = dark ? "#7EA6D9" : "#2C5D9E";
        String lineColor = dark ? "#3E4245" : "#DDE3EA";
        String quoteBg = dark ? "#323639" : "#F1F5FA";
        String quoteFg = dark ? "#B8C2CC" : "#33475B";
        String codeBg = dark ? "#3A3D40" : "#F2F3F5";

        StringBuilder sb = new StringBuilder();
        sb.append("<html><head><style>");
        sb.append("body{font-family:'Microsoft YaHei UI',sans-serif;font-size:13px;color:").append(fg).append(';');
        sb.append("background:").append(bodyBg).append(";margin:10px 14px;}");
        sb.append("h1{font-size:19px;margin:4px 0 12px 0;color:").append(h1).append(";}");
        sb.append("h2{font-size:15px;margin:18px 0 8px 0;color:").append(h2)
                .append(";border-bottom:1px solid ").append(lineColor).append(";padding-bottom:3px;}");
        sb.append("blockquote{margin:6px 0;padding:8px 12px;background:").append(quoteBg)
                .append(";border-left:3px solid ").append(h2).append(";color:").append(quoteFg).append(";}");
        sb.append("blockquote p{margin:2px 0;}");
        sb.append("p{margin:6px 0;line-height:1.7;}");
        sb.append("img{max-width:100%;border:1px solid ").append(lineColor).append(";margin:6px 0;}");
        sb.append("code{background:").append(codeBg).append(";padding:1px 4px;border-radius:3px;");
        sb.append("font-family:Consolas,monospace;}");
        sb.append("</style></head><body>");

        List<String> lines = com.xiaobai.ide.core.Texts.splitLines(markdown);
        boolean inQuote = false;
        boolean inList = false;
        for (String raw : lines) {
            String line = raw;
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                if (inQuote) {
                    sb.append("</blockquote>");
                    inQuote = false;
                }
                if (inList) {
                    sb.append("</ul>");
                    inList = false;
                }
                continue;
            }
            if (trimmed.startsWith(">")) {
                if (!inQuote) {
                    sb.append("<blockquote>");
                    inQuote = true;
                }
                String content = trimmed.substring(1).trim();
                sb.append("<p>").append(content.isEmpty() ? "&nbsp;" : inline(content)).append("</p>");
                continue;
            }
            if (inQuote) {
                sb.append("</blockquote>");
                inQuote = false;
            }
            if (trimmed.startsWith("## ")) {
                sb.append("<h2>").append(inline(trimmed.substring(3))).append("</h2>");
                continue;
            }
            if (trimmed.startsWith("# ")) {
                sb.append("<h1>").append(inline(trimmed.substring(2))).append("</h1>");
                continue;
            }
            if (trimmed.startsWith("![")) {
                sb.append(imageTag(trimmed));
                continue;
            }
            if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                if (!inList) {
                    sb.append("<ul>");
                    inList = true;
                }
                sb.append("<li>").append(inline(trimmed.substring(2))).append("</li>");
                continue;
            }
            if (inList) {
                sb.append("</ul>");
                inList = false;
            }
            sb.append("<p>").append(inline(trimmed)).append("</p>");
        }
        if (inQuote) {
            sb.append("</blockquote>");
        }
        if (inList) {
            sb.append("</ul>");
        }
        sb.append("</body></html>");
        return sb.toString();
    }

    private String imageTag(String line) {
        String path = com.xiaobai.ide.magic.MarkdownImages.extractPath(line);
        if (path == null) {
            return "<p>" + inline(line) + "</p>";
        }
        String url = path;
        if (config != null && !java.nio.file.Paths.get(path).isAbsolute()) {
            Path file = config.getProjectRoot().resolve(path);
            if (Files.isRegularFile(file)) {
                try {
                    url = file.toUri().toURL().toString();
                } catch (Exception e) {
                    url = path;
                }
            }
        }
        String alt = com.xiaobai.ide.magic.MarkdownImages.altFromPath(path);
        return "<p><img src='" + url + "' alt='" + escape(alt) + "'></p>";
    }

    private static String inline(String text) {
        String s = escape(text);
        // **粗体**
        s = s.replaceAll("\\*\\*([^*]+)\\*\\*", "<b>$1</b>");
        // `code`
        s = s.replaceAll("`([^`]+)`", "<code>$1</code>");
        return s;
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** 让面板占满可用高度。 */
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(420, 420);
    }

    /** 用 BoxLayout 时的对齐。 */
    public void setVertical() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
    }

    @Override
    public void applyTheme(boolean dark) {
        setBackground(Theme.panelBg());
        viewer.setBackground(dark ? Theme.DARK_EDITOR_BG : Theme.EDITOR_BG);
        source.setBackground(dark ? Theme.DARK_EDITOR_BG : Color.WHITE);
        source.setForeground(Theme.text());
        source.setCaretColor(Theme.text());
        info.setForeground(Theme.textMuted());
        inner.setBackground(Theme.panelBg());
        inner.setForeground(Theme.text());
        if (headerPanel != null) {
            headerPanel.setOpaque(true);
            headerPanel.setBackground(Theme.panelHeader());
        }
        if (footerPanel != null) {
            footerPanel.setOpaque(true);
            footerPanel.setBackground(Theme.panelBg());
        }
        for (java.awt.Component child : getComponents()) {
            // 头部与底部是普通 JPanel，必须显式设色并保持不透明，
            // 否则在深色下会残留构造时的浅色。
            if (child instanceof javax.swing.JComponent) {
                javax.swing.JComponent jc = (javax.swing.JComponent) child;
                jc.setOpaque(true);
                jc.setBackground(Theme.panelHeader());
            }
            if (child instanceof java.awt.Container) {
                for (java.awt.Component grand : ((java.awt.Container) child).getComponents()) {
                    if (grand instanceof javax.swing.JButton) {
                        Theme.styleButton((javax.swing.JButton) grand);
                    } else if (grand instanceof javax.swing.JLabel) {
                        grand.setForeground(Theme.text());
                    }
                }
            }
        }
        // 重新渲染，让内嵌 HTML 的配色跟随主题
        if (!lastMarkdown.isEmpty()) {
            render(lastMarkdown);
        }
        repaint();
    }
}
