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
---

## 9. 第二轮迭代：把"能跑"打磨成"能演示"

第一版功能齐全但体验粗糙，第二轮针对真实使用反馈做了 8 项修复。这一节按"问题 → 根因 → 设计"记录，答辩时可以直接讲"我们是怎么定位 bug 的"。

### 9.1 快捷键全部失效

- **现象**：菜单能点，但 `Ctrl+C`、`Ctrl+F`、`Ctrl+/` 全无反应。
- **根因**：`KeymapManager` 写好了却**从未被调用**，动作表里的键位没有装进组件的 `InputMap`。
- **修复**：`JavaEditor` 构造时 `KeymapManager.bind(this)`，把 `ActionRegistry` 中所有带键位的动作一次性绑定。
- **设计点**：动作表是唯一数据源（命令模式），菜单、工具栏、快捷键、`Ctrl+Shift+A` 共用，因此"绑定一次"就能全部生效。

### 9.2 连复制粘贴都失效

- **现象**：`Ctrl+C` / `Ctrl+V` 完全无作用。
- **根因**：为了支持"粘贴图片到 Question 小节"，给编辑器装了自定义 `TransferHandler`。而 `JTextComponent.copy()` 内部走 `getTransferHandler().exportToClipboard(...)`，自定义实现的 `createTransferable()` 返回 `null`，把**文本剪贴板**一起废掉了。
- **修复**：删除自定义 `TransferHandler`，改为覆写 `paste()`：先探测剪贴板里有没有图片，有则交给 `ImagePasteHook`，否则 `super.paste()`。
- **设计点**：**扩展点不应该改变原有语义**。正确做法是"在默认行为前后加钩子"，而不是"替换默认行为"。

### 9.3 分隔条拖不动、拖动卡顿

- **现象**：左右拖动分栏几乎没反应，偶尔卡住。
- **根因**有两个：
  1. `JavaEditor.getPreferredSize()` 返回 `super.getPreferredSize()`，对长文件会得到几千像素的首选宽度，`JSplitPane` 每次布局都按它重算；
  2. 三个 `JSplitPane` 都用了 `setContinuousLayout(false)`（默认），拖动时只画一条线，松手才重排，观感像"拖不动"；且分隔条只有 5px，很难抓住。
- **修复**：编辑器首选尺寸固定为 560×320（并给出 80×40 的最小尺寸）；三个 split 统一 `setContinuousLayout(true)`、`setDividerSize(9)`；`Theme` 里也把 `SplitPane.dividerSize` 调到 9。
- **设计点**：`getPreferredSize()` 是"建议尺寸"而不是"内容尺寸"，容器型组件必须给稳定值，否则布局会抖。

### 9.4 QQQ 有时不触发

- **现象**：在注释里、粘贴 `QQQ`、或在某些位置输入时不展开。
- **根因**：早期实现有三条过严的守卫——① 只接受"一次插入 1 个字符"；② 已在块注释内就不展开；③ 依赖 `caret` 作为插入点。
- **修复**：
  - 接受任意长度的插入（粘贴 `QQQ` 也展开）；
  - 只保留一条守卫：**字符串/字符字面量里不展开**（那里 `QQQ` 是数据）；
  - 用"插入事件的区间末尾"定位，并在其前后各试 1~3 个字符（`findMarkerStart`），不再信任单一偏移。
- **设计点**：输入法、粘贴、程序化插入都会让 `caret` 与插入点不一致；**用事件数据而不是全局状态**定位更可靠。

### 9.5 QQQ 内容不出现在右侧栏

- **现象**：敲完 `QQQ` 并输入题号，右侧"实验文档"仍是空的。
- **根因**两个：
  1. `SourceProvider` 只收集**已保存到磁盘**的文件，`Ctrl+N` 新建的未命名缓冲区被跳过；
  2. 同步靠 450ms 防抖，用户不继续输入就不会触发。
- **修复**：未命名缓冲区也参与同步（`Snapshot(null, text, true)`，解析器支持 `file == null`）；展开后直接 `syncNow()`；防抖从 450ms 降到 200ms。

### 9.6 图标是手绘的，形状不对

