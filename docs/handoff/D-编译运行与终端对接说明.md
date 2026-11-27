# 给 D（编译运行与终端）的对接说明

> 目标：让你的 `JavaRunService` 接管 `Shift+F10 / Shift+F9 / Ctrl+F2`，让你的 `Terminal` 接管底部「终端」「调试控制台」两个页签。
>
> 你需要**改 2 个类、注册 3 行**。`JavaCompileService` 完全不用动，它继续被 `JavaRunService` 内部调用。

---

## 1. 你的现状与目标

```
你的现有设计                                  统一后
──────────────────────────────────────────────────────────────────────
JavaRunService.run(sources, outputDir,       →   implements RunDebugService
                mainClass, workDir)              run(RunConfiguration c)
                                                  c.sources / c.outputDir / c.mainClass
                                                  c.workingDirectory ← 你原来的 workDir
JavaRunService.stop()                        →   stop()
JavaRunService.process                        →   getState()（null=IDLE，存活=RUNNING）
Terminal.appendOutput / appendError           →   implements TerminalService
                                                  + DebugConsoleService
Terminal 的 JTextArea                          →   getComponent()
JavaCompileService.compile(...)               →   不动，内部继续调用
```

**关键**：`RunConfiguration` 里已经把你的四个参数一一对应好了，`run()` 里几乎可以原样转发给 `JavaCompileService` + 起进程。

---

## 2. 接口一：`RunDebugService`

```java
package com.xiaobai.ide.api;

public interface RunDebugService {
    void run(RunConfiguration configuration);
    void debug(RunConfiguration configuration);
    void stop();
    State getState();

    // 以下四个有 default，可以不写
    default void addStateListener(Consumer<State> listener) {}
    default void removeStateListener(Consumer<State> listener) {}
    default List<String> listMainClasses(Path projectRoot) { return Collections.emptyList(); }
    default boolean supportsDebug() { return true; }

    enum State { IDLE, RUNNING, DEBUGGING }

    final class RunConfiguration {
        public final Path projectRoot;
        public final Path file;
        public final String mainClass;
        public final Path workingDirectory;   // ← 你的 workDir
        public final String programArguments;
        public final List<Path> sources;      // ← 你的 sources
        public final Path outputDir;          // ← 你的 outputDir
    }
}
```

> **只需要实现 4 个方法**：`run / debug / stop / getState`。这就是当初把它们设成 `default` 的原因——以后我这边加接口方法，你的代码不会编译失败。

### IDE 会在什么时候调用

| 时机 | 调用 | IDE 已经替你做的事 |
|---|---|---|
| `Shift+F10` / 工具栏▶ | `run(c)` | 保存当前文件、收集项目内所有 `.java`、切到「调试控制台」页签并展开底部窗口 |
| `Shift+F9` / 工具栏🐞 | `debug(c)`（若 `supportsDebug()` 为 false 会先提示，不调用） | 同上 |
| `Ctrl+F2` | `stop()` | — |
| 打开项目 | `listMainClasses(root)`（可选） | — |
| 状态变化 | 你回调 `StateListener` | IDE 可刷新按钮可用性 |

### `RunConfiguration` 的字段来源

```java
c.projectRoot        // 项目根
c.file               // 当前编辑器文件（可能为 null）
c.mainClass          // IDE 猜的：文件名去掉 .java，例如 "Main"
c.workingDirectory   // 当前文件所在目录
c.programArguments   // 目前是 ""
c.sources            // 项目内所有 .java（含未保存但已保存到磁盘的）
c.outputDir          // <项目根>/build/classes
```

### 改造代码（直接抄）

