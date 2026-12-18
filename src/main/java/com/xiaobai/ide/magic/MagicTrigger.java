package com.xiaobai.ide.magic;

import com.xiaobai.ide.core.EventBus;
import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.Settings;
import com.xiaobai.ide.core.events.Events;
import com.xiaobai.ide.editor.JavaEditor;
import com.xiaobai.ide.editor.lang.JavaLexer;
import com.xiaobai.ide.editor.lang.MagicMarkers;
import com.xiaobai.ide.editor.lang.Token;

import javax.swing.SwingUtilities;
import java.util.List;
import java.util.function.Supplier;

/**
 * 打字触发器：在编辑器里**任意位置**键入 {@code QQQ} / {@code SSS} / {@code TTT}，
 * 立刻把这三个字符换成对应的注释模板。
 *
 * <p>触发规则（这一版刻意放宽了）：</p>
 * <ul>
 *   <li>不限制插入字符数——一次粘贴 {@code QQQ} 也能触发；</li>
 *   <li>不要求在"代码区"——写在已有注释里、方法里、类外都可以；</li>
 *   <li><b>只有字符串/字符字面量里不触发</b>（那里 QQQ 是数据，不是语法）；</li>
 *   <li>前一个字符是标识符字符时不触发（避免把变量名 {@code XQQQ} 拆开）。</li>
 * </ul>
 *
 * <p>展开后立刻调用 {@code syncNow()}，保证右侧「实验文档」在同一次事件循环里刷新，
 * 不需要用户再敲一个字符去"推动"同步。</p>
 */
public final class MagicTrigger implements JavaEditor.TypingHook {

    private final Supplier<MarkdownSyncService> syncService;

    public MagicTrigger(MarkdownSyncService syncService) {
        final MarkdownSyncService fixed = syncService;
        this.syncService = new Supplier<MarkdownSyncService>() {
            @Override
            public MarkdownSyncService get() {
                return fixed;
            }
        };
    }

    /**
     * 推荐用法：传一个"取当前同步器"的供应商。
     *
     * <p>这样在还没打开项目时也可以先装上触发器（只是不写文档），
     * 打开项目后自动用新的同步器，不需要重新安装钩子。</p>
     */
    public MagicTrigger(Supplier<MarkdownSyncService> supplier) {
        this.syncService = supplier;
    }

    @Override
    public void afterInsert(final JavaEditor editor, int offset, String insertedText) {
        if (!Settings.get().getBoolean("magic.qqq.enabled", true)) {
            return;
        }
        if (insertedText == null || insertedText.isEmpty()) {
            return;
        }
        final char last = insertedText.charAt(insertedText.length() - 1);
        if (last != 'Q' && last != 'S' && last != 'T') {
            return;
        }
        // 用"插入区间末尾"而不是 caret：
        // 粘贴、程序化插入、以及部分输入法上屏时，caret 未必停在插入点之后。
        final int end = offset + insertedText.length();
        // 文档监听回调里不能直接改文档，投递到 EDT 队列末尾
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                tryExpand(editor, end);
            }
        });
    }

    private void tryExpand(JavaEditor editor, int approxEnd) {
        String text = editor.getText();
        // 文档内部可能对换行做过规范化，事件偏移未必与文本严格对齐；
        // 因此在插入点前后各试一个字符，只要附近出现完整标记就展开。
        int start = findMarkerStart(text, approxEnd);
        if (start < 0) {
            return;
        }
        int caret = start + 3;
        String marker = text.substring(start, caret);
        String template;
        int caretInTemplate;
        if ("QQQ".equals(marker)) {
            template = MagicMarkers.QQQ_TEMPLATE;
            caretInTemplate = MagicMarkers.QQQ_CARET_IN_TEMPLATE;
        } else if ("SSS".equals(marker)) {
            template = MagicMarkers.SSS_TEMPLATE;
            caretInTemplate = MagicMarkers.SSS_CARET_IN_TEMPLATE;
        } else {
            template = MagicMarkers.TTT_TEMPLATE;
            caretInTemplate = MagicMarkers.TTT_CARET_IN_TEMPLATE;
        }

        // 前面紧贴标识符字符时不展开（避免把变量名拆开）
        if (start - 1 >= 0 && Character.isJavaIdentifierPart(text.charAt(start - 1))) {
            return;
        }
        // 只有字符串/字符字面量里不展开；注释里照常展开（这里不再拦）
        List<Token> tokens = editor.getTokens();
        if (tokens != null && JavaLexer.inLiteral(tokens, start)) {
            return;
        }

        editor.setSuppressHooks(true);
        try {
            editor.beginCompound();
            editor.replaceRange(start, caret, template);
            editor.setCaretPosition(start + caretInTemplate);
        } finally {
            editor.endCompound();
            editor.setSuppressHooks(false);
        }

        // 立即同步，右侧栏这一刻就应出现小节；不依赖后续按键去触发
        MarkdownSyncService sync = syncService == null ? null : syncService.get();
        if (sync != null) {
            sync.syncNow();
        }
        String hint = marker.charAt(0) == 'Q' ? " Question 小节注释"
                : marker.charAt(0) == 'S' ? "“重点难点及解决方案”注释" : "“心得”注释";
        EventBus.get().publish(new Events.StatusMessageEvent(marker + " 已展开为" + hint));
        Log.info("魔法注释展开: " + marker + " @" + editor.getDisplayName() + ":" + editor.getCaretLine());
    }

    /** 在 end 附近找 QQQ/SSS/TTT 的起始位置；找不到返回 -1。 */
    private static int findMarkerStart(String text, int end) {
        int[] deltas = {0, -1, 1, -2, 2, -3, 3};
        for (int delta : deltas) {
            int e = end + delta;
            if (e < 3 || e > text.length()) {
                continue;
            }
            String candidate = text.substring(e - 3, e);
            if ("QQQ".equals(candidate) || "SSS".equals(candidate) || "TTT".equals(candidate)) {
                return e - 3;
            }
        }
        return -1;
    }

    /** 供菜单/命令调用：手动插入模板（无快捷键时的兜底入口）。 */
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
