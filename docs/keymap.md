# 快捷键总表

键位与 IntelliJ IDEA 默认键位保持一致；个别为 Windows 习惯做了适配，已在下表备注。

> 程序内按 `F1` 会弹出实时生成的「快捷键总表」（数据来自 `ActionRegistry`，与代码永远一致）。

## 文件

| 功能 | 快捷键 |
|---|---|
| 新建 Java 文件 | `Ctrl+N` |
| 打开文件 | `Ctrl+O` |
| 打开项目 | `Ctrl+Shift+O` |
| 保存 | `Ctrl+S` |
| 全部保存 | `Ctrl+Shift+S` |
| 关闭当前文件 | `Ctrl+F4` |

## 编辑

| 功能 | 快捷键 |
|---|---|
| 撤销 / 重做 | `Ctrl+Z` / `Ctrl+Shift+Z` |
| 剪切 / 复制 / 粘贴 | `Ctrl+X` / `Ctrl+C` / `Ctrl+V` |
| 全选 | `Ctrl+A` |
| 查找 / 替换 | `Ctrl+F` / `Ctrl+R` |
| 查找下一个 / 上一个 | `F3` / `Shift+F3` |
| 换行（智能缩进） | `Enter` |
| 在上一行插入空行 | `Shift+Enter` |
| 缩进 / 反缩进 | `Tab` / `Shift+Tab` |

## 导航

| 功能 | 快捷键 |
|---|---|
| 快速打开文件 | `Ctrl+Shift+N` |
| 跳转到行 | `Ctrl+G` |
| 跳转到声明 | `Ctrl+B` |
| 查找动作（IDEA 招牌功能） | `Ctrl+Shift+A` |

## 代码

| 功能 | 快捷键 |
|---|---|
| 代码补全 | `Ctrl+Space` |
| 切换行注释 | `Ctrl+/` |
| 切换块注释 | `Ctrl+Shift+/` |
| 复制当前行 | `Ctrl+D` |
| 删除当前行 | `Ctrl+Y` |
| 上移 / 下移当前行 | `Alt+Shift+↑/↓` |
| 上移 / 下移语句 | `Ctrl+Shift+↑/↓` |
| 合并下一行 | `Ctrl+Shift+J` |
| 切换大小写 | `Ctrl+Shift+U` |
| 重新格式化代码 | `Ctrl+Alt+L` |
| 补全语句（补分号） | `Ctrl+Shift+Enter` |
| 扩大 / 缩小选择 | `Ctrl+W` / `Ctrl+Shift+W` |

## 实验文档（本项目特色）

| 功能 | 快捷键 |
|---|---|
| 插入 Question 小节（等价键入 `QQQ`） | `Ctrl+Alt+1` |
| 插入重点难点（等价键入 `SSS`） | `Ctrl+Alt+2` |
| 插入心得（等价键入 `TTT`） | `Ctrl+Alt+3` |
| 插入图片到当前 Question | `Ctrl+Alt+P` |
| 立即同步实验文档 | `Ctrl+Alt+M` |
| AI 总结并写入实验报告 | `Ctrl+Alt+R` |

## 运行

| 功能 | 快捷键 |
|---|---|
| 运行当前文件 | `Shift+F10` |
| 调试当前文件 | `Shift+F9` |
| 停止 | `Ctrl+F2` |
| 切换断点 | `Ctrl+F8` |
| 打开终端 | `Alt+F12` |
| 打开调试控制台 | `Alt+5` |

## 视图

| 功能 | 快捷键 |
|---|---|
| 显示/隐藏项目视图 | `Alt+1` |
| 显示/隐藏底部工具窗口 | `Alt+4` |
| 显示/隐藏实验文档侧边栏 | `Alt+9` |
| 切换深浅主题 | `Ctrl+Alt+D` |
| 放大 / 缩小 / 重置字号 | `Ctrl+=` / `Ctrl+-` / `Ctrl+0` |
| 快捷键总表 | `F1` |

## 鼠标

| 操作 | 行为 |
|---|---|
| 双击项目树文件 | 打开 |
| 中键点击标签 | 关闭标签 |
| 悬停标识符 | 显示简要说明（`JavaDocs` 内置常用类） |
| 拖动标签栏滚动 | 浏览多个打开的文件 |

## 与原版 IDEA 的差异

| 键位 | IDEA | 本项目 | 原因 |
|---|---|---|---|
| `Ctrl+N` | 跳转类 | 新建文件 | 单文件工程为主，新建更常用 |
| `Ctrl+O` | 重写方法 | 打开文件 | Windows 习惯 |
| `Ctrl+Y` | 删除行 | 删除行 | 一致（IDEA 的 redo 是 `Ctrl+Shift+Z`） |
