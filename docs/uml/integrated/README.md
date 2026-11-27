# 整合后的 UML 与接口统一说明

> 本目录是**全组共用**的 UML 源文件。原先各成员在自己的分支里画的图，接口名/参数各不相同；这一版把它们统一到 `com.xiaobai.ide.api` 的 8 个接口上，并给出每个成员**需要改的最小代码**。

---

## 一、怎么打开这些图（三种方式，任选）

### 方式 1：IntelliJ IDEA 插件（推荐，答辩现场最稳）

1. `File → Settings → Plugins`，搜索 **PlantUML Integration**，Install 后重启；
2. 打开 `docs/uml/integrated/00-overview.puml`，右侧即出现渲染结果；
3. 右键编辑器 → `PlantUML: Export Current Diagram` → 选 `png`，导出到 PPT。

> 需要本机有 Java（你已经有 JDK 25）。中文若显示方块，把文件里的
> `skinparam defaultFontName "Microsoft YaHei"` 改成 `"SimHei"`。

### 方式 2：VS Code

装扩展 **PlantUML**（jebbs.plantuml），打开 `.puml` 后 `Alt+D` 预览，`Ctrl+Shift+P → PlantUML: Export Current Diagram` 导出。

### 方式 3：不装任何东西（在线）

1. 用记事本打开 `.puml`，全选复制；
2. 打开 <https://www.plantuml.com/plantuml/uml/>，粘贴到左侧，右侧出图；
3. 右上角可下载 PNG/SVG。

> 每个文件都以 `@startuml` 开头、`@enduml` 结尾，可以整段粘贴。

### 方式 4：命令行（有 `plantuml.jar` 时批量导出）

```bat
java -jar plantuml.jar -charset UTF-8 -tpng docs\uml\integrated\*.puml
```

---

## 二、文件清单（本目录）

| 文件 | 类型 | 用途 | 建议放 PPT 第几页 |
|---|---|---|---|
| `00-overview.puml` | 总览组件图 | 一张图讲清 4 个成员各做什么、靠什么接口拼起来 | 第 1 页（开题/分工） |
| `01-interface-contract.puml` | 接口契约类图 | **整合的核心**：8 个接口 + 各成员现有类如何 `implements` | 第 2 页（接口统一） |
| `02-full-class.puml` | 完整类图 | A/B/C/D 全部主要类与关系，作为技术附录 | 附录 |
| `03-integration-sequence.puml` | 时序图 ×3 | ①双击打开文件 ②运行→编译→终端 ③AI→Word | 第 3~5 页（联调演示） |

原有的 `docs/uml/01~08` 是 A 模块（编辑器）自己的细分图，作为**深入讲解**用，不冲突。

---

## 三、统一后的接口清单（8 个）

全部位于 `com.xiaobai.ide.api`，**只依赖 JDK 与 Swing**，不依赖任何实现类。

| 接口 | 原属模块 | 原类 → 统一接口 | 必实现方法 |
|---|---|---|---|
| `ProjectExplorerService` | C | `ProjectTree` → 本接口 | `openProject / getProjectRoot / getSelectedPath / refresh / revealFile / addSelectionListener / removeSelectionListener / getComponent` |
| `LayoutService` | C | `WorkspaceManager` → 本接口（**可选**） | 5 个：3 组显隐 + 2 个查询 + `setDividerPositions` |
| `TerminalService` | D | `Terminal` → 本接口 | `show / hide / isVisible / runInProject / sendText / clear / getComponent` |
| `RunDebugService` | D | `JavaRunService` → 本接口 | `run / debug / stop / getState`（其余 4 个有 `default`） |
| `DebugConsoleService` | D | 同一个 `Terminal` 也可实现 | `show / hide / isVisible / appendLine / append / clear / getComponent` |
| `MarkdownViewService` | A（内置，可替换） | `MarkdownPreview` 的增强版 | `setDocument / getDocument / updateContent / getContent / revealQuestion / setDirty / getComponent` |
| `WordViewService` | B | `WordEditor` → 本接口 | `setDocument / getDocument / reload / revealSection / insertSectionText / getComponent` |
| `AiService` | A/D 共用 | `HttpAiService` / `OfflineAiService` 已实现 | `complete / name` |

