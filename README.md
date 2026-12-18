# Xiao_Bai_coding

> 面向对象程序设计（Java）课程大作业 —— 用纯 Java + Swing 实现的 **Java IDE 编辑器内核**，
> 附带两个课程场景专属能力：**QQQ 魔法注释写实验文档**、**SSS/TTT 一键生成 Word 实验报告**。

零第三方依赖 · 一个 jar 双击即用 · JDK 8 及以上 · 66 项自检全绿

---

## 1. 三十秒上手

```bat
build.bat -Test           :: 编译 + 打包 + 跑自检（66 项）
run.bat                   :: 启动 IDE（首次自动创建示例工程）
tools.bat snapshot        :: 生成浅色界面快照 build\snapshots\ui-light.png
tools.bat snapshot dark   :: 生成深色界面快照
tools.bat magic           :: 端到端验证“敲 QQQ → 文档出现小节”
```

或者直接：

```bat
java -jar build\dist\XiaoBaiCoding.jar
java -jar build\dist\XiaoBaiCoding.jar D:\我的项目     :: 打开指定项目
```

启动后默认打开 `~/XiaoBaiProjects/Lab02`，里面有带注释示例的 `src/lab02/Main.java`。

> 界面配图可以直接用 `tools.bat snapshot` / `tools.bat snapshot dark` 生成，
> 分别对应浅色与深色两套主题（见 `build/snapshots/`）。

---
## 2. 三个立刻能试的功能

### ① 敲 `QQQ` —— 在代码里写实验文档

在任意位置键入三个大写字母 `QQQ`，编辑器自动展开成：

```java
/*
## Question 
*/
```

光标停在 `Question ` 后面，直接输题号 `3`，然后写正文（支持任意 Markdown，包括图片）。
右侧「实验文档」页签会实时出现 `## Question 3` 小节。

- **先写 Q3 再写 Q1 也没关系**：文档始终按题号升序排列（`TreeMap` 的功劳）。
- **图片**：把截图复制到剪贴板，光标放在 Question 注释里按 `Ctrl+V`，图片自动存进 `assets/` 并写入 `![](assets/q3-xxxx.png)`。
- 一次 `Ctrl+Z` 能整体撤销这次展开。

### ② 敲 `SSS` / `TTT` —— 记录报告要点

```java
/*
重点难点及解决方案：
*/
```

```java
/*
心得：
*/
```

写完后，右侧「实验报告」→ 点 **提取要点** → **AI 总结** → **写入 Word 报告**，
文字会填进模板的「实验中的重点难点及解决方案」「实验心得及总结」两栏，**字体字号与正文一致**。

### ③ 按 `F1` —— 看全部快捷键

菜单、工具栏、快捷键、`Ctrl+Shift+A` 动作搜索都来自同一份 `ActionRegistry`，不会出现"菜单里有但快捷键没绑"。

---

## 3. 界面

```
┌──────────────────────────────────────────────────────────────┐
│ 菜单栏（文件/编辑/导航/代码/实验文档/运行/视图/帮助）              │
│ 工具栏（新建 打开 保存 | 注释 格式化 | 运行 调试 停止 | 终端 帮助） │
├───────────┬──────────────────────────────────┬───────────────┤
│ 项目视图   │ 编辑器标签页（行号 / 高亮 / 查找栏）│ 实验文档       │
│（资源管理器）│                                  │ 实验报告(AI)   │
├───────────┴──────────────────────────────────┴───────────────┤
│ 终端 / 调试控制台 / 事件日志                                    │
├──────────────────────────────────────────────────────────────┤
│ 状态栏：行:列 · 缩进 · 文件 · Question 数 · AI 服务 · UTF-8      │
└──────────────────────────────────────────────────────────────┘
```

---

## 4. 目录结构

```
Xiao_Bai_coding/
├── build.bat / build.ps1 / run.bat     构建与启动（零依赖）
├── src/main/java/com/xiaobai/ide/
│   ├── app/        启动、示例工程生成
│   ├── ui/         主窗口、菜单、工具栏、状态栏、对话框、面板
│   ├── editor/     编辑器核心：词法、高亮、命令、补全、查找
│   ├── magic/      QQQ/SSS/TTT 解析、Markdown 文档模型与同步、图片资源
│   ├── report/     SSS/TTT 提取、AI 服务、写 Word
│   ├── docx/       docx 读写（zip + XML 字符串级修补）
│   ├── api/        对外 7 个接口（终端/控制台/资源管理器/运行调试/MD/Word/AI）
│   └── core/       事件总线、服务注册表、配置、日志、JSON、动作表
├── src/test/java/  自检程序（66 项，不依赖 JUnit）
├── src/main/resources/templates/report-template.docx
└── docs/
    ├── design.md           面向对象设计思路（答辩主材料）
    ├── api-integration.md  其他模块如何接入（给同学）
    ├── keymap.md           快捷键总表
    └── uml/                PlantUML 源文件（类图/时序图/组件图/状态图）
```

