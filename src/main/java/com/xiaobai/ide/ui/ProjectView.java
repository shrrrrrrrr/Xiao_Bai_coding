package com.xiaobai.ide.ui;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * 项目视图（资源管理器的<b>内置降级实现</b>）。
 *
 * <p>当负责资源管理器的同学还没有接入 {@code ProjectExplorerService} 时，
 * IDE 用这个轻量文件树顶上，保证双击打开文件、目录展开等基本操作可用；
 * 一旦对方注册了服务，主窗口会换成对方的组件。</p>
 */
public final class ProjectView extends JPanel implements Themed {

    private static final long serialVersionUID = 1L;

    private final JTree tree;
    private DefaultMutableTreeNode rootNode = new DefaultMutableTreeNode("（未打开项目）");
    private final DefaultTreeModel model = new DefaultTreeModel(rootNode);
    private final JLabel title = new JLabel("项目");
    private Consumer<Path> openHandler;
    private Path root;

    public ProjectView() {
        setLayout(new BorderLayout());
        setBackground(Theme.PANEL_BG);
        setBorder(Theme.panelBorder());

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.PANEL_HEADER);
        header.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 6));
        title.setFont(Theme.ui(Font.BOLD, 12));
        title.setForeground(Theme.TEXT);
        header.add(title, BorderLayout.CENTER);

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        tools.setOpaque(false);
        JButton refresh = new JButton(Icons.of(Icons.Glyph.PROJECT, 14));
        refresh.setToolTipText("刷新");
        refresh.setBorder(BorderFactory.createEmptyBorder(1, 4, 1, 4));
        refresh.setContentAreaFilled(false);
        refresh.setFocusable(false);
        refresh.addActionListener(e -> reload());
        tools.add(refresh);
        header.add(tools, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        tree = new JTree(model);
        tree.setRootVisible(true);
        tree.setShowsRootHandles(true);
        tree.setFont(Theme.ui(Font.PLAIN, 12));
        tree.setRowHeight(22);
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.setCellRenderer(new Renderer());
        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() >= 2) {
                    openSelected();
                }
            }
        });
        tree.addTreeExpansionListener(new javax.swing.event.TreeExpansionListener() {
            @Override
            public void treeExpanded(javax.swing.event.TreeExpansionEvent event) {
                Object last = event.getPath().getLastPathComponent();
                if (last instanceof PathNode) {
                    loadChildren((PathNode) last);
                }
            }

            @Override
            public void treeCollapsed(javax.swing.event.TreeExpansionEvent event) {
                // 不需要处理
            }
        });

        JScrollPane scroll = new JScrollPane(tree);
        scroll.setBorder(null);
        add(scroll, BorderLayout.CENTER);
        setPreferredSize(new Dimension(240, 400));
    }

    public void setOpenHandler(Consumer<Path> handler) {
        this.openHandler = handler;
    }

    /** 打开项目根目录。 */
    public void setProjectRoot(Path root) {
        this.root = root;
        title.setText(root == null ? "项目" : root.getFileName().toString());
        if (root == null) {
            rootNode = new DefaultMutableTreeNode("（未打开项目）");
            model.setRoot(rootNode);
            return;
        }
        PathNode rootPathNode = new PathNode(root, true);
        rootNode = new DefaultMutableTreeNode(rootPathNode);
        model.setRoot(rootNode);
        loadChildren(rootPathNode);
        tree.expandPath(new TreePath(rootNode.getPath()));
    }

    public void reload() {
        if (root != null) {
            setProjectRoot(root);
        }
    }

    /** 在树中定位文件。 */
    public void reveal(Path file) {
        if (root == null || file == null) {
            return;
        }
        DefaultMutableTreeNode node = findNode(rootNode, file.toAbsolutePath().normalize());
        if (node != null) {
            TreePath path = new TreePath(node.getPath());
            tree.expandPath(path.getParentPath());
            tree.setSelectionPath(path);
            tree.scrollPathToVisible(path);
        }
    }

    private DefaultMutableTreeNode findNode(DefaultMutableTreeNode node, Path target) {
        Object userObject = node.getUserObject();
        if (userObject instanceof PathNode
                && ((PathNode) userObject).path.toAbsolutePath().normalize().equals(target)) {
            return node;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            DefaultMutableTreeNode found = findNode((DefaultMutableTreeNode) node.getChildAt(i), target);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private void openSelected() {
        TreePath path = tree.getSelectionPath();
        if (path == null) {
            return;
        }
        DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
        if (node.getUserObject() instanceof PathNode) {
            PathNode pathNode = (PathNode) node.getUserObject();
            if (!pathNode.directory && openHandler != null) {
                openHandler.accept(pathNode.path);
            }
        }
    }

    /** 懒加载子节点。 */
    private void loadChildren(PathNode parent) {
        DefaultMutableTreeNode parentNode = (DefaultMutableTreeNode) findNodeByPath(rootNode, parent);
        if (parentNode == null || parentNode.getChildCount() > 0) {
            return;
        }
        List<Path> children = new ArrayList<Path>();
        try {
            java.nio.file.DirectoryStream<Path> stream = Files.newDirectoryStream(parent.path);
            try {
                for (Path child : stream) {
                    String name = child.getFileName().toString();
                    if (name.startsWith(".")) {
                        continue;
                    }
                    if (Files.isDirectory(child)
                            || name.endsWith(".java") || name.endsWith(".md")
                            || name.endsWith(".docx") || name.endsWith(".txt")
                            || name.endsWith(".properties")) {
                        children.add(child);
                    }
                }
            } finally {
                stream.close();
            }
        } catch (IOException e) {
            return;
        }
        java.util.Collections.sort(children, new Comparator<Path>() {
            @Override
            public int compare(Path a, Path b) {
                boolean da = Files.isDirectory(a);
                boolean db = Files.isDirectory(b);
                if (da != db) {
                    return da ? -1 : 1;
                }
                return a.getFileName().toString().compareToIgnoreCase(b.getFileName().toString());
            }
        });
        for (Path child : children) {
            boolean dir = Files.isDirectory(child);
            PathNode node = new PathNode(child, dir);
            DefaultMutableTreeNode treeNode = new DefaultMutableTreeNode(node);
            if (dir) {
                treeNode.add(new DefaultMutableTreeNode("加载中…"));
            }
            parentNode.add(treeNode);
        }
        model.reload(parentNode);
    }

    private DefaultMutableTreeNode findNodeByPath(DefaultMutableTreeNode node, PathNode target) {
        if (node.getUserObject() == target) {
            return node;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            DefaultMutableTreeNode found = findNodeByPath((DefaultMutableTreeNode) node.getChildAt(i), target);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    @Override
    public void applyTheme(boolean dark) {
        setBackground(Theme.panelBg());
        setBorder(Theme.panelBorder());
        tree.setBackground(dark ? new java.awt.Color(0x3C, 0x3F, 0x41) : java.awt.Color.WHITE);
        tree.setForeground(Theme.text());
        title.setForeground(Theme.text());
        java.awt.Container parent = getParent();
        if (parent != null) {
            parent.setBackground(Theme.panelBg());
        }
        for (java.awt.Component child : getComponents()) {
            if (child instanceof JPanel) {
                child.setBackground(Theme.panelHeader());
            }
        }
        repaint();
    }

    /** 树节点数据。 */
    private static final class PathNode {
        final Path path;
        final boolean directory;

        PathNode(Path path, boolean directory) {
            this.path = path;
            this.directory = directory;
        }

        @Override
        public String toString() {
            return path.getFileName() == null ? path.toString() : path.getFileName().toString();
        }
    }

    /** 渲染：目录用文件夹图标，.java 用 J 图标。 */
    private static final class Renderer extends DefaultTreeCellRenderer {
        private static final long serialVersionUID = 1L;
        private final Icon folder = Icons.of(Icons.Glyph.FOLDER, 14);
        private final Icon java = Icons.of(Icons.Glyph.FILE_JAVA, 14);
        private final Icon plain = Icons.of(Icons.Glyph.NEW_FILE, 14);

        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel,
                                                      boolean expanded, boolean leaf, int row, boolean hasFocus) {
            super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
            setFont(Theme.ui(Font.PLAIN, 12));
            Object userObject = value instanceof DefaultMutableTreeNode
                    ? ((DefaultMutableTreeNode) value).getUserObject() : value;
            if (userObject instanceof PathNode) {
                PathNode node = (PathNode) userObject;
                setText(node.toString());
                setIcon(node.directory ? folder : (node.toString().endsWith(".java") ? java : plain));
            } else {
                setIcon(null);
            }
            return this;
        }
    }
}
