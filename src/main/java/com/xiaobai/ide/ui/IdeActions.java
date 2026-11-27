package com.xiaobai.ide.ui;

import com.xiaobai.ide.core.ActionRegistry;
import com.xiaobai.ide.core.IdeAction;
import com.xiaobai.ide.editor.EditorCommands;
import com.xiaobai.ide.editor.JavaEditor;
import com.xiaobai.ide.magic.MagicKind;

import java.util.ArrayList;
import java.util.List;

/**
 * 全部 IDE 动作的声明中心。
 *
 * <p>每一条都包含：编号、名称、分组、快捷键、执行体。菜单、工具栏、快捷键、
 * Ctrl+Shift+A 动作搜索都从 {@link ActionRegistry} 取这一份数据，
 * 因此不会出现"菜单里有但快捷键没绑"的不一致。</p>
 *
 * <p>键位尽量与 IntelliJ IDEA 默认键位一致，个别做了 Windows 习惯上的适配
 * （例如 Ctrl+N 新建、Ctrl+O 打开），完整对照见 docs/keymap.md。</p>
 */
public final class IdeActions {

    private IdeActions() {
    }

    private static final String FILE = "文件";
    private static final String EDIT = "编辑";
    private static final String NAV = "导航";
    private static final String CODE = "代码";
    private static final String MAGIC = "实验文档";
    private static final String RUN = "运行";
    private static final String VIEW = "视图";
    private static final String HELP = "帮助";

