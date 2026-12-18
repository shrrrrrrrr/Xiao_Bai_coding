package com.xiaobai.ide.ui;

import com.xiaobai.ide.core.EventBus;
import com.xiaobai.ide.core.IoUtils;
import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.Texts;
import com.xiaobai.ide.core.events.Events;
import com.xiaobai.ide.editor.JavaEditor;
import com.xiaobai.ide.editor.search.FindReplaceBar;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 编辑器工作区：多标签、打开/保存/关闭、每标签自带查找栏。
 */
public final class EditorTabs extends JPanel implements Themed {

    private static final long serialVersionUID = 1L;

    /** 一个标签页的内容。 */
    private static final class TabContent extends JPanel {
        private static final long serialVersionUID = 1L;
        final JavaEditor editor;
        final FindReplaceBar findBar;
        final JScrollPane scroll;

        TabContent(JavaEditor editor, FindReplaceBar findBar, JScrollPane scroll) {
            this.editor = editor;
            this.findBar = findBar;
            this.scroll = scroll;
        }
    }

    private final JTabbedPane tabs = new JTabbedPane();
    private final Map<Path, TabContent> openTabs = new LinkedHashMap<Path, TabContent>();
    private final List<JavaEditor> untitled = new ArrayList<JavaEditor>();
    private int untitledCounter = 0;

