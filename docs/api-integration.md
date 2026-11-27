# 模块对接说明（给负责其他板块的同学）

本工程只负责 **Java 编辑器本身**。终端、调试控制台、资源管理器、运行与调试、Markdown 编辑器、Word 编辑器、AI 服务都以**接口**形式预留，实现后注册即可自动上屏，**不需要改编辑器任何代码**。

---

## 0. 一分钟接入

```java
import com.xiaobai.ide.core.ServiceRegistry;

public final class MyTerminalModule {
    public static void install() {
        ServiceRegistry.get().register(TerminalService.class, new MyTerminalService());
    }
}
```

在你的模块初始化时调用一次 `install()` 即可。IDE 会通过 `ServiceRegistry.addRegistrationListener(...)` 感知到注册事件，把占位面板替换成 `getComponent()` 返回的组件。

**契约三条（务必遵守）**

1. `getComponent()` 必须返回**同一个实例**，宿主会反复调用它来放/换面板；
2. 回调可能来自非 EDT 线程，实现需自行 `SwingUtilities.invokeLater`；
3. 不要在 `getComponent()` 里做耗时初始化（窗口一打开就会调用）。

---

## 1. 终端 `TerminalService`

```java
void show(); void hide(); boolean isVisible();
void runInProject(Path workingDir, String command);   // command 为 null 表示只开终端
void sendText(String text); void clear();
JComponent getComponent();
```

- IDE 入口：`Ctrl+\`` / `Alt+F12` / 菜单「运行 → 打开终端」/ 底部「终端」页签；
- 未接入时显示占位面板并说明接口名。

**建议实现**：`JTextArea` + `ProcessBuilder`，或 JNA/pty4j（如果有网）。

---

## 2. 调试控制台 `DebugConsoleService`

```java
enum Level { INFO, WARN, ERROR, DEBUG, STDIN }
void show(); void hide(); boolean isVisible();
void appendLine(String text, Level level);
void append(String text, Level level);
void clear();
JComponent getComponent();
```

- IDE 入口：菜单「运行 → 打开调试控制台」/ 底部「调试控制台」页签；
- 运行/调试模块可以直接 `appendLine` 把程序输出打进来。

---

## 3. 资源管理器 `ProjectExplorerService`

```java
void openProject(Path root);
Path getProjectRoot();
Path getSelectedPath();
void refresh();
void revealFile(Path file);
void addSelectionListener(Consumer<Path> listener);
void removeSelectionListener(Consumer<Path> listener);
JComponent getComponent();
```

- 未接入时 IDE 用内置的轻量文件树（`ui/ProjectView`）兜底，双击 `.java` 打开；
- 接入后左侧工具窗口换成你的组件，双击事件请通过 `SelectionListener` 回调，IDE 负责 `openFile`。

---

## 4. 运行与调试 `RunDebugService`

```java
enum State { IDLE, RUNNING, DEBUGGING }

final class RunConfiguration {
    Path projectRoot; Path file; String mainClass;
    Path workingDirectory; String programArguments;
}

void run(RunConfiguration c);
void debug(RunConfiguration c);
void stop();
State getState();
void addStateListener(Consumer<State> l);
List<String> listMainClasses(Path projectRoot);
```

- IDE 入口：`Shift+F10` 运行 / `Shift+F9` 调试 / `Ctrl+F2` 停止 / 工具栏三个按钮；
- IDE 已经帮你做的事：保存当前文件、推断 `mainClass`、准备 `RunConfiguration`、切到控制台页签；
- 你只需要：编译（`javac` / `JavaCompiler` API）、起进程、把 stdout/stderr 转给 `DebugConsoleService`。

**调试建议**：`java -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005`，然后用 JDI（`com.sun.jdi`）连上去。

---

## 5. Markdown 编辑器 `MarkdownViewService`

```java
void setDocument(Path markdownFile);
Path getDocument();
void updateContent(String markdown);   // IDE 推送，不应触发"用户修改"
String getContent();
void revealQuestion(int questionNumber);
void setDirty(boolean dirty);
JComponent getComponent();
```

- IDE 的 `MarkdownSyncService` 每次同步后会把最新的 Markdown 文本推给你；
- 未接入时右侧显示内置预览（`ui/MarkdownPreview`，支持标题/引用/图片）；
- 图片路径形如 `assets/q3-251127-011230.png`，相对于项目根，渲染时请自行拼绝对路径。

---

## 6. Word 编辑器 `WordViewService`

```java
void setDocument(Path docxFile);
Path getDocument();
void reload();
void revealSection(String sectionLabel);
boolean insertSectionText(String sectionLabel, String text);
JComponent getComponent();
```

- IDE 生成报告后会调用 `setDocument(output)` + `reload()`；
- 若你的编辑器能自己排版，可实现 `insertSectionText` 把文字直接写进栏目；
- 不能实现时 IDE 会退回内置的 `WordReportWriter`（直接改 docx），功能不受影响。

---

## 7. AI 服务 `AiService`

```java
String complete(Request request) throws AiException;
String name();

final class Request { String systemPrompt; String userPrompt; double temperature; int maxTokens; }
```

- 已内置 `HttpAiService`（OpenAI 兼容，兼容 DeepSeek/通义/Kimi/vLLM/Ollama）与 `OfflineAiService`；
- 想换后端：实现接口并注册，`ReportService.resolveAi()` 会优先使用注册实现。

配置（`~/.xiaobai-ide/settings.properties`）：

```properties
ai.provider=http
ai.baseUrl=https://api.deepseek.com/v1
ai.model=deepseek-chat
ai.apiKey=sk-xxxx
ai.timeoutSeconds=60
```

**注意**：`apiKey` 只存在本机用户目录，不进仓库。

---

## 8. 数据流一句话总结

```
你的模块 ──register──> ServiceRegistry <──find── IdeServices <── MainFrame/ToolWindow/Sidebar
                              ▲
                              └── addRegistrationListener：占位面板自动替换
```

---

## 9. 联调自检建议

1. 先只注册 `TerminalService`，确认底部页签出现你的 `JComponent`；
2. 再验证 `show()` 会被 `Ctrl+\`` 调到；
3. 最后跑 `build.bat -Test`，确认 66 项自检仍然全绿（说明没有破坏编辑器核心）。