```java
package com.xiaobai.run;

import com.xiaobai.ide.api.RunDebugService;

import java.nio.file.Path;
import java.util.List;

public class JavaRunService implements RunDebugService {

    private final JavaCompileService compiler;   // 你已有的
    private final Terminal terminal;             // 你已有的
    private Process process;                     // 你已有的

    public JavaRunService(JavaCompileService compiler, Terminal terminal) {
        this.compiler = compiler;
        this.terminal = terminal;
    }

    @Override
    public void run(RunConfiguration c) {
        // 1) 编译（复用你现有的 JavaCompileService，一行不用改）
        boolean ok = compiler.compile(c.sources, c.outputDir, terminal);
        if (!ok) {
            terminal.appendOutput("编译失败，已停止运行。\n");
            return;
        }

        // 2) 起进程（你原来的逻辑搬进来，参数从 c 取）
        try {
            String javaBin = System.getProperty("java.home")
                    + java.io.File.separator + "bin" + java.io.File.separator + "java";
            ProcessBuilder pb = new ProcessBuilder(
                    javaBin, "-cp", c.outputDir.toString(), c.mainClass);
            pb.directory(c.workingDirectory.toFile());
            pb.redirectErrorStream(true);

            process = pb.start();
            terminal.appendOutput("运行 " + c.mainClass + " ...\n");

            // 3) 把 stdout 转到界面（后台线程）
            new Thread(() -> {
                try (java.io.BufferedReader r = new java.io.BufferedReader(
                        new java.io.InputStreamReader(process.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        terminal.appendOutput(line + "\n");
                    }
                } catch (Exception ignored) {
                }
            }, "run-output").start();

        } catch (Exception e) {
            terminal.appendError("启动失败：" + e.getMessage() + "\n");
            process = null;
        }
    }

    @Override
    public void debug(RunConfiguration c) {
        // 方案 A（最省事）：调试先复用 run()，答辩时说明"调试器为下一步"
        run(c);

        // 方案 B（真正挂 JDWP）：把上面的命令换成
        //   java -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005
        //        -cp <outputDir> <mainClass>
        // 然后用 JDI（com.sun.jdi.Bootstrap / LaunchingConnector）连上去。
    }

    @Override
    public void stop() {
        if (process != null && process.isAlive()) {
            process.destroy();
            // 3 秒后还没退就强杀
            try {
                if (!process.waitFor(3, java.util.concurrent.TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                }
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            terminal.appendOutput("\n[进程已停止]\n");
        }
        process = null;
    }

    @Override
    public State getState() {
        if (process == null) return State.IDLE;
        return process.isAlive() ? State.RUNNING : State.IDLE;
    }

    // 调试没做完时建议先这样，IDE 会提示而不是崩
    @Override
    public boolean supportsDebug() {
        return false;   // 做完 JDWP 再改 true
    }
}
```

### 两个必须注意的点

1. **`getState()` 不要返回 null**，只能是 `IDLE / RUNNING / DEBUGGING` 三者之一；
2. **`run()` 不要阻塞 EDT**。起进程很快，但读输出必须放后台线程（上面的 `new Thread`）。如果你在 `run()` 里同步 `process.waitFor()`，整个 IDE 界面会卡死。

---

## 3. 接口二：`TerminalService` + `DebugConsoleService`

你的 `Terminal` 同时实现这两个接口即可：一个提供"能敲命令的终端"，一个提供"只读的程序输出"。

```java
package com.xiaobai.ide.api;

public interface TerminalService {
    void show();
    void hide();
    boolean isVisible();
    void runInProject(Path workingDir, String command);
    void sendText(String text);
    void clear();
    JComponent getComponent();
}

public interface DebugConsoleService {
    enum Level { INFO, WARN, ERROR, DEBUG, STDIN }
    void show();
    void hide();
    boolean isVisible();
    void appendLine(String text, Level level);
    void append(String text, Level level);
    void clear();
    JComponent getComponent();
}
```

### IDE 会在什么时候调用

| 时机 | 调用 |
|---|---|
| `Ctrl+\``、`Alt+F12`、菜单「运行 → 打开终端」 | `TerminalService.show()` |
| 运行程序前 | IDE 只负责切到「调试控制台」页签；**输出由你在 `run()` 里推给 Terminal** |
| 用户点「清屏」 | `clear()` |

> 说明：IDE 目前**不会**主动调 `runInProject(...)`——因为你的 `JavaRunService` 自己持有 `Terminal`，直接调 `appendOutput` 更短路径。`runInProject` 留给"用户在终端里手动敲 `javac` / `java`"的场景，以及以后 IDE 想"把运行命令显示在终端里"时使用。

### 改造代码

```java
public class Terminal extends JPanel implements TerminalService, DebugConsoleService {

    private final JTextArea outputArea;   // 你已有的
    private final JTextField inputField;  // 你已有的
    private Consumer<String> inputHandler; // 你已有的 onInput

    // ---------------- TerminalService ----------------

    @Override public void show() {
        setVisible(true);
        inputField.requestFocusInWindow();
    }

    @Override public void hide() {
        setVisible(false);
    }

    @Override public boolean isVisible() {
        return super.isVisible();
    }

    @Override
    public void runInProject(Path workingDir, String command) {
        // 没有 command 就只开一个 shell；有就执行一次
        // 例如 Windows: cmd.exe /c start 或直接 ProcessBuilder("cmd.exe","/c",command)
    }

    @Override public void sendText(String text) {
        if (inputHandler != null) inputHandler.accept(text);
    }

    @Override public void clear() {
        outputArea.setText("");
    }

    @Override public JComponent getComponent() {
        return this;          // 必须是同一个实例
    }

    // ---------------- DebugConsoleService ----------------

    @Override public void appendLine(String text, Level level) {
        append(text, level);
        append("\n", level);
    }

    @Override public void append(String text, Level level) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            outputArea.append(text);      // 想按 level 上色可以换成 JTextPane
            outputArea.setCaretPosition(outputArea.getDocument().getLength());
        });
    }
}
```

### 注意

