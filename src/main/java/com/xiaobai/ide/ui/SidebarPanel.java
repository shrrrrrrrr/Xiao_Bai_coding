package com.xiaobai.ide.ui;

import com.xiaobai.ide.api.IdeServices;
import com.xiaobai.ide.api.MarkdownViewService;
import com.xiaobai.ide.core.ProjectConfig;
import com.xiaobai.ide.core.ServiceRegistry;
import com.xiaobai.ide.magic.LabDocument;
import com.xiaobai.ide.magic.MarkdownSyncService;
import com.xiaobai.ide.report.ReportService;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.util.function.Consumer;

/**
 * 右侧边栏：实验文档（Markdown）+ 实验报告（Word）。
 *
 * <p>两个页签都优先使用其它模块注册的实现（{@code MarkdownViewService} /
 * {@code WordViewService}）；没有注册时使用本项目自带的预览与 AI 面板，
 * 保证功能完整可演示。</p>
 */
public final class SidebarPanel extends JPanel implements Themed {

    private static final long serialVersionUID = 1L;

    private final JTabbedPane tabs = new JTabbedPane();
    private final MarkdownPreview preview = new MarkdownPreview();
    private final ReportPanel reportPanel;
    private final MarkdownSyncService syncService;
    private JComponent markdownSlot;

    public SidebarPanel(MarkdownSyncService syncService, ReportService reportService) {
        this.syncService = syncService;
        this.reportPanel = new ReportPanel(reportService);
        setLayout(new BorderLayout());
        setBackground(Theme.PANEL_BG);
        tabs.setFont(Theme.ui(Font.PLAIN, 12));
        tabs.setBorder(javax.swing.BorderFactory.createEmptyBorder());

        markdownSlot = new JPanel(new BorderLayout());
        ((JPanel) markdownSlot).add(preview, BorderLayout.CENTER);
        tabs.addTab("实验文档", markdownSlot);
        tabs.addTab("实验报告", reportPanel);
        add(tabs, BorderLayout.CENTER);
        setPreferredSize(new Dimension(460, 500));

        syncService.addListener(new Consumer<LabDocument>() {
            @Override
            public void accept(LabDocument document) {
                preview.render(document);
                markdownSlot.repaint();
            }
        });
    }

    /** 项目切换时刷新。 */
    public void setProject(ProjectConfig config) {
        preview.setConfig(config);
        reportPanel.setProject(config);
        if (config != null) {
            preview.render(syncService.getLastDocument());
        }
        // 显式补一次主题：侧栏可能在主题初始化之后才创建
        preview.applyTheme(Theme.isDark());
        reportPanel.applyTheme(Theme.isDark());
        applyTheme(Theme.isDark());
    }

    /** 若 Markdown 模块接入，替换占位页签内容。 */
    public void refreshServiceSlots() {
        MarkdownViewService service = IdeServices.orNull(MarkdownViewService.class);
        if (service != null) {
            JComponent component = service.getComponent();
            if (component != null && component.getParent() != markdownSlot) {
                markdownSlot.removeAll();
                markdownSlot.add(component, BorderLayout.CENTER);
                markdownSlot.revalidate();
                markdownSlot.repaint();
            }
        }
    }

    public ReportPanel getReportPanel() {
        return reportPanel;
    }

    public MarkdownPreview getPreview() {
        return preview;
    }

    public void selectReportTab() {
        tabs.setSelectedComponent(reportPanel);
    }

    public void selectMarkdownTab() {
        tabs.setSelectedIndex(0);
    }

    /** 监听其它模块注册 Markdown 编辑器的时间点。 */
    public void installServiceWatcher() {
        ServiceRegistry.get().addRegistrationListener(new Consumer<Class<?>>() {
            @Override
            public void accept(Class<?> type) {
                if (type == MarkdownViewService.class) {
                    javax.swing.SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            refreshServiceSlots();
                        }
                    });
                }
            }
        });
    }

    @Override
    public void applyTheme(boolean dark) {
        setBackground(Theme.panelBg());
        tabs.setBackground(Theme.panelBg());
        tabs.setForeground(Theme.text());
        if (markdownSlot instanceof javax.swing.JComponent) {
            markdownSlot.setBackground(Theme.panelBg());
        }
        preview.applyTheme(dark);
        reportPanel.applyTheme(dark);
        repaint();
    }
}