### 为什么这样定（答辩可讲）

1. **接口方法数控制在 8 个以内**。C 模块的 `WorkspaceManager` 有 5 个方法、D 模块的 `Terminal` 有 4 个，一一对应，几乎不用改内部实现。
2. **可选能力全部用 `default` 方法**。`RunDebugService` 的 `addStateListener / listMainClasses / supportsDebug`、`WordViewService` 的 `open / enableReportMode / isModified` 都有空实现，所以 **D 和 B 只实现 4~6 个方法就能编译**，以后我们在接口上追加方法也不会让他们的代码编译失败。
3. **命名统一用 `xxxService`**。原图里有 `Editor / DocumentAdapter / WordService / JavaRunService / Terminal / WorkspaceManager / ProjectManager` 七种风格，现在对外只暴露一种。
4. **依赖方向单一**：`实现类 → 接口 → ServiceRegistry ← IdeServices ← UI`。任何模块都不 import 另一个模块的实现类。

---

## 四、各成员需要做的修改（最小改动清单）

### A（本项目，已完成）

- 新增 `LayoutService`；
- `RunDebugService` 增加 `sources / outputDir` 两个字段 + 4 个 `default` 方法；
- `WordViewService` 增加 `open / enableReportMode / isModified` 三个 `default` 方法；
- `ReportService.writeToWordPreferView(...)`：**优先写入 B 模块的文档模型**，对方不接收才退回直接改 docx；
- 视图菜单（`Alt+1/4/9`）改为优先调用 `LayoutService`，未注册时用自己的分隔条。

> 自检 66 项仍全绿，说明这次接口改动没有破坏既有功能。

### B（Word 编辑器）—— 需要改 1 个类

```java
public class WordEditor implements Editor, WordViewService {   // 只加一个 implements

    @Override public void setDocument(Path docxFile) { open(docxFile); }
    @Override public Path getDocument() { return getCurrentPath(); }
    @Override public void reload() { open(getCurrentPath()); }
    @Override public void revealSection(String label) {
        // 滚动到对应 WordParagraph
    }
    @Override public boolean insertSectionText(String label, String text) {
        // 用 WordAdapter.updateBlock(id, text) 改文档模型，然后 renderer.render(model)
        return true;   // 返回 true 表示"我接住了"，IDE 不再动 docx
    }
    @Override public JComponent getComponent() { return this; }   // 或外层容器
}
```

启动时注册一次：

```java
ServiceRegistry.get().register(WordViewService.class, wordEditor);
```

**要注意的一点**：`insertSectionText` 必须修改**内存里的 `WordDocumentModel`** 并触发重绘，**不要**在方法里重新从磁盘 `open()`——否则用户当前滚动位置和未保存修改会丢。写完由用户点保存（或你在方法末尾 `save()`）。

### C（项目资源与布局）—— 需要改 2 个类

```java
public class ProjectTree implements ProjectExplorerService {
    @Override public void openProject(Path root) { projects.openProject(root); refreshTree(root); }
    @Override public Path getProjectRoot() { return projects.getRoot(); }
    @Override public Path getSelectedPath() { /* 当前选中节点 */ }
    @Override public void refresh() { refreshTree(projects.getRoot()); }
    @Override public void revealFile(Path file) { /* 展开并选中 */ }
    @Override public void addSelectionListener(Consumer<Path> l) { listeners.add(l); }
    @Override public void removeSelectionListener(Consumer<Path> l) { listeners.remove(l); }
    @Override public JComponent getComponent() { return this; }
}
```

```java
public class WorkspaceManager implements LayoutService {   // 可选，但建议做
    @Override public void setProjectViewVisible(boolean v) { ... }
    @Override public boolean isProjectViewVisible() { ... }
    @Override public void setToolWindowVisible(boolean v) { ... }
    @Override public boolean isToolWindowVisible() { ... }
    @Override public void setSidebarVisible(boolean v) { ... }
    @Override public boolean isSidebarVisible() { ... }
    @Override public void setDividerPositions(int projectWidth, int toolWindowHeight) { ... }
}
```

**方向很重要**：资源管理器选中文件后**不要自己 new 编辑器**，而是回调 `selectionListener`，由 IDE 的 `MainFrame.openFile(path)` 统一打开。否则会出现"两套标签页"。

