package com.xiaobai.ide.editor.completion;

import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.editor.JavaEditor;
import com.xiaobai.ide.editor.theme.EditorTheme;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Font;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 补全引擎：收集候选、过滤排序、弹窗展示、按键接管、插入文本。
 *
 * <p>每个编辑器实例对应一个引擎，通过 {@link #forEditor(JavaEditor)} 取用。</p>
 */
public final class CompletionEngine {

    private static final Map<JavaEditor, CompletionEngine> INSTANCES = new WeakHashMap<JavaEditor, CompletionEngine>();
    private static final List<CompletionProvider> PROVIDERS = new ArrayList<CompletionProvider>();

    static {
        PROVIDERS.add(new MagicCompletionProvider());
        PROVIDERS.add(new JavaCompletionProvider());
    }

    /** 其它模块可以注册自己的补全来源。 */
    public static void addProvider(CompletionProvider provider) {
        PROVIDERS.add(provider);
    }

    public static CompletionEngine forEditor(JavaEditor editor) {
        synchronized (INSTANCES) {
            CompletionEngine engine = INSTANCES.get(editor);
            if (engine == null) {
                engine = new CompletionEngine(editor);
                INSTANCES.put(editor, engine);
            }
            return engine;
        }
    }

    private final JavaEditor editor;
    private final CompletionPopup popup = new CompletionPopup();
    private final Map<KeyStroke, Object> savedBindings = new HashMap<KeyStroke, Object>();
    private final DocumentListener liveFilter;

    private boolean showing;
    private int replaceStart;
    private String currentPrefix = "";

    private CompletionEngine(final JavaEditor editor) {
        this.editor = editor;
        this.liveFilter = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                // 忽略
            }
        };
        popup.setOnAccept(new Runnable() {
            @Override
            public void run() {
                insertSelected();
            }
        });
        popup.setOnCancel(new Runnable() {
            @Override
            public void run() {
                hide();
            }
        });
    }

    /** 触发补全。 */
    public void trigger() {
        if (showing) {
            hide();
            return;
        }
        String text = editor.getText();
        int caret = editor.getSelectionStart();
        int start = caret;
        while (start > 0 && Character.isJavaIdentifierPart(text.charAt(start - 1))) {
            start--;
        }
        replaceStart = start;
        currentPrefix = start == caret ? "" : text.substring(start, caret);

        List<CompletionItem> items = filter(currentPrefix);
        if (items.isEmpty()) {
            hide();
            return;
        }
        Rectangle caretRect;
        try {
            caretRect = editor.modelToView(caret);
        } catch (javax.swing.text.BadLocationException e) {
            return;
        }
        if (caretRect == null) {
            return;
        }
        showing = true;
        installKeyBindings();
        editor.getDocument().addDocumentListener(liveFilter);
        popup.show(items, caretRect, editor, currentPrefix);
        Log.info("补全触发: prefix='" + currentPrefix + "' 候选=" + items.size());
    }

    /** 文档变化后重新过滤；前缀为空或没有候选则关闭。 */
    private void refilter() {
        if (!showing) {
            return;
        }
        String text = editor.getText();
        int caret = editor.getSelectionStart();
        if (caret < replaceStart) {
            hide();
            return;
        }
        String prefix = text.substring(Math.min(replaceStart, caret), caret);
        if (prefix.contains("\n") || prefix.contains(" ")) {
            hide();
            return;
        }
        currentPrefix = prefix;
        List<CompletionItem> items = filter(prefix);
        if (items.isEmpty()) {
            hide();
            return;
        }
        Rectangle caretRect;
        try {
            caretRect = editor.modelToView(caret);
        } catch (javax.swing.text.BadLocationException e) {
            hide();
            return;
        }
        if (caretRect != null) {
            popup.show(items, caretRect, editor, prefix);
        }
    }

    /** 合并所有 Provider 的候选并按匹配度排序。 */
    private List<CompletionItem> filter(String prefix) {
        List<CompletionItem> all = new ArrayList<CompletionItem>();
        for (CompletionProvider provider : PROVIDERS) {
            try {
                List<CompletionItem> items = provider.collect(editor, prefix);
                if (items != null) {
                    all.addAll(items);
                }
            } catch (RuntimeException e) {
                Log.warn("补全提供者异常: " + e.getMessage());
            }
        }
        // 去重（按显示名）
        Map<String, CompletionItem> unique = new java.util.LinkedHashMap<String, CompletionItem>();
        for (CompletionItem item : all) {
            if (!unique.containsKey(item.display)) {
                unique.put(item.display, item);
            }
        }
        List<CompletionItem> result = new ArrayList<CompletionItem>();
        for (CompletionItem item : unique.values()) {
            if (item.matchScore(prefix) < 99) {
                result.add(item);
            }
        }
        Collections.sort(result, new java.util.Comparator<CompletionItem>() {
            @Override
            public int compare(CompletionItem a, CompletionItem b) {
                int sa = a.matchScore(currentPrefix);
                int sb = b.matchScore(currentPrefix);
                if (sa != sb) {
                    return sa - sb;
                }
                return a.compareTo(b);
            }
        });
        if (result.size() > 60) {
            return new ArrayList<CompletionItem>(result.subList(0, 60));
        }
        return result;
    }

    private void insertSelected() {
        CompletionItem item = popup.getSelected();
        if (item == null) {
            hide();
            return;
        }
        int caret = editor.getSelectionStart();
        int start = Math.min(replaceStart, caret);
        String insertText = item.insertText;
        editor.setSuppressHooks(true);
        try {
            editor.beginCompound();
            editor.replaceRange(start, caret, insertText);
            int target = item.caretOffset < 0 ? start + insertText.length() : start + item.caretOffset;
            editor.setCaretPosition(Math.min(target, editor.getDocument().getLength()));
        } finally {
            editor.endCompound();
            editor.setSuppressHooks(false);
        }
        hide();
    }

    public void hide() {
        if (!showing) {
            return;
        }
        showing = false;
        popup.hide();
        editor.getDocument().removeDocumentListener(liveFilter);
        restoreKeyBindings();
    }

    public boolean isShowing() {
        return showing;
    }

    // ------------------------------------------------------------------ 按键接管

    private void installKeyBindings() {
        bind(KeyStroke.getKeyStroke("UP"), new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                popup.selectPrevious();
            }
        });
        bind(KeyStroke.getKeyStroke("DOWN"), new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                popup.selectNext();
            }
        });
        bind(KeyStroke.getKeyStroke("ENTER"), new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                insertSelected();
            }
        });
        bind(KeyStroke.getKeyStroke("TAB"), new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                insertSelected();
            }
        });
        bind(KeyStroke.getKeyStroke("ESCAPE"), new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                hide();
            }
        });
    }

    private void bind(KeyStroke ks, Action action) {
        JComponent component = editor;
        Object old = component.getInputMap(JComponent.WHEN_FOCUSED).get(ks);
        savedBindings.put(ks, old);
        String key = "completion." + ks.toString();
        component.getInputMap(JComponent.WHEN_FOCUSED).put(ks, key);
        component.getActionMap().put(key, action);
    }

    private void restoreKeyBindings() {
        JComponent component = editor;
        for (Map.Entry<KeyStroke, Object> entry : savedBindings.entrySet()) {
            if (entry.getValue() == null) {
                component.getInputMap(JComponent.WHEN_FOCUSED).remove(entry.getKey());
            } else {
                component.getInputMap(JComponent.WHEN_FOCUSED).put(entry.getKey(), entry.getValue());
            }
        }
        savedBindings.clear();
    }

    /** 供 UI 提示使用的字体。 */
    public static Font popupFont() {
        return EditorTheme.uiFont(Font.PLAIN, 13);
    }
}