    public EditorTabs() {
        setLayout(new BorderLayout());
        setBackground(Theme.PANEL_BG);
        tabs.setFont(Theme.ui());
        tabs.setBorder(BorderFactory.createEmptyBorder());
        tabs.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        add(tabs, BorderLayout.CENTER);

        // 鼠标中键关闭标签
        tabs.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON2) {
                    int index = tabs.indexAtLocation(e.getX(), e.getY());
                    if (index >= 0) {
                        JavaEditor editor = editorAt(index);
                        if (editor != null) {
                            close(editor);
                        }
                    }
                }
            }
        });
    }

    // ------------------------------------------------------------------ 打开

    /** 打开文件（已打开则切换过去）。 */
    public JavaEditor openFile(Path file) {
        Path key = file.toAbsolutePath().normalize();
        TabContent existing = openTabs.get(key);
        if (existing != null) {
            tabs.setSelectedComponent(existing);
            existing.editor.requestFocusInWindow();
            return existing.editor;
        }
        String content;
        try {
            content = Files.isRegularFile(key) ? IoUtils.readUtf8(key) : "";
        } catch (IOException e) {
            Log.error("读取文件失败: " + key, e);
            JOptionPane.showMessageDialog(this, "无法读取文件：\n" + key + "\n" + e.getMessage(),
                    "打开失败", JOptionPane.ERROR_MESSAGE);
            return null;
        }
        JavaEditor editor = new JavaEditor(key, content);
        editor.setDirty(false);
        TabContent tab = createTab(editor, file.getFileName().toString());
        openTabs.put(key, tab);
        addTab(tab, file.getFileName().toString());
        EventBus.get().publish(new Events.FileOpenedEvent(key));
        return editor;
    }

    /** 新建未命名文件。 */
    public JavaEditor newFile(String name) {
        String title = name == null || name.trim().isEmpty()
                ? "未命名" + (++untitledCounter) + ".java" : name;
        JavaEditor editor = new JavaEditor(null, "");
        editor.putClientProperty("untitledName", title);
        TabContent tab = createTab(editor, title);
        untitled.add(editor);
        addTab(tab, title);
        return editor;
    }

    private TabContent createTab(final JavaEditor editor, String title) {
        FindReplaceBar findBar = new FindReplaceBar();
        JScrollPane scroll = new JScrollPane(editor);
        scroll.setRowHeaderView(editor.getGutter());
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setPreferredSize(new Dimension(400, 300));

        TabContent tab = new TabContent(editor, findBar, scroll);
        tab.setLayout(new BorderLayout());
        tab.add(findBar, BorderLayout.NORTH);
        tab.add(scroll, BorderLayout.CENTER);

        editor.addPropertyChangeListener(new java.beans.PropertyChangeListener() {
            @Override
            public void propertyChange(java.beans.PropertyChangeEvent evt) {
                if ("dirty".equals(evt.getPropertyName()) || "file".equals(evt.getPropertyName())) {
                    updateTabTitle(editor);
                }
            }
        });
        return tab;
    }

    private void addTab(final TabContent tab, String title) {
        tabs.addTab(title, tab);
        final JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        header.setOpaque(false);
        final JLabel label = new JLabel(title);
        label.setFont(Theme.ui());
        final JButton close = new JButton("×");
        close.setFont(Theme.ui(1, 14));
        close.setMargin(new java.awt.Insets(0, 2, 0, 2));
        close.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
        close.setContentAreaFilled(false);
        close.setFocusable(false);
        close.setToolTipText("关闭 (Ctrl+F4)");
        close.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                close(tab.editor);
            }
        });
        header.add(label);
        header.add(close);
        header.setToolTipText(title);
        int index = tabs.indexOfComponent(tab);
        tabs.setTabComponentAt(index, header);
        tabs.setToolTipTextAt(index, title);
        tabs.setSelectedComponent(tab);
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                tab.editor.requestFocusInWindow();
            }
        });
    }

    private void updateTabTitle(JavaEditor editor) {
        TabContent tab = findTab(editor);
        if (tab == null) {
            return;
        }
        int index = tabs.indexOfComponent(tab);
        if (index < 0) {
            return;
        }
        java.awt.Component comp = tabs.getTabComponentAt(index);
        if (comp instanceof JPanel) {
            JPanel header = (JPanel) comp;
            for (java.awt.Component child : header.getComponents()) {
                if (child instanceof JLabel) {
                    String base = editor.getFile() != null ? editor.getFile().getFileName().toString()
                            : Texts.nvl((String) editor.getClientProperty("untitledName"), "未命名.java");
                    ((JLabel) child).setText((editor.isDirty() ? "● " : "") + base);
                    ((JLabel) child).setForeground(editor.isDirty() ? new java.awt.Color(0x9A, 0x4A, 0x00)
                            : Theme.TEXT);
                }
            }
        }
    }

    // ------------------------------------------------------------------ 查询

    public JavaEditor getCurrentEditor() {
        java.awt.Component selected = tabs.getSelectedComponent();
        return selected instanceof TabContent ? ((TabContent) selected).editor : null;
    }

    public FindReplaceBar getCurrentFindBar() {
        java.awt.Component selected = tabs.getSelectedComponent();
        return selected instanceof TabContent ? ((TabContent) selected).findBar : null;
    }

    public List<JavaEditor> getEditors() {
        List<JavaEditor> list = new ArrayList<JavaEditor>();
        for (int i = 0; i < tabs.getTabCount(); i++) {
            java.awt.Component comp = tabs.getComponentAt(i);
            if (comp instanceof TabContent) {
                list.add(((TabContent) comp).editor);
            }
        }
        return list;
    }

    private JavaEditor editorAt(int index) {
        java.awt.Component comp = tabs.getComponentAt(index);
        return comp instanceof TabContent ? ((TabContent) comp).editor : null;
    }

    private TabContent findTab(JavaEditor editor) {
        for (int i = 0; i < tabs.getTabCount(); i++) {
            java.awt.Component comp = tabs.getComponentAt(i);
            if (comp instanceof TabContent && ((TabContent) comp).editor == editor) {
                return (TabContent) comp;
            }
        }
        return null;
    }

    public int getTabCount() {
        return tabs.getTabCount();
    }

    // ------------------------------------------------------------------ 保存

    /** 保存（需要时弹另存为）。 */
    public boolean save(JavaEditor editor) {
        if (editor == null) {
            return false;
        }
        Path file = editor.getFile();
        if (file == null) {
            javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
            chooser.setDialogTitle("保存 Java 文件");
            chooser.setSelectedFile(new java.io.File(
                    Texts.nvl((String) editor.getClientProperty("untitledName"), "Main.java")));
            if (chooser.showSaveDialog(this) != javax.swing.JFileChooser.APPROVE_OPTION) {
                return false;
            }
            file = chooser.getSelectedFile().toPath();
            if (!file.toString().toLowerCase().endsWith(".java")) {
                file = file.resolveSibling(file.getFileName().toString() + ".java");
            }
            editor.setFile(file);
            untitled.remove(editor);
            openTabs.put(file.toAbsolutePath().normalize(), findTab(editor));
        }
        try {
            IoUtils.writeUtf8(file, editor.getText());
            editor.setDirty(false);
            updateTabTitle(editor);
            EventBus.get().publish(new Events.FileSavedEvent(file));
            Log.info("已保存: " + file);
            return true;
        } catch (IOException e) {
            Log.error("保存失败: " + file, e);
            JOptionPane.showMessageDialog(this, "保存失败：\n" + e.getMessage(),
                    "保存", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    public int saveAll() {
        int count = 0;
        for (JavaEditor editor : getEditors()) {
            if (editor.isDirty()) {
                if (save(editor)) {
                    count++;
                }
            }
        }
        return count;
    }

    // ------------------------------------------------------------------ 关闭

    public void closeCurrent() {
        JavaEditor editor = getCurrentEditor();
        if (editor != null) {
            close(editor);
        }
    }

    /** 关闭某个编辑器；有未保存修改时询问。 */
    public boolean close(JavaEditor editor) {
        TabContent tab = findTab(editor);
        if (tab == null) {
            return false;
        }
        if (editor.isDirty()) {
            String name = editor.getFile() != null ? editor.getFile().getFileName().toString() : "未命名";
            Object[] options = {"保存", "不保存", "取消"};
            int choice = JOptionPane.showOptionDialog(this,
                    "是否保存对 “" + name + "” 的修改？", "关闭文件",
                    JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
            if (choice == 2 || choice == JOptionPane.CLOSED_OPTION) {
                return false;
            }
            if (choice == 0 && !save(editor)) {
                return false;
            }
        }
        if (editor.getFile() != null) {
            openTabs.remove(editor.getFile().toAbsolutePath().normalize());
        }
        untitled.remove(editor);
        tabs.remove(tab);
        EventBus.get().publish(new Events.FileClosedEvent(editor.getFile()));
        return true;
    }

    /** 关闭全部（返回 false 表示用户取消）。 */
    public boolean closeAll() {
        for (JavaEditor editor : getEditors()) {
            if (!close(editor)) {
                return false;
            }
        }
        return true;
    }

    /** 是否有未保存的修改。 */
    public boolean hasDirty() {
        for (JavaEditor editor : getEditors()) {
            if (editor.isDirty()) {
                return true;
            }
        }
        return false;
    }

    /** 显示查找栏。 */
    public void showFind(boolean replace) {
        JavaEditor editor = getCurrentEditor();
        if (editor == null) {
            return;
        }
        TabContent tab = findTab(editor);
        if (tab != null) {
            tab.findBar.open(editor, replace);
        }
    }

    /** 查找下一个/上一个（不打开栏位时复用上次关键字）。 */
    public void findNext(boolean forward) {
        JavaEditor editor = getCurrentEditor();
        if (editor == null) {
            return;
        }
        TabContent tab = findTab(editor);
        if (tab == null) {
            return;
        }
        if (!tab.findBar.isVisible()) {
            tab.findBar.open(editor, false);
            return;
        }
        if (forward) {
            tab.findBar.findNext();
        } else {
            tab.findBar.findPrevious();
        }
    }

    public JTabbedPane getTabs() {
        return tabs;
    }

    @Override
    public void applyTheme(boolean dark) {
        setBackground(Theme.panelBg());
        tabs.setBackground(Theme.panelBg());
        tabs.setForeground(Theme.text());
        for (int i = 0; i < tabs.getTabCount(); i++) {
            java.awt.Component header = tabs.getTabComponentAt(i);
            if (header instanceof JPanel) {
                for (java.awt.Component child : ((JPanel) header).getComponents()) {
                    if (child instanceof JLabel) {
                        child.setForeground(Theme.text());
                    } else if (child instanceof JButton) {
                        child.setForeground(Theme.textMuted());
                        ((JButton) child).setBackground(Theme.panelBg());
                    }
                }
            }
            java.awt.Component content = tabs.getComponentAt(i);
            if (content instanceof TabContent) {
                TabContent tab = (TabContent) content;
                tab.setBackground(Theme.panelBg());
                tab.editor.applyTheme(com.xiaobai.ide.editor.theme.EditorTheme.current());
                tab.findBar.applyTheme(dark);
            }
        }
        repaint();
    }
}
