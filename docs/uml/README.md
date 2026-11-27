# UML 图源文件

本目录是 **PlantUML 文本源文件**（`.puml`），不是导出的图片——方便你们改、也方便放进答辩 PPT 时随时重渲染。

## 文件清单

| 文件 | 类型 | 说明 |
|---|---|---|
| `01-class-editor.puml` | 类图 | 编辑器子系统：`JavaEditor`/`JavaLexer`/`SyntaxHighlighter`/`EditorCommands`/补全/撤销 |
| `02-class-magic.puml` | 类图 | 魔法注释与 Markdown：`MagicParser`/`MagicBlock`/`LabDocument`/`MarkdownSyncService`/`AssetStore` |
| `03-class-report.puml` | 类图 | 报告子系统：`ReportService`/`AiService`/`WordReportWriter`/`DocxTemplate`/`ZipArchive` |
| `04-class-services.puml` | 类图 | 对外 7 个接口 + `ServiceRegistry` + 占位面板自动替换 |
| `05-sequence-qqq.puml` | 时序图 | 敲 `QQQ` → 展开注释 → 解析 → 排序 → 写 Markdown → 刷新侧边栏 |
| `06-sequence-report.puml` | 时序图 | `SSS`/`TTT` → 提取素材 → AI → 写入 Word 模板两栏 |
| `07-component.puml` | 组件图 | 模块边界与依赖方向，含其他同学模块的接入方式 |
| `08-state-editor.puml` | 状态图 | 编辑器文档状态：已打开/已修改/保存/查找/补全/模板展开 |

## 怎么渲染

**方式一：IDEA 插件（推荐）**
1. `Settings → Plugins` 搜 `PlantUML Integration` 安装；
2. 打开任意 `.puml` 文件，右侧直接出图；
3. 右键 `Export to file` 导出 PNG/SVG 放 PPT。

**方式二：VS Code**
装 `PlantUML` 插件（需本机有 Java），`Alt+D` 预览。

**方式三：命令行**（有 `plantuml.jar` 时）
```bash
java -jar plantuml.jar -charset UTF-8 -tpng docs/uml/*.puml
```

**方式四：在线**（不想装东西）
把 `.puml` 内容粘到 <https://www.plantuml.com/plantuml/uml/>，中文需要设置 `charset=UTF-8`。

> 中文显示：`.puml` 里已写 `skinparam defaultFontName "Microsoft YaHei"`；
> 如果导出的图片中文变方块，把该行改成你机器上存在的字体（如 `SimHei`）即可。

## 图与代码的对应关系

| 图 | 对应包 |
|---|---|
| 01 | `com.xiaobai.ide.editor.*`、`com.xiaobai.ide.ui.*` |
| 02 | `com.xiaobai.ide.magic.*` |
| 03 | `com.xiaobai.ide.report.*`、`com.xiaobai.ide.docx.*` |
| 04 | `com.xiaobai.ide.api.*`、`com.xiaobai.ide.core.ServiceRegistry` |
| 05/06 | 上述子系统的协作 |
| 07 | 整个工程的模块划分 |
| 08 | `JavaEditor` 的生命周期 |

## 讲图顺序建议（答辩 3 分钟版）

1. **07 组件图**：先说"我们只做编辑器，其余模块用接口接"，一句话讲清分工；
2. **04 类图**：指着 `ServiceRegistry` 说"未注册就降级为占位面板，注册后自动替换"；
3. **02 + 05**：QQQ 是本项目最有辨识度的功能，从"键入三个字母"讲到"文档按题号排序"；
4. **03 + 06**：SSS/TTT 到 Word，强调"只改单元格、其余 XML 不动，所以字体字号天然一致"；
5. **01 + 08**：编辑器核心的类关系与状态，说明为什么不用第三方高亮库；
6. 最后用 **design.md 第 3 节** 收尾，讲设计模式与取舍。
