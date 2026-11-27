# 给 B（Word 编辑器）的对接说明

> 目标：让你的 `WordEditor` 接入统一接口 `WordViewService`，使 **AI 总结 → 写入实验报告** 直接写进你的文档模型，而不是由我这边去改磁盘上的 docx。
>
> 你只需要**改 1 个类、加 6 个方法、注册 1 行**。内部结构（`WordDocumentModel`、`WordBlock` 体系、`WordService`、`WordRenderer`）都不用动。

---

## 1. 你的现状与目标

```
你的现有设计                          统一后
────────────────────────────────────────────────────────────
WordEditor.open(Path)          →   setDocument(Path)   （IDE 调用）
WordEditor.getCurrentPath()    →   getDocument()
WordEditor.save() 后           →   reload()            （可选，用于外部改盘）
WordEditor.enableReportMode()  →   enableReportMode(boolean)
WordAdapter.updateBlock(id,..) →   insertSectionText(label, text)
WordEditorPane                 →   getComponent()
```

**关键变化只有一处**：`insertSectionText` 必须**改内存里的 `WordDocumentModel` 并重绘**，不要在里面重新 `open()` 文件。
原因：AI 面板调用它时，用户可能已经手动改过文档且没保存，重新读盘会把用户改动冲掉。

---

## 2. 要实现的接口（`com.xiaobai.ide.api.WordViewService`）

```java
package com.xiaobai.ide.api;

public interface WordViewService {
    void setDocument(Path docxFile);
    Path getDocument();
    void reload();
    void revealSection(String sectionLabel);
    boolean insertSectionText(String sectionLabel, String text);
    JComponent getComponent();

    // 以下三个有 default 实现，可以不写
    default void open(Path docxFile) { setDocument(docxFile); }
    default boolean enableReportMode(boolean enabled) { return false; }
    default boolean isModified() { return false; }
}
```

`sectionLabel` 的取值来自 `com.xiaobai.ide.report.ReportSection`：

| 常量 | 实际字符串 |
|---|---|
| `ReportSection.DIFFICULTY.label` | `实验中的重点难点及解决方案` |
| `ReportSection.SUMMARY.label` | `实验心得及总结` |

> 建议用 `label.contains("重点难点")` / `label.contains("心得")` 匹配，别写 `equals`——将来改字面量也不会崩。

---

## 3. 改造代码（直接抄）

```java
package com.xiaobai.word;

import com.xiaobai.ide.api.WordViewService;

import javax.swing.JComponent;
import java.nio.file.Path;

public class WordEditor implements Editor, WordViewService {   // ← 只加一个 implements

    // ---------- 已有字段：document / wordService / toolbar / renderer / reportMode ----------

    @Override
    public void setDocument(Path docxFile) {
        open(docxFile);                 // 你原来的方法
    }

    @Override
    public Path getDocument() {
        return getCurrentPath();        // 你原来的方法
    }

    @Override
    public void reload() {
        Path current = getCurrentPath();
        if (current != null) {
            open(current);              // 从磁盘重新加载
            renderer.render(document);  // 你原来的渲染调用
        }
    }

    @Override
    public void revealSection(String sectionLabel) {
        // 找到对应栏目所在的 WordParagraph，滚动到它
        String key = sectionLabel.contains("重点难点") ? "重点难点" : "心得";
        for (WordBlock block : document.getBlocks()) {
            if (block instanceof WordParagraph
                    && ((WordParagraph) block).getContent().contains(key)) {
                // 你的编辑器里如何滚动到某个 block，就写在这里
                // 例如：editorPane.scrollToBlock(block.getBlockId());
                break;
            }
        }
    }

    @Override
    public boolean insertSectionText(String sectionLabel, String text) {
        // 1) 找到栏目对应的 block
        String key = sectionLabel.contains("重点难点") ? "重点难点" : "心得";
        String blockId = findBlockIdByKeyword(key);
        if (blockId == null) {
            return false;               // 找不到 => 告诉 IDE 自己处理
        }
        // 2) 改内存模型（支持多段：\n 分段）
        String content = text.replace("\r\n", "\n").trim();
        document.updateBlock(blockId, content);   // 或 adapter.updateBlock(blockId, content)

        // 3) 重绘，让用户立刻看到
        renderer.render(document);
        return true;                    // 返回 true = "我接住了"，IDE 不再动 docx
    }

    @Override
    public JComponent getComponent() {
        return this;                    // 或返回包含 WordEditorPane 的外层容器
    }

    // ---------- 可选：IDE 的"实验报告模式"按钮会调用它 ----------
    @Override
    public boolean enableReportMode(boolean enabled) {
        if (enabled) {
            enableReportMode();         // 你原来的方法
        } else {
            disableReportMode();
        }
        return true;
    }

    @Override
    public boolean isModified() {
        return document != null && document.isDirty();   // 你模型里如果有脏标记
    }

    private String findBlockIdByKeyword(String keyword) {
        for (WordBlock block : document.getBlocks()) {
            if (block instanceof WordParagraph
                    && ((WordParagraph) block).getContent().contains(keyword)) {
                return block.getBlockId();
            }
        }
        return null;
    }
}
```

