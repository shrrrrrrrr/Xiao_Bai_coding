# Xiao_Bai_coding 设计说明（面向对象设计思路）

> 本文用于答辩讲解：为什么这样分层、每个模式解决什么问题、哪些地方体现了课程里的封装/继承/多态/接口/集合/异常/IO/泛型/并发。

---

## 1. 一句话定位

用**纯 Java + Swing、零第三方依赖**实现一个"能真正用来写 Java 作业"的 IDE 编辑器内核，并在其上叠加两个课程场景专属能力：

1. **QQQ 魔法注释**：在代码里写实验文档，自动生成 Markdown（按 `## Question N` 排序，图片进 `assets/`）；
2. **SSS / TTT 魔法注释**：把实验要点交给 AI，自动填进 Word 实验报告模板的两个栏目，字体字号与正文一致。

终端、调试控制台、资源管理器、运行与调试、Markdown/Word 编辑器由其他同学实现，本工程只提供**接口 + 占位实现 + 自动替换机制**。

---

## 2. 分层与依赖方向

```
app（启动、示例工程）
  └─ ui（窗口、菜单、对话框、面板）
       ├─ editor（编辑器核心：词法、高亮、命令、补全）
       ├─ magic（QQQ/SSS/TTT → Markdown）
       ├─ report（SSS/TTT → AI → Word）
       └─ core（事件、注册表、配置、工具）
api（对外契约，只依赖 core + Swing）
docx（Word 读写，只依赖 core）
```

规则只有一条：**依赖只能指向更稳定的一侧**。

- `editor` 不知道 `report` 的存在；
- `magic` 通过 `JavaEditor.TypingHook` 反向挂到编辑器上，而不是让编辑器 `import magic`；
- `report` 只认识 `AiService` 接口，不认识 HTTP 或离线算法；
- `ui` 是唯一"知道所有人"的模块，承担装配职责（组合根）。

这样做的直接收益：**每层都能单独编译、单独自测**。`SelfCheck` 里 66 项断言全部不启动窗口，就验证了从词法到 docx 的完整链路。

---

## 3. 关键设计决策（答辩重点）

### 3.1 为什么不用 RSyntaxTextArea / POI / Jackson？

课程要求"一个 jar 双击就能跑"，评委机器不一定有网。引入任何一个第三方库，都会把"能否运行"变成"能否下载依赖"。因此：

| 常见做法 | 本项目的做法 | 代价与收益 |
|---|---|---|
| RSyntaxTextArea | 自写 `JavaLexer` + `SyntaxHighlighter`（`StyledDocument` 字符属性） | 代码量增加，但对词法、着色、撤销完全可控，答辩可讲透 |
| Apache POI | 自写 `DocxTemplate`：zip + 字符串级修补 `document.xml` | 只支持"按标签填单元格"，但模板其余 XML 逐字节保留，排版零损 |
| Jackson/Gson | 自写 `Json`（递归下降解析 + 序列化） | 约 300 行，够用且可讲"递归下降" |

### 3.2 服务注册表 + 接口：把"多人在一个软件里干活"变成可编译的契约

`ServiceRegistry` 是 `Map<Class<?>, Object>`，其它同学这样接入：

```java
ServiceRegistry.get().register(TerminalService.class, new MyTerminal());
```

`IdeServices` 做门面，`find(TerminalService.class)` 返回 `Optional`。**关键点：拿不到实现不是异常，而是降级。**

- `ToolWindowPanel` 先放 `PlaceholderPanel`（写明接口全名和接入代码）；
- `ServiceRegistry.addRegistrationListener(...)` 在对方注册的瞬间把占位替换成真实组件。

这就是"先定接口、后接实现"落到代码上的样子：**接口未实现时程序仍然可运行、可演示、可提交**。

### 3.3 观察者模式：一次编辑，多处响应

`EventBus` + 事件类（`DocumentChangedEvent`、`FileSavedEvent`、`CaretMovedEvent`、`MagicBlocksChangedEvent`、`StatusMessageEvent`）。

- 编辑器只负责"我变了"，不关心谁在听；
- 状态栏听光标事件、Markdown 同步器听文档事件、日志面板听所有事件。

新增一个"听文档变化"的功能，**不需要改编辑器一行代码**（开闭原则）。

### 3.4 命令模式：一份动作定义，四处复用

`IdeAction`（id / 标题 / 分组 / 键位 / 执行体 / 是否可用）+ `ActionRegistry`。