    /** 注册全部动作。 */
    public static void register(final MainFrame frame) {
        List<IdeAction> actions = new ArrayList<IdeAction>();

        // ---------------- 文件 ----------------
        actions.add(new IdeAction("file.new", "新建 Java 文件", FILE, "Ctrl+N",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.newFile();
                    }
                }, null));
        actions.add(new IdeAction("file.open", "打开文件…", FILE, "Ctrl+O",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.openFileDialog();
                    }
                }, null));
        actions.add(new IdeAction("file.openProject", "打开项目…", FILE, "Ctrl+Shift+O",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.openProjectDialog();
                    }
                }, null));
        actions.add(new IdeAction("file.save", "保存", FILE, "Ctrl+S",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.saveCurrent();
                    }
                }, null));
        actions.add(new IdeAction("file.saveAll", "全部保存", FILE, "Ctrl+Shift+S",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.saveAll();
                    }
                }, null));
        actions.add(new IdeAction("file.close", "关闭当前文件", FILE, "Ctrl+F4",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.closeCurrent();
                    }
                }, null));
        actions.add(new IdeAction("file.exit", "退出", FILE, null,
                new Runnable() {
                    @Override
                    public void run() {
                        frame.exitApplication();
                    }
                }, null));

        // ---------------- 编辑 ----------------
        actions.add(new IdeAction("edit.undo", "撤销", EDIT, "Ctrl+Z",
                new Runnable() {
                    @Override
                    public void run() {
                        JavaEditor editor = frame.currentEditor();
                        if (editor != null) {
                            editor.undo();
                        }
                    }
                }, null));
        actions.add(new IdeAction("edit.redo", "重做", EDIT, "Ctrl+Shift+Z",
                new Runnable() {
                    @Override
                    public void run() {
                        JavaEditor editor = frame.currentEditor();
                        if (editor != null) {
                            editor.redo();
                        }
                    }
                }, null));
        actions.add(new IdeAction("edit.cut", "剪切", EDIT, "Ctrl+X",
                new Runnable() {
                    @Override
                    public void run() {
                        JavaEditor editor = frame.currentEditor();
                        if (editor != null) {
                            editor.cut();
                        }
                    }
                }, null));
        actions.add(new IdeAction("edit.copy", "复制", EDIT, "Ctrl+C",
                new Runnable() {
                    @Override
                    public void run() {
                        JavaEditor editor = frame.currentEditor();
                        if (editor != null) {
                            editor.copy();
                        }
                    }
                }, null));
        actions.add(new IdeAction("edit.paste", "粘贴", EDIT, "Ctrl+V",
                new Runnable() {
                    @Override
                    public void run() {
                        JavaEditor editor = frame.currentEditor();
                        if (editor != null) {
                            editor.paste();
                        }
                    }
                }, null));
        actions.add(new IdeAction("edit.selectAll", "全选", EDIT, "Ctrl+A",
                new Runnable() {
                    @Override
                    public void run() {
                        JavaEditor editor = frame.currentEditor();
                        if (editor != null) {
                            editor.selectAll();
                        }
                    }
                }, null));
        actions.add(new IdeAction("edit.find", "查找…", EDIT, "Ctrl+F",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.find(false);
                    }
                }, null));
        actions.add(new IdeAction("edit.replace", "替换…", EDIT, "Ctrl+R",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.find(true);
                    }
                }, null));
        actions.add(new IdeAction("edit.findNext", "查找下一个", EDIT, "F3",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.findNext(true);
                    }
                }, null));
        actions.add(new IdeAction("edit.findPrev", "查找上一个", EDIT, "Shift+F3",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.findNext(false);
                    }
                }, null));

        // ---------------- 导航 ----------------
        actions.add(new IdeAction("goto.line", "跳转到行…", NAV, "Ctrl+G",
                new Runnable() {
                    @Override
                    public void run() {
                        Dialogs.goToLine(frame, frame.currentEditor());
                    }
                }, null));
        actions.add(new IdeAction("goto.file", "快速打开文件…", NAV, "Ctrl+Shift+N",
                new Runnable() {
                    @Override
                    public void run() {
                        Dialogs.quickOpen(frame, frame.getProjectRoot(), new java.util.function.Consumer<java.nio.file.Path>() {
                            @Override
                            public void accept(java.nio.file.Path path) {
                                frame.openFile(path);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("goto.action", "查找动作…", NAV, "Ctrl+Shift+A",
                new Runnable() {
                    @Override
                    public void run() {
                        Dialogs.actionSearch(frame);
                    }
                }, null));
        actions.add(new IdeAction("goto.declaration", "跳转到声明", NAV, "Ctrl+B",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.gotoDeclaration();
                    }
                }, null));

        // ---------------- 代码 ----------------
        actions.add(new IdeAction("code.complete", "代码补全", CODE, "Ctrl+Space",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.complete();
                    }
                }, null));
        actions.add(new IdeAction("code.comment.line", "切换行注释", CODE, "Ctrl+/",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.toggleLineComment(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.comment.block", "切换块注释", CODE, "Ctrl+Shift+/",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.toggleBlockComment(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.duplicate", "复制当前行", CODE, "Ctrl+D",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.duplicateLine(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.delete.line", "删除当前行", CODE, "Ctrl+Y",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.deleteLine(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.move.up", "上移当前行", CODE, "Alt+Shift+Up",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.moveLines(editor, true);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.move.down", "下移当前行", CODE, "Alt+Shift+Down",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.moveLines(editor, false);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.move.stmt.up", "上移语句", CODE, "Ctrl+Shift+Up",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.moveLines(editor, true);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.move.stmt.down", "下移语句", CODE, "Ctrl+Shift+Down",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.moveLines(editor, false);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.join", "合并下一行", CODE, "Ctrl+Shift+J",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.joinLines(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.toggleCase", "切换大小写", CODE, "Ctrl+Shift+U",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.toggleCase(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.reformat", "重新格式化代码", CODE, "Ctrl+Alt+L",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.reformat(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.completeStatement", "补全语句（加分号）", CODE, "Ctrl+Shift+Enter",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.completeStatement(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.trim", "删除行尾空白", CODE, null,
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.trimTrailingWhitespace(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.selectLine", "选中当前行", CODE, null,
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.selectLine(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.extendSelection", "扩大选择", CODE, "Ctrl+W",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.extendSelection(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("code.shrinkSelection", "缩小选择", CODE, "Ctrl+Shift+W",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.shrinkSelection(editor);
                            }
                        });
                    }
                }, null));

        // ---------------- 输入增强（绑定按键，但也很少被搜索） ----------------
        actions.add(new IdeAction("edit.newline", "换行（智能缩进）", EDIT, "Enter",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.smartEnter(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("edit.newline.before", "在上一行插入空行", EDIT, "Shift+Enter",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.newlineBefore(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("edit.indent", "缩进", EDIT, "Tab",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.indent(editor);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("edit.unindent", "反缩进", EDIT, "Shift+Tab",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                EditorCommands.unindent(editor);
                            }
                        });
                    }
                }, null));

        // ---------------- 实验文档（魔法注释） ----------------
        actions.add(new IdeAction("magic.qqq", "插入 Question 小节（QQQ）", MAGIC, "Ctrl+Alt+1",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                com.xiaobai.ide.magic.MagicTrigger.insertTemplate(editor, MagicKind.QUESTION);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("magic.sss", "插入重点难点（SSS）", MAGIC, "Ctrl+Alt+2",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                com.xiaobai.ide.magic.MagicTrigger.insertTemplate(editor, MagicKind.DIFFICULTY);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("magic.ttt", "插入心得（TTT）", MAGIC, "Ctrl+Alt+3",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.withEditor(new java.util.function.Consumer<JavaEditor>() {
                            @Override
                            public void accept(JavaEditor editor) {
                                com.xiaobai.ide.magic.MagicTrigger.insertTemplate(editor, MagicKind.SUMMARY);
                            }
                        });
                    }
                }, null));
        actions.add(new IdeAction("magic.image", "插入图片到当前 Question", MAGIC, "Ctrl+Alt+P",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.insertImage();
                    }
                }, null));
        actions.add(new IdeAction("magic.sync", "立即同步实验文档", MAGIC, "Ctrl+Alt+M",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.syncMarkdownNow();
                    }
                }, null));
        actions.add(new IdeAction("report.summarize", "AI 总结并写入实验报告", MAGIC, "Ctrl+Alt+R",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.summarizeReport();
                    }
                }, null));

        // ---------------- 运行 ----------------
        actions.add(new IdeAction("run.run", "运行当前文件", RUN, "Shift+F10",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.runCurrent(false);
                    }
                }, null));
        actions.add(new IdeAction("run.debug", "调试当前文件", RUN, "Shift+F9",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.runCurrent(true);
                    }
                }, null));
        actions.add(new IdeAction("run.stop", "停止", RUN, "Ctrl+F2",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.stopRun();
                    }
                }, null));
        actions.add(new IdeAction("run.terminal", "打开终端", RUN, "Alt+F12",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.showTerminal();
                    }
                }, null));
        actions.add(new IdeAction("run.console", "打开调试控制台", RUN, "Alt+5",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.showConsole();
                    }
                }, null));
        actions.add(new IdeAction("run.toggleBreakpoint", "切换断点", RUN, "Ctrl+F8",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.toggleBreakpoint();
                    }
                }, null));

        // ---------------- 视图 ----------------
        actions.add(new IdeAction("view.theme", "切换深浅主题", VIEW, "Ctrl+Alt+D",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.toggleTheme();
                    }
                }, null));
        actions.add(new IdeAction("view.zoomIn", "放大字号", VIEW, "Ctrl+=",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.zoom(1);
                    }
                }, null));
        actions.add(new IdeAction("view.zoomOut", "缩小字号", VIEW, "Ctrl+-",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.zoom(-1);
                    }
                }, null));
        actions.add(new IdeAction("view.zoomReset", "恢复默认字号", VIEW, "Ctrl+0",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.resetZoom();
                    }
                }, null));
        actions.add(new IdeAction("view.project", "显示/隐藏项目视图", VIEW, "Alt+1",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.toggleProjectView();
                    }
                }, null));
        actions.add(new IdeAction("view.toolWindow", "显示/隐藏底部工具窗口", VIEW, "Alt+4",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.toggleToolWindow();
                    }
                }, null));
        actions.add(new IdeAction("view.sidebar", "显示/隐藏实验文档侧边栏", VIEW, "Alt+9",
                new Runnable() {
                    @Override
                    public void run() {
                        frame.toggleSidebar();
                    }
                }, null));

        // ---------------- 帮助 ----------------
        actions.add(new IdeAction("help.shortcuts", "快捷键总表", HELP, "F1",
                new Runnable() {
                    @Override
                    public void run() {
                        Dialogs.shortcuts(frame);
                    }
                }, null));
        actions.add(new IdeAction("help.about", "关于 Xiao_Bai_coding", HELP, null,
                new Runnable() {
                    @Override
                    public void run() {
                        Dialogs.about(frame);
                    }
                }, null));

        ActionRegistry.get().registerAll(actions);
    }
}