- `append` / `appendLine` **可能被后台线程调用**（你的 `run()` 里的读输出线程），必须 `SwingUtilities.invokeLater`；
- `getComponent()` 返回同一实例，IDE 会把它塞进底部「终端」页签；
- `show()` 只需让组件可见 + 聚焦，**不要**自己去改 IDE 的 `JSplitPane` 高度——那属于 C 模块的 `LayoutService` 职责。

---

## 4. 注册（3 行）

```java
import com.xiaobai.ide.core.ServiceRegistry;

ServiceRegistry.get().register(TerminalService.class, terminal);
ServiceRegistry.get().register(DebugConsoleService.class, terminal);   // 同一个实例注册两次
ServiceRegistry.get().register(RunDebugService.class, javaRunService);
```

### 注册时机

**放在 `MainFrame` 构造之后**：

```java
MainFrame frame = new MainFrame();
frame.setVisible(true);

ServiceRegistry.get().register(TerminalService.class, terminal);
ServiceRegistry.get().register(DebugConsoleService.class, terminal);
ServiceRegistry.get().register(RunDebugService.class, javaRunService);
```

IDE 挂了注册监听器，你注册的瞬间会把底部两个页签的**占位面板替换成你的 Terminal**，不需要你手动 `add` 到任何容器。

---

## 5. `Ctrl+F2` 与"状态"的约定

- IDE 调 `stop()` 后**不会**再调 `getState()` 做判断，所以你必须在 `stop()` 里自己把 `process` 置空；
- 如果你想驱动工具栏按钮变灰，可以保存 listener：

```java
private final java.util.List<Consumer<State>> listeners = new java.util.concurrent.CopyOnWriteArrayList<>();

@Override
public void addStateListener(Consumer<State> listener) { listeners.add(listener); }

@Override
public void removeStateListener(Consumer<State> listener) { listeners.remove(listener); }

private void fireState(State state) {
    for (Consumer<State> l : listeners) l.accept(state);
}
```

然后在进程启动 / 结束时各调一次 `fireState(...)`。不实现也完全能跑。

---

## 6. 自测清单

| # | 操作 | 期望 |
|---|---|---|
| 1 | 启动 IDE | 底部「终端」「调试控制台」显示**你的** Terminal，不是占位面板 |
| 2 | `Ctrl+\`` | 底部展开并切到终端，光标在输入框 |
| 3 | 打开 `Main.java`，按 `Shift+F10` | 先编译（错误显示在终端），成功后打印 `Hello, Xiao_Bai_coding!` |
| 4 | 程序里写个 `Scanner` 读输入，运行时敲一行回车 | 程序收到输入（`sendText` 或你直接写 stdin） |
| 5 | 按 `Ctrl+F2` | 进程终止；再次 `Shift+F10` 能重新跑（说明 `process` 已置空） |
| 6 | 编译一段有语法错误的代码 | 错误信息出现在终端，且**没有**弹 IDE 异常 |
| 7 | 运行一个死循环程序，再按 `Ctrl+F2` | 界面不卡死，进程被终止 |

第 7 条最重要：说明 `run()` 没阻塞 EDT。

---

## 7. 常见坑

| 现象 | 原因 | 解决 |
|---|---|---|
| 点运行后 IDE 卡死 | 在 `run()` 里同步 `waitFor()` 或同步读流 | 读流放后台线程 |
| 输出一行一行地"跳"出来很慢 | 每次 `append` 都 `setText` 全量重设 | 用 `outputArea.append(...)` |
| `Ctrl+F2` 后仍显示"运行中" | `stop()` 没把 `process` 置 null | 见上面 `stop()` 实现 |
| 底部还是占位面板 | 注册早于 `MainFrame` 构造 | 放到 `setVisible(true)` 之后 |
| `getState()` 抛 NPE | 返回了 null | 只返回三个枚举值 |
| `Shift+F9` 直接报错 | `supportsDebug()` 返回 true 但 `debug()` 没实现 | 先 `return false` |
| 中文输出乱码 | 没用 UTF-8 读流 | `new InputStreamReader(in, "UTF-8")` |

---

## 8. 最小可交付版本（时间不够时）

只做三件事就能跑通演示：

1. `JavaRunService implements RunDebugService`，`run()` 里编译 + `ProcessBuilder` + 后台读流；
2. `debug()` 直接 `run(c)`，`supportsDebug()` 返回 `false`；
3. `Terminal implements TerminalService, DebugConsoleService`，`getComponent()` 返回自己。

`LayoutService` 不用管（C 负责），`runInProject` 可以先空实现。

---

## 9. 参考资料

- 接口源码：`src/main/java/com/xiaobai/ide/api/RunDebugService.java`、`TerminalService.java`、`DebugConsoleService.java`
- IDE 侧接线：`src/main/java/com/xiaobai/ide/ui/MainFrame.java` 的 `runCurrent()` / `stopRun()` / `showTerminal()`
- 整合 UML：`docs/uml/integrated/01-interface-contract.puml`、`03-integration-sequence.puml`（链路②）
- 全组说明：`docs/uml/integrated/README.md`