菜单、工具栏、快捷键绑定、`Ctrl+Shift+A` 动作搜索，全部读同一份数据。

这解决了 GUI 项目最常见的腐化：菜单里有的功能快捷键没绑、工具栏按钮和菜单行为不一致。**动作即数据**之后，`Dialogs.shortcuts()` 能直接把全部键位打印成一张表。

### 3.5 钩子（回调接口）解耦：编辑器不该认识业务

```java
public interface TypingHook { void afterInsert(JavaEditor editor, int offset, String insertedText); }
public interface ImagePasteHook { boolean onImagePasted(JavaEditor editor, Image image); }
```

`JavaEditor` 只管"有人往文档里插了字/有人粘贴了图片"，具体是不是 QQQ、要不要展开，由 `magic` 包决定。`ui` 在装配阶段注入：

```java
JavaEditor.setTypingHook(new MagicTrigger(syncService));
```

好处：编辑器核心可被单独替换/单独测试；将来加"输入 `###` 自动生成 Javadoc"，只需再实现一个 hook。

### 3.6 模板方法 + 策略：AI 接入的两种实现

`AiService` 只有一个方法 `String complete(Request)`。

- `HttpAiService`：OpenAI 兼容 `/chat/completions`，用 `HttpURLConnection`，兼容 DeepSeek/通义/Kimi/vLLM/Ollama；
- `OfflineAiService`：**只重组学生自己写的文字**，不编造技术细节。

`ReportService.resolveAi()` 的优先级：**别的模块注册的实现 > 设置里的 http > 离线**。断网也能完整演示"注释 → 报告"闭环，这是可靠性设计，也是答辩兜底。

### 3.7 组合 + 有序集合：题号排序不靠排序算法

需求是"按 Question 后面的数字排序"。实现上没有写 `Collections.sort`，而是把 `TreeMap<Integer, Section>` 作为 `LabDocument` 的成员——**结构本身就是有序的**，插入即有序，天然幂等。

这正是课程里"选择合适的集合类型比事后排序更好"的实例。

### 3.8 撤销合并：一次操作一次回退

键入 `QQQ` 会触发"删 3 个字符 + 插一整段注释"，如果直接用 `UndoManager`，用户要按 4 次 Ctrl+Z。

`GroupingUndoManager` 扩展了 Swing 的 `UndoManager`：`beginCompound()` 之后的编辑全部塞进一个 `CompoundEdit`，`endCompound()` 才真正入栈。自动补括号、智能回车、补全插入同样走这条路。

### 3.9 幂等与副作用控制：同步器怎么避免"自己吵自己"

`MarkdownSyncService` 的三个约束：

1. **防抖**：450ms 内的连续按键合并成一次同步；
2. **写入前比对**：内容没变就不写盘（`writeIfChanged`），避免文件系统抖动和编辑器反复刷新；
3. **抬头以文档为准、正文以注释为准**：`LabDocument.parseTemplate()` 只读标题/班级/学号/姓名/小节编号，丢弃正文——否则"解析已有文档 + 再从注释生成"会把正文写两遍。

> 第 3 条是自检发现的真实 bug：`重复同步结果稳定` 用例一开始是失败的。修法就是新增 `parseTemplate`。

### 3.10 文档格式保持：为什么用字符串修补而不是 DOM

`DocxTemplate` 读取 `word/document.xml` 后**不做 DOM 反序列化**，而是：

1. 用 `indexOf` 找到 `<w:tbl>` → `<w:tr>` → `<w:tc>` 的精确区间；
2. 只重建目标单元格里的 `<w:p>`（保留 `<w:tcPr>` 的列宽与合并属性）；
3. 其余字节原样写回 zip。

原因：DOM 往返会丢命名空间声明（模板里 `mc:Ignorable="w14 w15 wp14"` 依赖这些前缀），Word 可能报"内容损坏"。字符串修补虽然"土"，但**排版零风险**。

新段落不带 `pStyle`，直接继承文档默认正文样式——所以"字体字号与正文一致"是**继承**出来的，而不是把字号写死。

---

## 4. 类之间的关系（对应 UML 文件）

