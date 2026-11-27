package com.xiaobai.ide.magic;

import com.xiaobai.ide.core.EventBus;
import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.events.Events;
import com.xiaobai.ide.editor.JavaEditor;

import java.awt.Image;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * 图片插入：把图片保存进 {@code assets/}，并在当前 Question 小节里写入 Markdown 图片语法。
 *
 * <p>支持两种入口：</p>
 * <ul>
 *   <li>在编辑器里直接 Ctrl+V 粘贴剪贴板图片（{@link JavaEditor.ImagePasteHook}）；</li>
 *   <li>菜单"代码 → 插入图片到当前 Question 小节"，从磁盘选择图片文件。</li>
 * </ul>
 *
 * <p>插入的文本形如 {@code ![q3-251127-011230](assets/q3-251127-011230.png)}，
 * 它同时出现在 Java 注释里（人能看到）和生成的 Markdown 文档里（渲染成图片）。</p>
 */
public final class MagicImageService implements JavaEditor.ImagePasteHook {

    private final MarkdownSyncService syncService;

    public MagicImageService(MarkdownSyncService syncService) {
        this.syncService = syncService;
    }

    @Override
    public boolean onImagePasted(JavaEditor editor, Image image) {
        insertImage(editor, image, null);
        return true;
    }

    /** 插入一张已经在内存里的图片。 */
    public boolean insertImage(JavaEditor editor, Image image, String nameHint) {
        MagicBlock question = enclosingQuestion(editor);
        if (question == null) {
            warn(editor, "请先把光标放到 QQQ 生成的 Question 小节注释里，再粘贴图片。");
            return false;
        }
        try {
            String relative = syncService.getAssets().save(image, hint(question, nameHint), "png");
            insertMarkdown(editor, relative);
            syncService.requestSync();
            EventBus.get().publish(new Events.StatusMessageEvent("图片已保存到 " + relative));
            return true;
        } catch (IOException e) {
            Log.error("保存图片失败", e);
            warn(editor, "保存图片失败：" + e.getMessage());
            return false;
        }
    }

    /** 从磁盘导入图片文件。 */
    public boolean insertImageFile(JavaEditor editor, Path imageFile) {
        MagicBlock question = enclosingQuestion(editor);
        if (question == null) {
            warn(editor, "请先把光标放到 QQQ 生成的 Question 小节注释里，再插入图片。");
            return false;
        }
        try {
            String relative = syncService.getAssets().importFile(imageFile);
            insertMarkdown(editor, relative);
            syncService.requestSync();
            EventBus.get().publish(new Events.StatusMessageEvent("图片已保存到 " + relative));
            return true;
        } catch (IOException e) {
            Log.error("导入图片失败", e);
            warn(editor, "导入图片失败：" + e.getMessage());
            return false;
        }
    }

    private String hint(MagicBlock question, String nameHint) {
        String base = "q" + question.questionNumber;
        return nameHint == null || nameHint.isEmpty() ? base : base + "-" + nameHint;
    }

    /** 在光标处插入 Markdown 图片行，并保持与所在行相同的缩进。 */
    private void insertMarkdown(JavaEditor editor, String relativePath) {
        String text = editor.getText();
        int caret = editor.getSelectionStart();
        int lineStart = com.xiaobai.ide.core.Texts.lineStartOffset(text,
                com.xiaobai.ide.core.Texts.lineOfOffset(text, caret));
        String beforeCaret = text.substring(lineStart, caret);
        String indent = com.xiaobai.ide.core.Texts.indentOf(beforeCaret);
        String markdown = MarkdownImages.toMarkdown(MarkdownImages.altFromPath(relativePath), relativePath);

        String insertion;
        if (beforeCaret.trim().isEmpty()) {
            insertion = markdown + "\n" + indent;
        } else {
            insertion = "\n" + indent + markdown + "\n" + indent;
        }
        editor.setSuppressHooks(true);
        try {
            editor.beginCompound();
            editor.replaceRange(caret, editor.getSelectionEnd(), insertion);
            int caretAfter = caret + insertion.length() - indent.length();
            editor.setCaretPosition(Math.min(caretAfter, editor.getDocument().getLength()));
        } finally {
            editor.endCompound();
            editor.setSuppressHooks(false);
        }
    }

    /** 找到光标所在的 Question 注释块。 */
    public static MagicBlock enclosingQuestion(JavaEditor editor) {
        String text = editor.getText();
        int caret = editor.getSelectionStart();
        List<MagicBlock> blocks = MagicParser.parse(text, editor.getFile());
        MagicBlock found = null;
        for (MagicBlock block : blocks) {
            if (block.kind != MagicKind.QUESTION) {
                continue;
            }
            if (caret >= block.startOffset && caret <= block.endOffset) {
                found = block;
            }
        }
        return found;
    }

    private void warn(JavaEditor editor, String message) {
        EventBus.get().publish(new Events.StatusMessageEvent(message, true));
    }
}
