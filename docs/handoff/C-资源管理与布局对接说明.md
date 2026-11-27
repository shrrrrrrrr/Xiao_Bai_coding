# 给 C（项目资源与工作空间布局）的对接说明

> 目标：让你的 `ProjectTree` 接管左侧资源管理器面板，让你的 `WorkspaceManager` 接管分隔条控制。
>
> 你需要**改 2 个类、注册 2 行**。`ProjectManager`、`FileManager` 完全不用动。

---

## 1. 你的现状与目标

```
你的现有设计                          统一后
────────────────────────────────────────────────────────────────
ProjectTree（JTree 面板）        →   implements ProjectExplorerService
WorkspaceManager（管 JSplitPane） →   implements LayoutService（可选但建议）
ProjectManager.createProject/open →   内部调用，不对外暴露
FileManager.listChildren/rename   →   内部调用，不对外暴露
```

对外只保留两个接口，`ProjectManager` / `FileManager` 变成你的**内部实现细节**——这正是面向对象的封装：外面只认 `openProject / refresh / revealFile`，不关心你是不是用 `JTree`。

---

## 2. 接口一：`ProjectExplorerService`（必须做）

```java
package com.xiaobai.ide.api;

public interface ProjectExplorerService {
    void openProject(Path root);
    Path getProjectRoot();
    Path getSelectedPath();
    void refresh();
    void revealFile(Path file);
    void addSelectionListener(Consumer<Path> listener);
    void removeSelectionListener(Consumer<Path> listener);
    JComponent getComponent();
}
```

### IDE 会在什么时候调用

| 时机 | IDE 调用 | 你应该做什么 |
|---|---|---|
| 用户「文件 → 打开项目」 | `openProject(root)` | `ProjectManager.openProject(root)` + `refreshTree(root)` |
| 用户按 `Ctrl+Shift+N` 快速打开 | 无（IDE 自己扫盘） | — |
| 文件被打开（任何来源） | `revealFile(file)` | 展开父目录并选中该节点 |
| 用户「另存为 / 新建文件」后 | `refresh()` | 重新扫描当前根 |
| IDE 启动时你已经注册 | 先 `getComponent()`，再（若有项目）`openProject` | 返回面板组件 |

### 改造代码（直接抄）

```java
package com.xiaobai.project;

import com.xiaobai.ide.api.ProjectExplorerService;

import javax.swing.JComponent;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class ProjectTree extends JPanel implements ProjectExplorerService {

    private final ProjectManager projects;      // 你已有的
    private final FileManager files;            // 你已有的
    private final JTree tree;                   // 你已有的
    private final List<Consumer<Path>> listeners = new CopyOnWriteArrayList<>();

    public ProjectTree(ProjectManager projects, FileManager files) {
        this.projects = projects;
        this.files = files;
        // ... 你原来的构造 ...

        // 关键：把"用户激活文件"转成回调，而不是自己 new 一个编辑器
        tree.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    fireSelectionIfFile();
                }
            }
        });
        tree.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    fireSelectionIfFile();
                }
            }
        });
    }

    // ---------------- ProjectExplorerService ----------------

    @Override
    public void openProject(Path root) {
        projects.openProject(root);     // 你的方法
        refreshTree(root);              // 你的方法
    }

    @Override
    public Path getProjectRoot() {
        return projects.getRoot();      // 你的方法
    }

    @Override
    public Path getSelectedPath() {
        TreePath path = tree.getSelectionPath();
        if (path == null) return null;
        Object node = path.getLastPathComponent();
        return toPath(node);            // 你的转换方法
    }

    @Override
    public void refresh() {
        refreshTree(projects.getRoot());
    }

    @Override
    public void revealFile(Path file) {
        // 展开父目录 → 选中 → scrollPathToVisible
        // 找不到（未展开的懒加载节点）时先展开父链再试一次
    }

    @Override
    public void addSelectionListener(Consumer<Path> listener) {
        listeners.add(listener);
    }

    @Override
    public void removeSelectionListener(Consumer<Path> listener) {
        listeners.remove(listener);
    }

    @Override
    public JComponent getComponent() {
        return this;
    }

    // ---------------- 内部 ----------------

    /** 只在"双击 / 回车"时触发；单击选中不要触发，否则方向键会疯狂开文件。 */
    private void fireSelectionIfFile() {
        Path selected = getSelectedPath();
        if (selected != null && Files.isRegularFile(selected)) {
            for (Consumer<Path> listener : listeners) {
                listener.accept(selected);
            }
        }
    }
}
```

### ⚠️ 三个必须注意的点

1. **不要自己创建编辑器窗口**。你只负责 `listener.accept(path)`，由 IDE 的 `MainFrame.openFile(path)` 统一开标签页。否则会出现"两套标签页 / 两个窗口"。
2. **只在双击或回车时触发**，不要监听 `TreeSelectionListener` 直接回调。IDE 收到回调就会打开文件，单击就触发会让方向键浏览变成连续开文件。
3. **`getComponent()` 必须返回同一实例**。IDE 会把它塞进 `JSplitPane` 左侧，重复调用不能新建。

---

## 3. 接口二：`LayoutService`（建议做，可选）

你的 `WorkspaceManager` 已经持有 `mainSplit` / `bottomSplit`，天然就是这个接口的实现。

```java
public interface LayoutService {
    void setProjectViewVisible(boolean visible);
    boolean isProjectViewVisible();
    void setToolWindowVisible(boolean visible);
    boolean isToolWindowVisible();
    void setSidebarVisible(boolean visible);
    boolean isSidebarVisible();
    void setDividerPositions(int projectWidth, int toolWindowHeight);
}
```

### IDE 会在什么时候调用