---

## 5. 配置

### 全局（`~/.xiaobai-ide/settings.properties`）

```properties
editor.font.family=Consolas
editor.font.size=15
editor.tab.size=4
editor.theme=light
editor.auto.completion=true
editor.auto.closeBrackets=true
magic.markdown.sync=true
ai.provider=http                      # http | offline
ai.baseUrl=https://api.deepseek.com/v1
ai.model=deepseek-chat
ai.apiKey=sk-xxxx
```

`ai.provider=offline` 或用不出网时，使用**离线启发式**：只重组你自己写的注释文字，不编造内容，演示闭环不断档。

### 项目级（`<项目>/.xiaobai/lab.properties`）

```properties
lab.name=Lab02
doc.title=Lab 02 Assignment
doc.file=Lab02 Assignment.md
doc.assetsDir=assets
report.template=report-template.docx
report.output=Lab02 实验报告.docx
meta.class=252100
meta.studentId=25370000
meta.studentName=BUAAer
```

换实验、换模板只改这个文件，代码不用动。

---

## 6. 分工与接口

| 模块 | 负责人 | 在本工程中的状态 |
|---|---|---|
| Java 编辑器（核心） | 本项目 | ✅ 已实现 |
| 语法高亮 / 补全 / 查找替换 / 快捷键 | 本项目 | ✅ 已实现 |
| QQQ → Markdown / SSS·TTT → Word | 本项目 | ✅ 已实现 |
| 资源管理器 | 其他同学 | 接口 `ProjectExplorerService`，未接入时用内置文件树兜底 |
| 终端 | 其他同学 | 接口 `TerminalService`，未接入时显示占位面板 |
| 调试控制台 | 其他同学 | 接口 `DebugConsoleService` |
| 运行与调试 | 其他同学 | 接口 `RunDebugService` |
| Markdown 编辑器 | 其他同学 | 接口 `MarkdownViewService`，未接入时用内置预览 |
| Word 编辑器 | 其他同学 | 接口 `WordViewService`，写报告走内置 `WordReportWriter` |
| AI 接入 | 可共用 | 接口 `AiService`，已内置 HTTP + 离线两种实现 |

接入方式见 [`docs/api-integration.md`](docs/api-integration.md)。

---

## 7. 质量保证

```bat
build.bat -Test          :: 编译 + 打包 + 跑自检（66 项）
run.bat                  :: 启动 IDE（首次自动创建示例工程）
tools.bat snapshot       :: 生成浅色界面快照 build\snapshots\ui-light.png
tools.bat snapshot dark   :: 生成深色界面快照
tools.bat magic          :: 端到端验证“敲 QQQ → 文档出现小节”
```

自检覆盖（66 项，全部不启动窗口）：

- 词法分析（关键字/字符串/注释/数字/魔法注释识别）
- 魔法注释模板与题号解析、块解析
- Markdown 文档按题号排序、抬头格式、重复同步幂等
- 端到端同步：临时工程 → 写 Java → 生成 Markdown → 校验顺序与内容
- docx：读模板 → 按标签写入两栏 → 回读校验文字与结构未被破坏
- 离线 AI 生成、JSON 解析/序列化、快捷键解析

---

## 8. 文档

| 文档 | 内容 |
|---|---|
| [`docs/design.md`](docs/design.md) | 面向对象设计思路、设计模式、数据结构、异常处理、取舍 |
| [`docs/api-integration.md`](docs/api-integration.md) | 6 个模块 + AI 的接入代码与契约 |
| [`docs/keymap.md`](docs/keymap.md) | 完整快捷键表与 IDEA 差异说明 |
| [docs/uml/](docs/uml/) | PlantUML 源文件（8 张图）+ 渲染与讲图建议 |
| [docs/uml/integrated/](docs/uml/integrated/) | **整合版 UML**（总览/接口契约/完整类图/跨模块时序）+ 接口统一说明 |
| [docs/handoff/](docs/handoff/) | **给 B/C/D 三位同学的对接文档**（每人一份，可直接转发） |

---

## 9. 常见问题

**Q：为什么不用 RSyntaxTextArea / Apache POI？**
A：课程交付要"一个 jar 双击即用"，评委机器不一定联网。自写词法分析、自写 docx 修补，换来的是零依赖与完全可控。

**Q：Word 里的字体字号怎么保证和正文一致？**
A：写入的段落不带 `pStyle`，继承文档默认正文样式；模板其余 XML 逐字节保留，所以不是"照抄字号"，而是"天然继承"。

**Q：在 Markdown 编辑器里手改了正文，会被覆盖吗？**
A：正文以 Java 注释为唯一来源，会被重新生成；**抬头（班级/学号/姓名/标题）以文档为准，不受影响**。

**Q：支持中文路径吗？**
A：支持。所有文本 I/O 显式 UTF-8；构建脚本用相对路径规避 javac 参数文件编码问题。

---

## 10. 许可

课程作业用途。
