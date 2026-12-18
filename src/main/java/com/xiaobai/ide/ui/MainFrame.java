package com.xiaobai.ide.ui;

import com.xiaobai.ide.api.IdeServices;
import com.xiaobai.ide.api.RunDebugService;
import com.xiaobai.ide.api.TerminalService;
import com.xiaobai.ide.core.ActionRegistry;
import com.xiaobai.ide.core.Debouncer;
import com.xiaobai.ide.core.EventBus;
import com.xiaobai.ide.core.IdeAction;
import com.xiaobai.ide.core.IoUtils;
import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.ProjectConfig;
import com.xiaobai.ide.core.Settings;
import com.xiaobai.ide.core.Texts;
import com.xiaobai.ide.core.events.Events;
import com.xiaobai.ide.editor.JavaEditor;
import com.xiaobai.ide.editor.completion.CompletionEngine;
import com.xiaobai.ide.editor.theme.EditorTheme;
import com.xiaobai.ide.magic.LabDocument;
import com.xiaobai.ide.magic.MagicImageService;
import com.xiaobai.ide.magic.MagicTrigger;
import com.xiaobai.ide.magic.MarkdownSyncService;
import com.xiaobai.ide.magic.SourceProvider;
import com.xiaobai.ide.report.ReportService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * 主窗口：把编辑器、项目视图、实验文档侧边栏、底部工具窗口与状态栏组装起来。
 *
 * <p>布局沿用 IDEA 的习惯：</p>
 * <pre>
 * ┌──────────────────────────────────────────────────────┐
 * │ 菜单栏                                                │
 * │ 工具栏                                                │
 * ├──────────┬────────────────────────────┬──────────────┤
 * │ 项目视图  │ 编辑器标签页（含查找栏）      │ 实验文档/报告  │
 * │          │                            │              │
 * ├──────────┴────────────────────────────┴──────────────┤
 * │ 终端 / 调试控制台 / 事件日志                            │
 * ├──────────────────────────────────────────────────────┤
 * │ 状态栏                                                │
 * └──────────────────────────────────────────────────────┘
 * </pre>
 */