### D（编译运行与终端）—— 需要改 2 个类

```java
public class JavaRunService implements RunDebugService {
    @Override public void run(RunConfiguration c) {
        boolean ok = compiler.compile(c.sources, c.outputDir);
        if (!ok) return;
        // 起进程：java -cp outputDir mainClass
    }
    @Override public void debug(RunConfiguration c) { /* JDWP，见下 */ }
    @Override public void stop() { if (process != null) process.destroy(); }
    @Override public State getState() {
        if (process == null) return State.IDLE;
        return process.isAlive() ? State.RUNNING : State.IDLE;
    }
    @Override public boolean supportsDebug() { return true; }  // 不支持就返回 false
}
```

```java
public class Terminal implements TerminalService, DebugConsoleService {
    // appendLine / append / clear / getComponent 与现有 appendOutput/appendError 一一对应
    @Override public void runInProject(Path dir, String command) { /* 起 shell 或执行 command */ }
    @Override public void sendText(String text) { /* 写到子进程 stdin */ }
}
```

**调试建议**：`java -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005 -cp <outputDir> <mainClass>`，再用 JDI（`com.sun.jdi`）连上去；`supportsDebug()` 先返回 `false` 也能通过编译与演示。

### 谁都不用改的

- `ServiceRegistry / EventBus / IdeServices / ProjectConfig`（A 提供，已稳定）；
- `AiService`（若 D 想自己接 AI，实现它并注册即可，A 的 `ReportService` 会自动优先用它）。

---

## 五、启动时的注册顺序（整合时最容易踩的坑）

```java
// 在你的 main / 初始化里，按"先基础后界面"的顺序
ServiceRegistry.get().register(ProjectExplorerService.class, projectTree);
ServiceRegistry.get().register(LayoutService.class, workspaceManager);
ServiceRegistry.get().register(TerminalService.class, terminal);
ServiceRegistry.get().register(DebugConsoleService.class, terminal);
ServiceRegistry.get().register(RunDebugService.class, javaRunService);
ServiceRegistry.get().register(WordViewService.class, wordEditor);
```

- **必须在新主窗口 `setVisible(true)` 之前或之后立刻注册**：`MainFrame` 在构造时就注册了自己的 `LayoutService` 兜底实现，C 模块的注册会**覆盖**它（后注册者生效），这是有意设计的；
- 如果先注册 C 的 `LayoutService`、再构造 `MainFrame`，会被 IDE 的兜底实现覆盖——所以**建议全部模块在 `MainFrame` 创建之后统一注册**；
- 注册后 `ToolWindowPanel` / `SidebarPanel` 会通过监听器自动替换占位面板，**不需要手动 setComponent**。

---

## 六、联调检查表

| 检查项 | 期望 |
|---|---|
| 双击项目树 `.java` | 右侧编辑器新标签打开（不是新窗口） |
| `Ctrl+\`` | 底部切到"终端"页签，且是 D 的实现（不是占位面板） |
| `Shift+F10` | 先编译，再运行，输出出现在"调试控制台" |
| `Ctrl+F2` | 进程被终止，状态回到 IDLE |
| `Alt+1 / Alt+4 / Alt+9` | 布局变化来自 C 的 `WorkspaceManager` |
| 右侧"实验报告"→ 写入 Word | 文字出现在 B 的编辑器里，且 B 处于 modified 状态 |
| 断开 B 模块（不注册） | 自动退回直接改 docx，仍能生成报告 |

---

## 七、接口变更记录（本次整合）

| 接口 | 变更 | 兼容性 |
|---|---|---|
| `LayoutService` | **新增** | 纯新增，不影响任何人 |
| `RunDebugService.RunConfiguration` | 新增 `sources`、`outputDir` 字段与 7 参构造器 | 保留原 5 参构造器，旧代码可编译 |
| `RunDebugService` | 新增 4 个 `default` 方法 | 二进制/源码兼容 |
| `WordViewService` | 新增 3 个 `default` 方法 | 二进制/源码兼容 |
| `ReportService` | 新增 `writeToWordPreferView` | 纯新增 |

> 原则：**只加不改**。凡是会影响别人编译的，一律用 `default` 方法或重载构造器兜住。
