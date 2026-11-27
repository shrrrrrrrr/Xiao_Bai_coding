package com.xiaobai.ide.magic;

import com.xiaobai.ide.core.EventBus;
import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.Settings;
import com.xiaobai.ide.core.events.Events;
import com.xiaobai.ide.editor.JavaEditor;
import com.xiaobai.ide.editor.lang.MagicMarkers;
import com.xiaobai.ide.editor.lang.TokenType;

import javax.swing.SwingUtilities;
import java.util.List;

/**
 * 打字触发器：用户在任何位置键入 {@code QQQ} / {@code SSS} / {@code TTT} 时，
 * 立刻把这三个字符替换成对应的注释模板。
 *
 * <p>示例（键入 QQQ 后）：</p>
 * <pre>
 * /*
 * ## Question |
 * *&#47;
 * </pre>
 * <p>光标停在 {@code Question } 之后，用户直接敲数字即可。</p>
 *
 * <p>实现上有三个关键点：</p>
 * <ul>
 *   <li><b>不在字符串里触发</b>：通过词法结果判断光标是否处于字面量中；</li>
 *   <li><b>不在已有块注释里嵌套</b>：已经处于块注释中时只当作普通文字；</li>
 *   <li><b>整体可撤销</b>：替换放在一个 CompoundEdit 里，Ctrl+Z 一次回到 QQQ。</li>
 * </ul>
 */
public final class MagicTrigger implements JavaEditor.TypingHook {

    private final MarkdownSyncService syncService;

    public MagicTrigger(MarkdownSyncService syncService) {
        this.syncService = syncService;
    }

    @Override
    public void afterInsert(final JavaEditor editor, int offset, String insertedText) {
        if (!Settings.get().getBoolean("magic.qqq.enabled", true)) {
            return;
        }
        if (insertedText == null || insertedText.length() != 1) {
            return;
        }
        final char c = insertedText.charAt(0);
        if (c != 'Q' && c != 'S' && c != 'T') {
            return;
        }
        // 文档监听回调里不能直接改文档，投递到 EDT 队列末尾
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                tryExpand(editor, c);
            }
        });
    }

    private void tryExpand(JavaEditor editor, char lastChar) {
        String text = editor.getText();
        int caret = editor.getCaretPosition();
        if (caret < 3 || text.length() < 3) {
            return;
        }
        String marker = text.substring(caret - 3, caret);
        String template;
        int caretInTemplate;
        if ("QQQ".equals(marker) && lastChar == 'Q') {
            template = MagicMarkers.QQQ_TEMPLATE;
            caretInTemplate = MagicMarkers.QQQ_CARET_IN_TEMPLATE;
        } else if ("SSS".equals(marker) && lastChar == 'S') {
            template = MagicMarkers.SSS_TEMPLATE;
            caretInTemplate = MagicMarkers.SSS_CARET_IN_TEMPLATE;
        } else if ("TTT".equals(marker) && lastChar == 'T') {
            template = MagicMarkers.TTT_TEMPLATE;
            caretInTemplate = MagicMarkers.TTT_CARET_IN_TEMPLATE;
        } else {
            return;
        }

        // 前面紧贴标识符字符时不展开（避免把变量名 XXX 拆开）
        if (caret - 4 >= 0 && Character.isJavaIdentifierPart(text.charAt(caret - 4))) {
            return;
        }
        // 字符串里不展开
        List<com.xiaobai.ide.editor.lang.Token> tokens = editor.getTokens();
        if (tokens != null) {
            if (com.xiaobai.ide.editor.lang.JavaLexer.inLiteral(tokens, caret - 1)) {
                return;
            }
            // 已经在一个块注释内部时，不重复展开
            TokenType at = com.xiaobai.ide.editor.lang.JavaLexer.typeAt(tokens, caret - 1);
            if (at == TokenType.BLOCK_COMMENT || at == TokenType.MAGIC_COMMENT || at == TokenType.JAVADOC) {
                return;
            }
        }

        int start = caret - 3;
        editor.setSuppressHooks(true);
        try {
            editor.beginCompound();
            editor.replaceRange(start, caret, template);
            editor.setCaretPosition(start + caretInTemplate);
        } finally {
            editor.endCompound();
            editor.setSuppressHooks(false);
        }
        if (syncService != null) {
            syncService.requestSync();
        }
        EventBus.get().publish(new Events.StatusMessageEvent(
                marker + " 已展开为" + (marker.charAt(0) == 'Q' ? " Question 小节注释"
                        : marker.charAt(0) == 'S' ? "“重点难点及解决方案”注释" : "“心得”注释")));
        Log.info("魔法注释展开: " + marker + " @" + editor.getDisplayName() + ":" + editor.getCaretLine());
    }

    /**
     * 供菜单/命令调用：手动插入模板（无快捷键时的兜底入口）。
     */
    public static void insertTemplate(JavaEditor editor, MagicKind kind) {
        String template;
        int caret;
        switch (kind) {
            case QUESTION:
                template = MagicMarkers.QQQ_TEMPLATE;
                caret = MagicMarkers.QQQ_CARET_IN_TEMPLATE;
                break;
            case DIFFICULTY:
                template = MagicMarkers.SSS_TEMPLATE;
                caret = MagicMarkers.SSS_CARET_IN_TEMPLATE;
                break;
            case SUMMARY:
            default:
                template = MagicMarkers.TTT_TEMPLATE;
                caret = MagicMarkers.TTT_CARET_IN_TEMPLATE;
                break;
        }
        int start = editor.getSelectionStart();
        editor.setSuppressHooks(true);
        try {
            editor.beginCompound();
            editor.replaceRange(start, editor.getSelectionEnd(), template);
            editor.setCaretPosition(start + caret);
        } finally {
            editor.endCompound();
            editor.setSuppressHooks(false);
        }
    }
}