public final class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    /** 需要全局加速键的动作（其余动作只在编辑器获得焦点时生效）。 */
    private static final Set<String> GLOBAL_ACCELERATORS = new HashSet<String>(Arrays.asList(
            "file.new", "file.open", "file.openProject", "file.save", "file.saveAll", "file.close",
            "file.exit", "goto.line", "goto.file", "goto.action", "edit.find", "edit.replace",
            "edit.findNext", "edit.findPrev", "run.run", "run.debug", "run.stop", "run.terminal",
            "run.console", "view.theme", "view.zoomIn", "view.zoomOut", "view.project",
            "view.toolWindow", "view.sidebar", "help.shortcuts", "report.summarize", "magic.sync"));

    private final EditorTabs editorTabs = new EditorTabs();
    private final ProjectView projectView = new ProjectView();
    private final ToolWindowPanel toolWindow = new ToolWindowPanel();
    private final StatusBar statusBar = new StatusBar();

    private JSplitPane workSplit;
    private JSplitPane outerSplit;
    private JSplitPane mainSplit;

    private ProjectConfig config;
    private MarkdownSyncService syncService;
    private ReportService reportService;
    private SidebarPanel sidebar;
    private JLabel sidebarHost;

    private final Map<Path, CachedFile> fileCache = new HashMap<Path, CachedFile>();
    private final Debouncer caretDebouncer;

    /** 磁盘文件缓存，避免每次同步都重读全部源码。 */
    private static final class CachedFile {
        final long modified;
        final long size;
        final String text;

        CachedFile(long modified, long size, String text) {
            this.modified = modified;
            this.size = size;
            this.text = text;
        }
    }

    public MainFrame() {
        super("Xiao_Bai_coding — 面向对象程序设计（Java）");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1360, 860);
        setMinimumSize(new Dimension(980, 620));
        setLocationRelativeTo(null);
        setIconImage(null);
        caretDebouncer = new Debouncer(120, new Runnable() {
            @Override
            public void run() {
                statusBar.updateForEditor(currentEditor());
            }
        });

        Theme.installLookAndFeel();
        IdeActions.register(this);
        buildUi();
        installEvents();
        installExplorerService();
        com.xiaobai.ide.core.ServiceRegistry.get().addRegistrationListener(new Consumer<Class<?>>() {
            @Override
            public void accept(Class<?> type) {
                if (type == com.xiaobai.ide.api.ProjectExplorerService.class) {
                    javax.swing.SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            installExplorerService();
                        }
                    });
                }
            }
        });
        installHooks();
        // 启动时按用户上次选择初始化主题（默认浅色），保证首屏就是正确配色
        boolean startDark = EditorTheme.current().dark;
        Theme.apply(startDark);
        Theme.refreshTree(this, startDark);
        applyChromeTheme(startDark);
        statusBar.setDark(startDark);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });
        Log.info("Xiao_Bai_coding 启动完成");
    }

    // ================================================================== 界面搭建

    private void buildUi() {
        setJMenuBar(buildMenuBar());
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.PANEL_BG);
        root.add(buildToolBar(), BorderLayout.NORTH);

        sidebarHost = new JLabel("尚未打开项目", JLabel.CENTER);
        sidebarHost.setFont(Theme.ui(Font.PLAIN, 13));
        sidebarHost.setForeground(Theme.TEXT_MUTED);
        sidebarHost.setBackground(Theme.PANEL_BG);
        sidebarHost.setOpaque(true);

        workSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, editorTabs, sidebarHost);
        workSplit.setResizeWeight(1.0);
        workSplit.setDividerLocation(880);
        workSplit.setBorder(null);
        workSplit.setOneTouchExpandable(false);

        outerSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, projectView, workSplit);
        outerSplit.setResizeWeight(0.0);
        outerSplit.setDividerLocation(250);
        outerSplit.setBorder(null);

        mainSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, outerSplit, toolWindow);
        mainSplit.setResizeWeight(1.0);
        mainSplit.setDividerLocation(620);
        mainSplit.setBorder(null);

        // 三个分隔条统一：连续重绘（拖动时实时跟手）、加宽热区、不要一键折叠箭头
        for (JSplitPane split : new JSplitPane[]{workSplit, outerSplit, mainSplit}) {
            split.setContinuousLayout(true);
            split.setDividerSize(9);
            split.setOneTouchExpandable(false);
            split.setBorder(BorderFactory.createEmptyBorder());
        }

        root.add(mainSplit, BorderLayout.CENTER);
        root.add(statusBar, BorderLayout.SOUTH);
        setContentPane(root);

        projectView.setOpenHandler(new Consumer<Path>() {
            @Override
            public void accept(Path path) {
                openFile(path);
            }
        });
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        bar.setBackground(Theme.PANEL_HEADER);

        bar.add(menu("文件", "file.new", "file.open", "file.openProject", "-",
                "file.save", "file.saveAll", "-", "file.close", "-", "file.exit"));
        bar.add(menu("编辑", "edit.undo", "edit.redo", "-", "edit.cut", "edit.copy", "edit.paste",
                "edit.selectAll", "-", "edit.find", "edit.replace", "edit.findNext", "edit.findPrev"));
        bar.add(menu("导航", "goto.file", "goto.line", "goto.declaration", "-", "goto.action"));
        bar.add(menu("代码", "code.complete", "code.completeStatement", "-",
                "code.comment.line", "code.comment.block", "-",
                "code.duplicate", "code.delete.line", "code.move.up", "code.move.down", "-",
                "code.join", "code.toggleCase", "code.trim", "-", "code.reformat",
                "code.selectLine", "code.extendSelection"));
        bar.add(menu("实验文档", "magic.qqq", "magic.sss", "magic.ttt", "-",
                "magic.image", "magic.sync", "-", "report.summarize"));
        bar.add(menu("运行", "run.run", "run.debug", "run.stop", "-",
                "run.toggleBreakpoint", "-", "run.terminal", "run.console"));
        bar.add(menu("视图", "view.project", "view.toolWindow", "view.sidebar", "-",
                "view.theme", "-", "view.zoomIn", "view.zoomOut", "view.zoomReset"));
        bar.add(menu("帮助", "help.shortcuts", "help.about"));
        return bar;
    }

    private JMenu menu(String title, String... ids) {
        JMenu menu = new JMenu(title);
        menu.setFont(Theme.ui(Font.PLAIN, 13));
        for (String id : ids) {
            if ("-".equals(id)) {
                menu.addSeparator();
                continue;
            }
            IdeAction action = ActionRegistry.get().find(id);
            if (action == null) {
                continue;
            }
            String label = action.title + (action.keyText == null ? "" : "    " + action.keyText);
            JMenuItem item = new JMenuItem(label);
            item.setFont(Theme.ui(Font.PLAIN, 13));
            item.addActionListener(e -> action.run());
            if (GLOBAL_ACCELERATORS.contains(id) && action.keyStroke != null) {
                item.setAccelerator(action.keyStroke);
            }
            menu.add(item);
        }
        return menu;
    }

    private JToolBar buildToolBar() {
        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        bar.setBackground(Theme.PANEL_BG);
        add(bar, "file.new", Icons.Glyph.NEW_FILE, "新建 (Ctrl+N)");
        add(bar, "file.open", Icons.Glyph.OPEN, "打开 (Ctrl+O)");
        add(bar, "file.save", Icons.Glyph.SAVE, "保存 (Ctrl+S)");
        bar.addSeparator(new Dimension(10, 1));
        add(bar, "code.comment.line", Icons.Glyph.COMMENT, "切换注释 (Ctrl+/)");
        add(bar, "code.reformat", Icons.Glyph.FORMAT, "格式化 (Ctrl+Alt+L)");
        bar.addSeparator(new Dimension(10, 1));
        add(bar, "run.run", Icons.Glyph.RUN, "运行 (Shift+F10)");
        add(bar, "run.debug", Icons.Glyph.DEBUG, "调试 (Shift+F9)");
        add(bar, "run.stop", Icons.Glyph.STOP, "停止 (Ctrl+F2)");
        bar.addSeparator(new Dimension(10, 1));
        add(bar, "run.terminal", Icons.Glyph.TERMINAL, "终端 (Alt+F12)");
        add(bar, "help.shortcuts", Icons.Glyph.HELP, "快捷键 (F1)");
        bar.add(Box.createHorizontalGlue());
        JLabel brand = new JLabel("Xiao_Bai_coding");
        brand.setFont(Theme.ui(Font.BOLD, 13));
        brand.setForeground(Theme.ACCENT);
        bar.add(brand);
        return bar;
    }

    private void add(JToolBar bar, String actionId, Icons.Glyph glyph, String tooltip) {
        final IdeAction action = ActionRegistry.get().find(actionId);
        if (action == null) {
            return;
        }
        Icon icon = Icons.of(glyph, 18);
        JButton button = new JButton(icon);
        button.setToolTipText(tooltip);
        button.setFocusable(false);
        button.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.addActionListener(e -> action.run());
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setContentAreaFilled(true);
                button.setBackground(Theme.ACCENT_LIGHT);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setContentAreaFilled(false);
            }
        });
        bar.add(button);
    }

    // ================================================================== 事件

    private void installEvents() {
        EventBus.get().subscribe(Events.DocumentChangedEvent.class,
                new Consumer<Events.DocumentChangedEvent>() {
                    @Override
                    public void accept(Events.DocumentChangedEvent event) {
                        if (syncService != null && Settings.get().getBoolean("magic.markdown.sync", true)) {
                            syncService.requestSync();
                        }
                        caretDebouncer.trigger();
                    }
                });
        EventBus.get().subscribe(Events.FileSavedEvent.class, new Consumer<Events.FileSavedEvent>() {
            @Override
            public void accept(Events.FileSavedEvent event) {
                fileCache.remove(event.file);
                if (syncService != null) {
                    syncService.requestSync();
                }
            }
        });
        EventBus.get().subscribe(Events.FileOpenedEvent.class, new Consumer<Events.FileOpenedEvent>() {
            @Override
            public void accept(Events.FileOpenedEvent event) {
                projectView.reveal(event.file);
                com.xiaobai.ide.api.ProjectExplorerService explorer =
                        IdeServices.orNull(com.xiaobai.ide.api.ProjectExplorerService.class);
                if (explorer != null && event.file != null) {
                    explorer.revealFile(event.file);
                }
                statusBar.updateForEditor(currentEditor());
            }
        });
    }

    /**
     * 装配魔法注释钩子（QQQ 展开、粘贴图片）。
     *
     * <p>打字钩子用 {@link java.util.function.Supplier} 延迟取同步器：
     * 即使还没打开项目，QQQ 也能展开成注释（只是暂时没有文档可写），
     * 打开项目后自动用新的同步器，<b>不需要重新安装钩子</b>。</p>
     */
    private void installHooks() {
        JavaEditor.setTypingHook(new MagicTrigger(new java.util.function.Supplier<MarkdownSyncService>() {
            @Override
            public MarkdownSyncService get() {
                return syncService;
            }
        }));
        JavaEditor.setImagePasteHook(new com.xiaobai.ide.editor.JavaEditor.ImagePasteHook() {
            @Override
            public boolean onImagePasted(JavaEditor editor, java.awt.Image image) {
                if (syncService == null) {
                    return false;
                }
                return new MagicImageService(syncService).onImagePasted(editor, image);
            }
        });
    }

    // ================================================================== 项目

    /** 打开项目。 */
    public void openProject(Path root) {
        if (root == null || !Files.isDirectory(root)) {
            JOptionPane.showMessageDialog(this, "目录不存在：" + root, "打开项目", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!editorTabs.closeAll()) {
            return;
        }
        fileCache.clear();
        config = ProjectConfig.load(root);
        syncService = new MarkdownSyncService(config);
        syncService.setSourceProvider(sourceProvider());
        reportService = new ReportService(config);
        reportService.setSourceProvider(sourceProvider());

        sidebar = new SidebarPanel(syncService, reportService);
        sidebar.installServiceWatcher();
        sidebar.setProject(config);
        sidebar.setMinimumSize(new Dimension(380, 200));
        sidebar.setPreferredSize(new Dimension(470, 600));
        workSplit.setRightComponent(sidebar);
        // 侧栏是在主题初始化之后才创建的，必须补一次主题应用，
        // 否则深色模式下它仍然是浅色。
        Theme.refreshTree(sidebar, Theme.isDark());
        // 注意：这里必须用 workSplit 自己的宽度算，不能用窗口宽度——
        // 左侧项目视图已经占掉 250px，用窗口宽度会把右侧栏压成一条缝。
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                int width = workSplit.getWidth();
                if (width > 0) {
                    workSplit.setDividerLocation(Math.max(520, width - 470));
                }
            }
        });

        projectView.setProjectRoot(root);
        installHooks();
        syncService.initialize();
        sidebar.setProject(config);
        notifyExplorerProjectOpened(root);

        syncService.addListener(new Consumer<LabDocument>() {
            @Override
            public void accept(LabDocument document) {
                statusBar.setMagicStats(document.questionCount(), document.imageCount());
            }
        });
        statusBar.setAiService(reportService.resolveAi().name());
        Settings.get().pushRecentProject(root.toString());
        updateTitle();

        LabDocument document = syncService.getLastDocument();
        statusBar.setMagicStats(document.questionCount(), document.imageCount());
        statusBar.showMessage("已打开项目：" + root.getFileName(), false);

        // 自动打开第一个 Java 文件，便于直接体验
        List<Path> javaFiles = IoUtils.listFiles(root, ".java");
        if (!javaFiles.isEmpty()) {
            javaFiles.sort((a, b) -> a.toString().compareToIgnoreCase(b.toString()));
            openFile(javaFiles.get(0));
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                mainSplit.setDividerLocation(getHeight() - 250);
            }
        });
    }

    /** 打开项目对话框。 */
    public void openProjectDialog() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择项目根目录");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            openProject(chooser.getSelectedFile().toPath());
        }
    }

    public Path getProjectRoot() {
        return config == null ? null : config.getProjectRoot();
    }

    public ProjectConfig getConfig() {
        return config;
    }

    private void updateTitle() {
        String project = config == null ? "" : " — " + config.getProjectRoot().getFileName();
        setTitle("Xiao_Bai_coding" + project + " — 面向对象程序设计（Java）");
    }

    // ================================================================== 源码快照

    /** 供 Markdown 同步与报告提取使用：已打开编辑器优先，其余读磁盘（带缓存）。 */
    private SourceProvider sourceProvider() {
        return new SourceProvider() {
            @Override
            public List<Snapshot> snapshots() {
                List<Snapshot> list = new ArrayList<Snapshot>();
                if (config == null) {
                    return list;
                }
                Set<Path> seen = new HashSet<Path>();
                for (JavaEditor editor : editorTabs.getEditors()) {
                    if (editor.getFile() != null) {
                        Path key = editor.getFile().toAbsolutePath().normalize();
                        seen.add(key);
                        list.add(new Snapshot(editor.getFile(), editor.getText(), editor.isDirty()));
                    } else {
                        // 新建后尚未保存的缓冲区也要参与同步：
                        // 否则用户刚打开 IDE 就敲 QQQ，右侧栏会一直空白。
                        String name = editor.getDisplayName();
                        list.add(new Snapshot(null, editor.getText(), true));
                        Log.info("同步未命名缓冲区: " + name);
                    }
                }
                for (Path file : config.listJavaFiles()) {
                    Path key = file.toAbsolutePath().normalize();
                    if (seen.contains(key)) {
                        continue;
                    }
                    String text = readCached(key);
                    if (text != null) {
                        list.add(new Snapshot(file, text, false));
                    }
                }
                return list;
            }
        };
    }

    private String readCached(Path file) {
        try {
            long modified = Files.getLastModifiedTime(file).toMillis();
            long size = Files.size(file);
            CachedFile cached = fileCache.get(file);
            if (cached != null && cached.modified == modified && cached.size == size) {
                return cached.text;
            }
            String text = IoUtils.readUtf8(file);
            fileCache.put(file, new CachedFile(modified, size, text));
            return text;
        } catch (Exception e) {
            Log.warn("读取源码失败: " + file + " -> " + e.getMessage());
            return null;
        }
    }

    // ================================================================== 文件操作

    public JavaEditor currentEditor() {
        return editorTabs.getCurrentEditor();
    }

    public void withEditor(Consumer<JavaEditor> consumer) {
        JavaEditor editor = currentEditor();
        if (editor == null) {
            statusBar.showMessage("请先打开一个 Java 文件", true);
            return;
        }
        consumer.accept(editor);
        statusBar.updateForEditor(editor);
    }

    public void newFile() {
        editorTabs.newFile(null);
        statusBar.showMessage("已新建文件", false);
    }

    public void openFileDialog() {
        JFileChooser chooser = new JFileChooser(config == null ? null : config.getProjectRoot().toFile());
        chooser.setDialogTitle("打开 Java 文件");
        chooser.setFileFilter(new FileNameExtensionFilter("Java 源文件 (*.java)", "java"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            openFile(chooser.getSelectedFile().toPath());
        }
    }

    public void openFile(Path file) {
        if (file == null) {
            return;
        }
        if (file.getFileName().toString().toLowerCase().endsWith(".docx")) {
            openWordView(file);
            return;
        }
        if (file.getFileName().toString().toLowerCase().endsWith(".md")) {
            openMarkdown(file);
            return;
        }
        editorTabs.openFile(file);
    }

    private void openWordView(Path file) {
        com.xiaobai.ide.api.WordViewService service = IdeServices.orNull(com.xiaobai.ide.api.WordViewService.class);
        if (service != null) {
            service.setDocument(file);
            service.reload();
            sidebar.selectReportTab();
            statusBar.showMessage("已用 Word 编辑器打开：" + file.getFileName(), false);
        } else {
            try {
                java.awt.Desktop.getDesktop().open(file.toFile());
            } catch (Exception e) {
                statusBar.showMessage("无法打开 docx：" + e.getMessage(), true);
            }
        }
    }

    private void openMarkdown(Path file) {
        com.xiaobai.ide.api.MarkdownViewService service =
                IdeServices.orNull(com.xiaobai.ide.api.MarkdownViewService.class);
        if (service != null) {
            service.setDocument(file);
            sidebar.selectMarkdownTab();
        } else if (sidebar != null) {
            sidebar.selectMarkdownTab();
            sidebar.getPreview().render(file);
        }
        statusBar.showMessage("已显示文档：" + file.getFileName(), false);
    }

    public void saveCurrent() {
        JavaEditor editor = currentEditor();
        if (editor != null && editorTabs.save(editor)) {
            statusBar.showMessage("已保存：" + editor.getDisplayName(), false);
        }
    }

    public void saveAll() {
        int count = editorTabs.saveAll();
        statusBar.showMessage("已保存 " + count + " 个文件", false);
    }

    public void closeCurrent() {
        editorTabs.closeCurrent();
    }

    public void exitApplication() {
        if (editorTabs.hasDirty()) {
            Object[] options = {"保存并退出", "直接退出", "取消"};
            int choice = JOptionPane.showOptionDialog(this,
                    "还有未保存的文件，是否保存后退出？", "退出",
                    JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
            if (choice == 2 || choice == JOptionPane.CLOSED_OPTION) {
                return;
            }
            if (choice == 0) {
                editorTabs.saveAll();
            }
        }
        Settings.get().save();
        dispose();
        System.exit(0);
    }

    // ================================================================== 编辑器功能

    public void find(boolean replace) {
        editorTabs.showFind(replace);
    }

    public void findNext(boolean forward) {
        editorTabs.findNext(forward);
    }

    public void complete() {
        JavaEditor editor = currentEditor();
        if (editor != null) {
            CompletionEngine.forEditor(editor).trigger();
        }
    }

    public void insertImage() {
        JavaEditor editor = currentEditor();
        if (editor == null || syncService == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("插入图片到当前 Question 小节");
        chooser.setFileFilter(new FileNameExtensionFilter("图片 (*.png, *.jpg, *.jpeg, *.gif)",
                "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            new MagicImageService(syncService).insertImageFile(editor, chooser.getSelectedFile().toPath());
        }
    }

    public void syncMarkdownNow() {
        if (syncService == null) {
            return;
        }
        LabDocument document = syncService.syncNow();
        statusBar.setMagicStats(document.questionCount(), document.imageCount());
        statusBar.showMessage("实验文档已同步（" + document.questionCount() + " 个小节，"
                + document.imageCount() + " 张图片）", false);
        if (sidebar != null) {
            sidebar.selectMarkdownTab();
        }
    }

    public void summarizeReport() {
        if (sidebar == null || reportService == null) {
            statusBar.showMessage("请先打开项目", true);
            return;
        }
        sidebar.selectReportTab();
        ReportPanel panel = sidebar.getReportPanel();
        panel.extract();
        panel.runAi();
    }

    /** Ctrl+B：在当前文件里找标识符的声明位置。 */
    public void gotoDeclaration() {
        JavaEditor editor = currentEditor();
        if (editor == null) {
            return;
        }
        String text = editor.getText();
        int caret = editor.getSelectionStart();
        int start = caret;
        while (start > 0 && Character.isJavaIdentifierPart(text.charAt(start - 1))) {
            start--;
        }
        int end = caret;
        while (end < text.length() && Character.isJavaIdentifierPart(text.charAt(end))) {
            end++;
        }
        if (end <= start) {
            statusBar.showMessage("光标处没有标识符", true);
            return;
        }
        String word = text.substring(start, end);
        String[] patterns = {
                "class " + word, "interface " + word, "enum " + word,
                word + "(", word + " (", word + " =", word + "=", word + ";"
        };
        int best = -1;
        for (String pattern : patterns) {
            int index = text.indexOf(pattern);
            if (index >= 0 && (best < 0 || index < best)) {
                best = index;
            }
        }
        if (best >= 0) {
            editor.scrollToOffset(best);
            statusBar.showMessage("已定位到 " + word + " 的声明", false);
        } else {
            statusBar.showMessage("当前文件中找不到 " + word + " 的声明", true);
        }
    }

    public void zoom(int delta) {
        JavaEditor editor = currentEditor();
        int base = editor != null ? editor.getFontSize() : Settings.get().getInt("editor.font.size", 15);
        int size = Math.max(9, Math.min(40, base + delta));
        for (JavaEditor each : editorTabs.getEditors()) {
            each.setFontSize(size);
        }
        statusBar.showMessage("字号：" + size, false);
    }

    public void resetZoom() {
        for (JavaEditor each : editorTabs.getEditors()) {
            each.setFontSize(Settings.DEFAULT_FONT_SIZE);
        }
        statusBar.showMessage("字号已恢复默认", false);
    }

    /** 深浅主题切换（全局：菜单/工具栏/标签页/项目树/侧边栏/状态栏/对话框一起变）。 */
    public void toggleTheme() {
        boolean toDark = !EditorTheme.current().dark;
        EditorTheme theme = toDark ? EditorTheme.DARK : EditorTheme.LIGHT;
        EditorTheme.setCurrent(theme);
        Settings.get().setString("editor.theme", toDark ? "dark" : "light");
        Settings.get().save();

        // 1) 先换 UIManager 色板
        Theme.apply(toDark);
        // 2) 刷新整棵组件树：标准组件换 UI 委托，自绘面板回调 Themed.applyTheme
        Theme.refreshTree(this, toDark);
        // 3) 编辑器本体与应用栏（菜单/工具栏）单独刷新
        for (JavaEditor editor : editorTabs.getEditors()) {
            editor.applyTheme(theme);
        }
        applyChromeTheme(toDark);
        statusBar.setDark(toDark);
        statusBar.showMessage("已切换到" + (toDark ? "深色" : "浅色") + "主题", false);
        SwingUtilities.updateComponentTreeUI(this);
        repaint();
    }

    /** 刷新菜单栏、工具栏、分割条等"窗口外壳"的颜色。 */
    private void applyChromeTheme(boolean dark) {
        if (getJMenuBar() != null) {
            getJMenuBar().setOpaque(true);
            getJMenuBar().setBackground(Theme.panelHeader());
            for (int i = 0; i < getJMenuBar().getMenuCount(); i++) {
                JMenu menu = getJMenuBar().getMenu(i);
                if (menu == null) {
                    continue;
                }
                menu.setBackground(Theme.panelHeader());
                menu.setForeground(Theme.text());
                for (int j = 0; j < menu.getItemCount(); j++) {
                    JMenuItem item = menu.getItem(j);
                    if (item != null) {
                        item.setForeground(Theme.text());
                    }
                }
            }
        }
        for (java.awt.Component component : getContentPane().getComponents()) {
            if (component instanceof JToolBar) {
                component.setBackground(Theme.panelBg());
                for (java.awt.Component button : ((JToolBar) component).getComponents()) {
                    button.setBackground(Theme.panelBg());
                    if (button instanceof JButton) {
                        ((JButton) button).setForeground(Theme.text());
                    } else if (button instanceof JLabel) {
                        ((JLabel) button).setForeground(Theme.accent());
                    }
                }
            }
        }
        for (JSplitPane split : new JSplitPane[]{workSplit, outerSplit, mainSplit}) {
            if (split != null) {
                split.setBackground(Theme.panelBg());
                split.setBorder(javax.swing.BorderFactory.createEmptyBorder());
            }
        }
    }

    // ================================================================== 运行与调试

    public void runCurrent(final boolean debug) {
        JavaEditor editor = currentEditor();
        Path file = editor == null ? null : editor.getFile();
        if (file != null && editor.isDirty()) {
            editorTabs.save(editor);
        }
        RunDebugService service = IdeServices.orNull(RunDebugService.class);
        java.util.List<Path> sources = collectJavaSources();
        Path outputDir = getProjectRoot() == null ? null
                : getProjectRoot().resolve("build").resolve("classes");
        RunDebugService.RunConfiguration configuration = new RunDebugService.RunConfiguration(
                getProjectRoot(), file, guessMainClass(file),
                file == null ? getProjectRoot() : file.getParent(), "", sources, outputDir);
        if (service != null) {
            toolWindow.selectConsole();
            mainSplit.setDividerLocation(getHeight() - 260);
            if (debug) {
                if (!service.supportsDebug()) {
                    statusBar.showMessage("运行模块暂不支持调试（RunDebugService.supportsDebug() 返回 false）", true);
                    return;
                }
                service.debug(configuration);
            } else {
                service.run(configuration);
            }
            statusBar.showMessage((debug ? "开始调试：" : "开始运行：")
                    + (configuration.mainClass == null ? "当前文件" : configuration.mainClass), false);
        } else {
            toolWindow.selectConsole();
            mainSplit.setDividerLocation(getHeight() - 260);
            statusBar.showMessage("运行/调试模块尚未接入：已通过 RunDebugService 接口把配置交给它", true);
            Log.info("RunDebugService 未注册，当前运行配置: " + configuration);
        }
    }

    public void stopRun() {
        RunDebugService service = IdeServices.orNull(RunDebugService.class);
        if (service != null) {
            service.stop();
            statusBar.showMessage("已请求停止", false);
        } else {
            statusBar.showMessage("运行/调试模块尚未接入", true);
        }
    }

    public void toggleBreakpoint() {
        JavaEditor editor = currentEditor();
        if (editor == null) {
            return;
        }
        statusBar.showMessage("断点由调试模块管理（当前位置：第 " + editor.getCaretLine()
                + " 行），已通过 RunDebugService 接口传递", false);
    }

    /** 收集项目内的 Java 源文件，交给运行模块编译。 */
    private java.util.List<Path> collectJavaSources() {
        java.util.List<Path> sources = new java.util.ArrayList<Path>();
        if (config == null) {
            return sources;
        }
        for (JavaEditor editor : editorTabs.getEditors()) {
            if (editor.getFile() != null && editor.getFile().toString().endsWith(".java")) {
                sources.add(editor.getFile());
            }
        }
        for (Path file : config.listJavaFiles()) {
            if (!sources.contains(file)) {
                sources.add(file);
            }
        }
        return sources;
    }

    /** 从源码里粗暴地猜一个主类名（有 main 方法且与文件名同名）。 */
    private String guessMainClass(Path file) {
        if (file == null) {
            return null;
        }
        String name = file.getFileName().toString();
        return name.endsWith(".java") ? name.substring(0, name.length() - 5) : null;
    }

    public void showTerminal() {
        toolWindow.selectTerminal();
        mainSplit.setDividerLocation(getHeight() - 260);
        TerminalService terminal = IdeServices.orNull(TerminalService.class);
        if (terminal != null) {
            terminal.show();
        } else {
            statusBar.showMessage("终端模块尚未接入：快捷键与接口已就绪", true);
        }
    }

    public void showConsole() {
        toolWindow.selectConsole();
        mainSplit.setDividerLocation(getHeight() - 260);
    }

    // ================================================================== 视图

    public void toggleProjectView() {
        com.xiaobai.ide.api.LayoutService layout = layoutService();
        if (layout != null) {
            layout.setProjectViewVisible(!isProjectViewVisible());
            return;
        }
        java.awt.Component left = outerSplit.getLeftComponent();
        boolean visible = left != null && left.isVisible();
        if (left != null) {
            left.setVisible(!visible);
        }
        outerSplit.setDividerLocation(visible ? 0 : 250);
        revalidate();
    }

    /** 左侧（项目视图）当前是否可见，兼容"被 C 模块替换过"的情况。 */
    public boolean isProjectViewVisible() {
        com.xiaobai.ide.api.LayoutService layout = layoutService();
        if (layout != null) {
            return layout.isProjectViewVisible();
        }
        java.awt.Component left = outerSplit.getLeftComponent();
        return left != null && left.isVisible();
    }

    public void toggleToolWindow() {
        com.xiaobai.ide.api.LayoutService layout = layoutService();
        if (layout != null) {
            layout.setToolWindowVisible(!toolWindow.isVisible());
            return;
        }
        boolean visible = toolWindow.isVisible();
        toolWindow.setVisible(!visible);
        revalidate();
        if (!visible) {
            mainSplit.setDividerLocation(getHeight() - 260);
        }
    }

    public void toggleSidebar() {
        if (sidebar == null) {
            statusBar.showMessage("请先打开项目", true);
            return;
        }
        com.xiaobai.ide.api.LayoutService layout = layoutService();
        if (layout != null) {
            layout.setSidebarVisible(!sidebar.isVisible());
            return;
        }
        sidebar.setVisible(!sidebar.isVisible());
        revalidate();
    }

    /**
     * 取"工作空间布局"模块注册的实现（可选）。
     *
     * <p>没有实现时返回 null，IDE 使用自己的分隔条逻辑；
     * 有实现时视图菜单、Alt+1/Alt+4/Alt+9 会交给它处理，
     * 避免出现"两套布局各改各的"。</p>
     */
    public com.xiaobai.ide.api.LayoutService layoutService() {
        return IdeServices.orNull(com.xiaobai.ide.api.LayoutService.class);
    }

    // ================================================================== 资源管理器接入

    private boolean explorerWired;

    /**
     * 把 {@link com.xiaobai.ide.api.ProjectExplorerService} 接到主窗口：
     * 用对方的组件替换左侧工具窗口，并把"选中文件"事件转成"打开文件"。
     *
     * <p>在构造时调用一次，并通过 {@link com.xiaobai.ide.core.ServiceRegistry}
     * 的注册监听器在对方后注册时再调用一次。</p>
     */
    public void installExplorerService() {
        final com.xiaobai.ide.api.ProjectExplorerService explorer =
                IdeServices.orNull(com.xiaobai.ide.api.ProjectExplorerService.class);
        if (explorer == null) {
            return;
        }
        javax.swing.JComponent component = explorer.getComponent();
        if (component != null && component != outerSplit.getLeftComponent()) {
            outerSplit.setLeftComponent(component);
            outerSplit.setDividerLocation(250);
            revalidate();
        }
        if (!explorerWired) {
            explorerWired = true;
            explorer.addSelectionListener(new Consumer<Path>() {
                @Override
                public void accept(Path path) {
                    if (path != null && Files.isRegularFile(path)) {
                        openFile(path);
                    }
                }
            });
        }
        if (config != null) {
            explorer.openProject(config.getProjectRoot());
        }
        statusBar.showMessage("资源管理器已接入", false);
    }

    /** 项目打开后通知资源管理器（若已接入）。 */
    private void notifyExplorerProjectOpened(Path root) {
        com.xiaobai.ide.api.ProjectExplorerService explorer =
                IdeServices.orNull(com.xiaobai.ide.api.ProjectExplorerService.class);
        if (explorer != null) {
            explorer.openProject(root);
            installExplorerService();
        }
    }

    // ================================================================== 访问器

    public EditorTabs getEditorTabs() {
        return editorTabs;
    }

    public ToolWindowPanel getToolWindow() {
        return toolWindow;
    }

    public StatusBar getStatusBar() {
        return statusBar;
    }

    public SidebarPanel getSidebar() {
        return sidebar;
    }

    public MarkdownSyncService getSyncService() {
        return syncService;
    }

    /** 供启动引导使用：打开项目后立即聚焦编辑器。 */
    public void focusEditor() {
        JavaEditor editor = currentEditor();
        if (editor != null) {
            editor.requestFocusInWindow();
        }
    }

    /** 启动时的欢迎信息。 */
    public void showWelcome() {
        statusBar.showMessage("欢迎使用 Xiao_Bai_coding —— 按 F1 查看快捷键，输入 QQQ 试试魔法注释", false);
    }

    /** 让 UI 使用精选字体（避免不同机器字体不一致）。 */
    public void applyUiFonts() {
        Font font = Theme.ui();
        javax.swing.UIManager.put("Label.font", font);
        SwingUtilities.updateComponentTreeUI(this);
        Toolkit.getDefaultToolkit().setDynamicLayout(true);
    }
}