- **修复**：改为**内嵌 Ant Design 官方图标数据**。`tools/` 里没有引入 npm，而是把 `@ant-design/icons-svg`（MIT）的 `outlined` 系列导出成 `AntIcons.DATA`（名称 + viewBox + path），再用自写的 `SvgPath` 解析成 `Path2D` 渲染。
- **技术点**：SVG 的 `A`（椭圆弧）指令 Java2D 没有对应 API，按 W3C 规范把端点参数转成中心参数，再用 `Arc2D` 的扁平化近似（每 90° 一段三次贝塞尔）。
- **收益**：形状与 ant.design 完全一致、矢量缩放清晰、零运行时依赖；深色主题下按 HSB 提高亮度，保证对比度。

### 9.7 深浅主题只切了代码区

- **现象**：切换主题后菜单、工具栏、标签页、侧栏仍是浅色。
- **根因**三层：
  1. `Theme.refreshTree` 里写成 `if (root instanceof JComponent) updateComponentTreeUI(root)`，而 `JFrame` **不是** `JComponent`，整窗 UI 委托从未刷新；
  2. Windows 的 System L&F 会用自己的渐变绘制菜单栏、标签页、滚动条、按钮，**忽略 `UIManager` 配色**；
  3. 侧栏是在主题初始化**之后**才创建的，没收到 `applyTheme` 回调。
- **修复**：
  - `refreshTree` 改用 `SwingUtilities.updateComponentTreeUI(Component)`；
  - 新增 `Themed` 接口 + 组件树遍历，自绘面板逐个回调；
  - 新增 `FlatTabbedPaneUI`、`FlatScrollBarUI`（自绘标签与滚动条），菜单栏换 `BasicMenuBarUI`，按钮换 `BasicButtonUI`；
  - 动态创建的侧栏在 `openProject` 后补一次 `Theme.refreshTree(sidebar, ...)`。
- **设计点**：**主题是一个横切关注点**，靠"每个组件自己读颜色"不可维护；这里用"UIManager 提供默认值 + Themed 提供覆盖"两级机制。

### 9.8 语法高亮不如 IDEA 丰富

- **修复**：在词法分析后加一层**语义着色**（`classifyIdentifiers`），用局部上下文把标识符细分为类名/方法/字段/常量：
  - `class X`、`new X`、`extends X` → 类名；
  - `foo(`、`.foo(` → 方法；
  - `.foo` → 字段；
  - `MAX_SIZE` → 常量（斜体）。
- **配色**照 IDEA Light / Darcula 默认值：方法 `#00627A` / `#FFC66D`，字段与常量 `#871094` / `#9876AA`，类名 `#000000` / `#A9B7C6`。
- **取舍**：真正的 IDEA 靠 PSI + 索引做类型解析；这里用上下文近似，覆盖课程代码 90% 的场景，成本只有一个 O(n) 遍历。

### 9.9 工程化：把验证工具留下来

`tools/` 下保留两个可复用的自检工具（`tools.bat` 调用）：

| 工具 | 作用 |
|---|---|
| `tools/UiSnapshot.java` | 离屏渲染主窗口，输出 `build/snapshots/ui-light.png` 与 `ui-dark.png`；不依赖窗口是否在最前，答辩出图稳定 |
| `tools/MagicFlowCheck.java` | 真实往编辑器插入 `QQQ`，断言"展开成注释 + 文档出现小节 + 同步计数 > 0"，覆盖单元测试碰不到的 Swing 事件链 |
### 9.10 第 16 行以下不显示（回归修复）

- **现象**：打开任意较长文件，只显示到第 16 行左右，下面一片空白；状态栏却显示“89 行 / 2182 字符”，说明**数据没丢，是渲染被截断**。
- **排查**：加两个诊断开关（`-Dxb.nohl` 关闭高亮、`-Dxb.nomagicbg` 关闭魔法注释底色），配合 `tools/RenderProbe` 离屏渲染逐项排除——关掉高亮后仍然截断，说明与字符属性无关。
- **根因**：上一轮为了“分隔条不卡顿”，把 `JavaEditor.getPreferredSize()` 固定成 560×320。`JTextPane` 的视图高度直接取自 `getPreferredSize()`，于是文本只排版 320px（约 17 行），**而且滚动条失效**。
- **正确做法**：`JTextPane` 实现了 `Scrollable`，`JScrollPane` 的首选尺寸应来自 `getPreferredScrollableViewportSize()`。改在后者上返回 560×320，文本视图高度仍然跟随内容增长，滚动条恢复正常，分隔条也依旧稳定。
- **教训**：`getPreferredSize()` 是“这个组件想占多大”，对可滚动文本来说必须随内容增长；想只约束“容器建议尺寸”，要改 `getPreferredScrollableViewportSize()`。