| 快捷键 / 菜单 | IDE 调用 |
|---|---|
| `Alt+1` 显示/隐藏项目视图 | `setProjectViewVisible(!isProjectViewVisible())` |
| `Alt+4` 显示/隐藏底部工具窗口 | `setToolWindowVisible(...)` |
| `Alt+9` 显示/隐藏右侧实验文档 | `setSidebarVisible(...)` |
| 打开项目后 | 可能调用 `setDividerPositions(250, 260)` |

**如果不实现**：IDE 用自己的分隔条逻辑，功能不会坏，只是布局控制有两套（你的和它的）可能打架。所以建议实现。

### 改造代码

```java
public class WorkspaceManager implements LayoutService {

    private JSplitPane mainSplit;     // 你已有的
    private JSplitPane bottomSplit;   // 你已有的
    private JComponent projectPanel;  // 你已有的
    private JComponent toolWindow;    // 你已有的
    private JComponent sidebar;       // 你已有的

    @Override
    public void setProjectViewVisible(boolean visible) {
        projectPanel.setVisible(visible);
        mainSplit.setDividerLocation(visible ? 250 : 0);
        mainSplit.revalidate();
    }

    @Override
    public boolean isProjectViewVisible() {
        return projectPanel.isVisible();
    }

    @Override
    public void setToolWindowVisible(boolean visible) {
        toolWindow.setVisible(visible);
        if (visible) {
            bottomSplit.setDividerLocation(bottomSplit.getHeight() - 260);
        }
        bottomSplit.revalidate();
    }

    @Override
    public boolean isToolWindowVisible() {
        return toolWindow.isVisible();
    }

    @Override
    public void setSidebarVisible(boolean visible) {
        sidebar.setVisible(visible);
        bottomSplit.setDividerLocation(visible ? bottomSplit.getWidth() - 460 : bottomSplit.getWidth());
        bottomSplit.revalidate();
    }

    @Override
    public boolean isSidebarVisible() {
        return sidebar.isVisible();
    }

    @Override
    public void setDividerPositions(int projectWidth, int toolWindowHeight) {
        mainSplit.setDividerLocation(Math.max(0, projectWidth));
        bottomSplit.setDividerLocation(Math.max(0, bottomSplit.getHeight() - toolWindowHeight));
    }
}
```

> 上面字段名按你图里的 `mainSplit` / `bottomSplit` 写的，实际以你代码为准。

---

## 4. 注册（2 行）

```java
import com.xiaobai.ide.core.ServiceRegistry;

ServiceRegistry.get().register(ProjectExplorerService.class, projectTree);
ServiceRegistry.get().register(LayoutService.class, workspaceManager);
```

### 注册时机（很重要）

**必须放在 `MainFrame` 构造之后**：

```java
MainFrame frame = new MainFrame();
frame.setVisible(true);

ServiceRegistry.get().register(ProjectExplorerService.class, projectTree);
ServiceRegistry.get().register(LayoutService.class, workspaceManager);
```

原因：`MainFrame` 构造时会挂一个注册监听器；你后注册，IDE 会自动：

1. 调用你的 `getComponent()`，**替换掉左侧的内置文件树**；
2. 调用 `addSelectionListener(...)`，把你的双击事件接到 `openFile`；
3. 如果已经打开了项目，调用 `openProject(root)` 让你同步。

`LayoutService` 没有监听器，但 IDE 每次按 `Alt+1/4/9` 都是**实时查询注册表**的，所以后注册也能立刻生效。

---

## 5. 自测清单

| # | 操作 | 期望 |
|---|---|---|
| 1 | 启动 IDE | 左侧显示**你的**项目树（不是内置的简易树） |
| 2 | 双击 `Main.java` | 右侧编辑器新标签打开，**没有**第二个窗口 |
| 3 | 在编辑器里切到另一个文件标签 | 左侧项目树自动展开并选中对应文件（`revealFile`） |
| 4 | 按 `Alt+1` 两次 | 左侧面板隐藏再出现，用的是你的 `WorkspaceManager` |
| 5 | 新建文件后 | 树里能看到新文件（`refresh`） |
| 6 | 用方向键在树上移动 | **不**会连续打开文件 |

---

## 6. 常见坑

| 现象 | 原因 | 解决 |
|---|---|---|
| 左侧还是内置树 | 注册早于 `MainFrame` 构造 | 放到 `setVisible(true)` 之后 |
| 出现两个窗口/两套标签 | 你在双击里自己 `new JFrame`/`new Editor` | 只回调 listener，由 IDE 打开 |
| 方向键一动就开一堆文件 | 用 `TreeSelectionListener` 触发 | 改成双击 / 回车触发 |
| `Alt+1` 没反应 | `LayoutService` 没注册，且 IDE 自带逻辑在改它自己的分隔条 | 注册 `LayoutService` |
| `revealFile` 没效果 | 懒加载节点的父链没展开 | 先逐个父目录展开，再 `scrollPathToVisible` |
| 打开项目后树是空的 | 没实现 `openProject` 里的 `refreshTree` | 见上面代码 |

---

## 7. 你可以先不做的事

- `LayoutService` 整块可以先不实现（IDE 有兜底）；
- `revealFile` 可以先只做"如果节点已可见就选中"，懒加载展开后补；
- `getSelectedPath()` 返回 null 是安全的，IDE 会忽略。

---

## 8. 参考资料

- 接口源码：`src/main/java/com/xiaobai/ide/api/ProjectExplorerService.java`、`LayoutService.java`
- IDE 侧接线：`src/main/java/com/xiaobai/ide/ui/MainFrame.java` 的 `installExplorerService()` / `notifyExplorerProjectOpened()`
- 整合 UML：`docs/uml/integrated/01-interface-contract.puml`、`03-integration-sequence.puml`（链路①）
- 全组说明：`docs/uml/integrated/README.md`