### `insertSectionText` 的三个硬性约定

1. **线程**：IDE 在 **EDT** 上调用，你可以直接碰 Swing，不需要 `invokeLater`；
2. **不要读盘**：只改内存模型 + 重绘，**不要** `open()`；
3. **返回值即契约**：`true` = 我写进去了，IDE 不再碰文件；`false` = 我处理不了，IDE 退回自己改 docx（不会报错）。

---

## 4. 注册（在你模块的初始化里，1 行）

```java
import com.xiaobai.ide.core.ServiceRegistry;

ServiceRegistry.get().register(WordViewService.class, wordEditor);
```

### 注册时机很重要

- **必须在 `MainFrame` 构造之后注册**（也就是 IDE 主窗口已经 `new` 出来了）；
- 如果你在自己 `main()` 里先建编辑器、再建主窗口，请改成：
  ```java
  MainFrame frame = new MainFrame();
  frame.setVisible(true);
  ServiceRegistry.get().register(WordViewService.class, wordEditor);   // 放在后面
  ```
- 注册后 IDE 的右侧「实验报告」面板在写报告时会自动发现你，**不需要你改 IDE 任何代码**；
- 重复注册会覆盖，最后注册的生效（方便你调试）。

---

## 5. IDE 什么时候会调用你的方法

| 时机 | 调用 |
|---|---|
| 用户在项目树双击 `.docx` | `setDocument(path)`（IDE 判断是 docx 就转交给你） |
| 用户点「实验报告 → 写入 Word 报告」且你返回 `true` | `insertSectionText(...)` → `revealSection(...)` |
| 你返回 `false`，IDE 自己改完 docx 之后 | `setDocument(output)` → `reload()` → `revealSection(...)` |
| 请求"实验报告模式" | `enableReportMode(true/false)`（可选） |
| 有未保存修改时关闭 | IDE 目前不拦截，建议你返回 `isModified()` 并在自己的窗口关闭时提示 |

---

## 6. 自测清单

| # | 操作 | 期望 |
|---|---|---|
| 1 | 启动 IDE，双击项目里的 `Lab02 实验报告.docx` | 你的编辑器打开该文件（不是系统 Word） |
| 2 | 写一段 `SSS` 注释 → 右侧「实验报告」→ 提取 → AI 总结 → 写入 | 你的编辑器里"重点难点"那栏出现文字，**且处于未保存状态** |
| 3 | 在上一步之前先手动改一句正文 | 写入后**手动改的那句还在**（证明没有重新读盘） |
| 4 | 把 `insertSectionText` 临时改成 `return false` | IDE 退回自己生成 docx，**不报错**，报告仍能生成 |
| 5 | 在 IDE 里切换标签、调窗口大小 | 你的文档不丢、不重排 |

第 3 条是这次整合最关键的一条，答辩时可以专门演示。

---

## 7. 常见坑

| 现象 | 原因 | 解决 |
|---|---|---|
| 写入后用户改动消失 | `insertSectionText` 里调了 `open()` | 只改内存模型 + 重绘 |
| 文字写进去了但界面没变 | 忘了 `renderer.render(document)` | 改完模型必须重绘 |
| IDE 右侧还是"未接入" | 注册在主窗口创建之前被覆盖，或没注册 | 放到 `setVisible(true)` 之后注册 |
| 两个 Word 窗口同时改同一文件 | IDE 的兜底写入和你的写入并存 | 确保 `insertSectionText` 返回 `true` |
| 中文乱码 | 读写没指定编码 | 统一 `StandardCharsets.UTF_8` |

---

## 8. 你可以先不做的事

- `revealSection` 可以先空实现（只 `return`），不影响写入功能；
- `enableReportMode`、`isModified` 是 `default`，不写也能编译；
- 保存逻辑完全由你掌控——IDE 不会替你 `save()`。

---

## 9. 参考资料

- 接口源码：`src/main/java/com/xiaobai/ide/api/WordViewService.java`
- AI 生成与写入优先级：`src/main/java/com/xiaobai/ide/report/ReportService.java` 的 `writeToWordPreferView`
- 整合 UML：`docs/uml/integrated/01-interface-contract.puml`、`03-integration-sequence.puml`（链路③）
- 全组说明：`docs/uml/integrated/README.md`

有任何对不上的地方（比如你模型里没有 `isDirty()`），直接把方法体留空并 `return false/true` 保证能编译，先跑通链路再补细节。