| 关系 | 例子 | 说明 |
|---|---|---|
| 继承 | `JavaEditor extends JTextPane` | 复用 Swing 文本组件能力 |
| 实现 | `MagicTrigger implements JavaEditor.TypingHook` | 回调解耦 |
| 实现 | `HttpAiService / OfflineAiService implements AiService` | 同一契约两种策略 |
| 组合 | `LabDocument ◆— Section` | 整体与部分同生共死 |
| 聚合 | `EditorTabs ◇— JavaEditor` | 标签页管理多个编辑器 |
| 依赖 | `MainFrame ⇢ Dialogs / IdeActions` | 只在使用时引用 |
| 门面 | `IdeServices` | 收敛服务查找 |
| 观察者 | `EventBus` | 一对多通知 |
| 命令 | `IdeAction` | 把操作变成对象 |

UML 源文件在 `docs/uml/`，全部为 PlantUML 文本，可直接在 IDEA 插件或 VS Code 里渲染：

- `01-class-editor.puml` 编辑器子系统类图
- `02-class-magic.puml` 魔法注释与 Markdown 类图
- `03-class-report.puml` 报告与 docx 类图
- `04-class-services.puml` 对外接口与注册表类图
- `05-sequence-qqq.puml` QQQ 全链路时序图
- `06-sequence-report.puml` AI 写报告时序图
- `07-component.puml` 组件图（模块边界）
- `08-state-editor.puml` 编辑器状态图

---

## 5. 数据结构与算法要点

| 位置 | 用的东西 | 为什么 |
|---|---|---|
| 词法分析 | 状态机 + `Character.isJavaIdentifierStart` | O(n) 单遍扫描，不需要正则回溯 |
| 语法高亮 | `SimpleAttributeSet` 复用 + 70ms 防抖 | 避免每按键重建属性对象 |
| 括号匹配 | 双向扫描 + 跳过注释/字符串 token 区间 | 注释里的半个括号不会误配对 |
| 补全过滤 | `matchScore`（精确 > 前缀 > 包含）+ 稳定排序 | 输入 `Str` 时 `String` 排第一 |
| 缩进处理 | `visualColumn` 按 tabSize 展开 | Tab 与空格混用时列号仍然正确 |
| 文档模型 | `TreeMap` + `TreeSet` | 题号天然有序、去重 |
| 文件缓存 | `(lastModified, size)` 命中判断 | 避免每次同步重读全部源码 |
| JSON | 递归下降 | 无依赖、可读、可讲 |
| docx | zip 条目级替换 | 保住命名空间与样式 |

---

## 6. 异常与边界处理（老师常问）

- **编码**：中文 Windows 默认 GBK，所有文本 I/O 显式 `StandardCharsets.UTF_8`，读入时去 BOM；
- **文件不存在/不可写**：`Log.error` + 状态栏提示 + 对话框，不抛到 EDT 上导致白屏；
- **AI 失败**：捕获 `AiException`，在面板上显示原因，已有文字不丢；
- **模板缺行**：`setRowContentByLabel` 返回 `false` 并汇总到 `Result.warnings`，而不是静默失败；
- **未接入模块**：`Optional` 降级 + 占位面板；
- **撤销栈**：`CompoundEdit` 确保不会出现"删了没插回去"的中间态；
- **线程**：Swing 组件只在 EDT 修改；`EventBus.publish` 自动切 EDT；AI 调用在 `SwingWorker` 后台线程。

---

## 7. 可扩展点（答辩时展示"留了口子"）

| 想加的功能 | 要改哪里 |
|---|---|
| 新的补全来源 | 实现 `CompletionProvider` 并 `CompletionEngine.addProvider` |
| 新的魔法注释（如 `JJJ` 生成 Javadoc） | `MagicMarkers` 加常量 + `MagicParser` 加分支 + `MagicTrigger` 加映射 |
| 换 AI 后端 | 实现 `AiService` 并注册，或改 `ai.*` 配置 |
| 换 Word 模板 | 改 `.xiaobai/lab.properties` 的 `report.template`，代码无需改动 |
| 接入终端/调试/资源管理器 | 实现对应接口并 `ServiceRegistry.register` |
| 新的主题 | `EditorTheme` 增加一个常量 |

---

## 8. 已知取舍

- **不做**完整 PSI/类型推断，补全基于关键字 + 文件内标识符 + 模板，属于"够用的 20%"；
- **不做**代码折叠与 Git 集成，这两块工作量大、演示价值低于魔法注释；
- **Markdown 正文以 Java 注释为唯一来源**，在 Markdown 编辑器里手改的正文会在下次同步时被覆盖（抬头不受影响）；
- `DocxTemplate` 按"标签在行首单元格、无嵌套表格"的假设工作，换模板时需要满足这一前提。
