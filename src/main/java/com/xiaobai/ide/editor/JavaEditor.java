package com.xiaobai.ide.editor;

import com.xiaobai.ide.core.Debouncer;
import com.xiaobai.ide.core.EventBus;
import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.Settings;
import com.xiaobai.ide.core.Texts;
import com.xiaobai.ide.core.events.Events;
import com.xiaobai.ide.editor.lang.Token;
import com.xiaobai.ide.editor.theme.EditorTheme;

import javax.swing.JTextPane;
import javax.swing.JComponent;
import javax.swing.AbstractAction;
import javax.swing.KeyStroke;
import javax.swing.ToolTipManager;
import javax.swing.TransferHandler;
import javax.swing.event.CaretEvent;
import javax.swing.event.CaretListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.UndoableEditEvent;
import javax.swing.event.UndoableEditListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Document;
import javax.swing.text.Highlighter;
import javax.swing.text.JTextComponent;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import javax.swing.text.TabSet;
import javax.swing.text.TabStop;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.util.List;

/**
 * Java 代码编辑器（IDE 的核心组件）。
 *
 * <p>职责：</p>
 * <ul>
 *   <li>承载 {@link StyledDocument}，驱动 {@link SyntaxHighlighter} 做实时着色；</li>
 *   <li>维护行号、当前行、括号匹配等视觉辅助；</li>
 *   <li>维护文件状态（路径、脏标记）与撤销栈（{@link GroupingUndoManager}）；</li>
 *   <li>对外暴露一组原子编辑能力（缩进、注释、移动行……），供快捷键动作调用；</li>
 *   <li>通过 {@link TypingHook} / {@link ImagePasteHook} 把"打字"和"粘贴图片"事件交给
 *       魔法注释模块处理，保持编辑器核心与业务功能解耦。</li>
 * </ul>
 */
public class JavaEditor extends JTextPane {

    private static final long serialVersionUID = 1L;

    /** 键入后的扩展钩子（QQQ/SSS/TTT 展开由魔法注释模块实现）。 */
    public interface TypingHook {
        /**
         * 文档插入完成后回调。
         *
         * @param editor       编辑器
         * @param offset       插入位置
         * @param insertedText 插入的文本
         */
        void afterInsert(JavaEditor editor, int offset, String insertedText);
    }

    /** 粘贴图片的扩展钩子。 */
    public interface ImagePasteHook {
        /**
         * @return 是否已经处理（true 表示不再执行默认粘贴）
         */
        boolean onImagePasted(JavaEditor editor, java.awt.Image image);
    }

    private static TypingHook typingHook;
    private static ImagePasteHook imagePasteHook;

    public static void setTypingHook(TypingHook hook) {
        typingHook = hook;
    }

    public static void setImagePasteHook(ImagePasteHook hook) {
        imagePasteHook = hook;
    }

    private final SyntaxHighlighter highlighter;
    private final GroupingUndoManager undoManager = new GroupingUndoManager();
    private final Debouncer highlightDebouncer;
    private final LineNumberGutter gutter;

    private Path file;
    private boolean dirty;
    private boolean suppressHooks;
    private int tabSize = 4;

    private Object currentLineTag;
    private Object bracketTagA;
    private Object bracketTagB;

    private final Highlighter.HighlightPainter currentLinePainter;
    private final Highlighter.HighlightPainter bracketPainter;

    public JavaEditor() {
        this(null, null);
    }

    public JavaEditor(Path file, String content) {
        super(new javax.swing.text.DefaultStyledDocument());
        this.file = file;
        setEditorKit(new javax.swing.text.StyledEditorKit());

        EditorTheme theme = EditorTheme.current();
        this.highlighter = new SyntaxHighlighter((StyledDocument) getDocument(), theme);
        this.currentLinePainter = new LinePainter(theme.dark
                ? new Color(0x32, 0x32, 0x32) : new Color(0xF2, 0xF6, 0xFF));
        this.bracketPainter = new BracketPainter(theme.matchedBracket);

        this.gutter = new LineNumberGutter(this);
        this.highlightDebouncer = new Debouncer(70, new Runnable() {
            @Override
            public void run() {
                rehighlight();
            }
        });

        configureLook(theme);
        installDocumentListener();
        installCaretListener();
        installUndo();
        installTypingBehavior();
        // 关键：把动作表里的快捷键真正装到本组件上（菜单/工具栏/快捷键同一份数据）
        KeymapManager.bind(this);

        setText(content == null ? "" : Texts.normalizeNewlines(content));
        applyTabStops();
        // 打开文件时光标应在开头，否则会直接滚到文末
        setCaretPosition(0);
        this.dirty = false;
        rehighlight();
        updateCurrentLineHighlight();
        updateGutterFont();
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    /**
     * 粘贴：剪贴板里是图片且光标在 QQQ 小节内时，交给魔法注释模块处理；
     * 否则走 Swing 默认粘贴（保证文字复制粘贴永远可用）。
     *
     * <p>早期版本用自定义 {@code TransferHandler} 拦截图片，结果把默认的
     * 文本 transferable 覆盖掉了，导致 Ctrl+C / Ctrl+V 完全失效——这里改成
     * 只在 {@code paste()} 里先探一下剪贴板，安全得多。</p>
     */
    @Override
    public void paste() {
        if (imagePasteHook != null) {
            try {
                java.awt.datatransfer.Transferable transferable = java.awt.Toolkit.getDefaultToolkit()
                        .getSystemClipboard().getContents(null);
                if (transferable != null
                        && transferable.isDataFlavorSupported(java.awt.datatransfer.DataFlavor.imageFlavor)) {
                    Object data = transferable.getTransferData(java.awt.datatransfer.DataFlavor.imageFlavor);
                    if (data instanceof java.awt.Image && imagePasteHook.onImagePasted(this, (java.awt.Image) data)) {
                        return;
                    }
                }
            } catch (Exception e) {
                Log.warn("读取剪贴板图片失败: " + e.getMessage());
            }
        }
        super.paste();
    }

    // ------------------------------------------------------------------ 外观

    private void configureLook(EditorTheme theme) {
        setBackground(theme.background);
        setForeground(theme.foreground);
        setCaretColor(theme.caret);
        setSelectionColor(theme.selection);
        setSelectedTextColor(theme.foreground);
        setFont(EditorTheme.editorFont());
        setMargin(new Insets(6, 8, 6, 8));
        setBorder(null);
        tabSize = Math.max(1, Settings.get().getInt("editor.tab.size", 4));
        setOpaque(true);
        // Tab 键用于缩进而不是切换焦点
        setFocusTraversalKeysEnabled(false);
    }

    /**
     * 安装"输入即处理"的按键：括号/引号自动闭合、右括号跳过、大括号对齐。
     *
     * <p>这些是"字符级"行为，不适合放进动作表（否则 Ctrl+Shift+A 里会多出
     * 七八个没人会搜的条目），直接绑定为编辑器内部动作。</p>
     */
    private void installTypingBehavior() {
        final String pairs = "(){}[]\"'";
        for (int i = 0; i < pairs.length(); i++) {
            final char typed = pairs.charAt(i);
            String key = "typed." + (int) typed;
            getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(typed), key);
            getActionMap().put(key, new AbstractAction() {
                private static final long serialVersionUID = 1L;

                @Override
                public void actionPerformed(java.awt.event.ActionEvent e) {
                    EditorCommands.handleTypedCharacter(JavaEditor.this, typed);
                }
            });
        }
    }

    /** 主题切换时刷新颜色（字体保持）。 */
    public void applyTheme(EditorTheme theme) {
        highlighter.setTheme(theme);
        setBackground(theme.background);
        setForeground(theme.foreground);
        setCaretColor(theme.caret);
        setSelectionColor(theme.selection);
        setSelectedTextColor(theme.foreground);
        rehighlight();
        updateCurrentLineHighlight();
        gutter.repaint();
    }

    private void updateGutterFont() {
        gutter.setFont(EditorTheme.editorFont());
        gutter.revalidate();
    }

    /** 设置字号（Ctrl+滚轮缩放）。 */
    public void setFontSize(int size) {
        int s = Math.max(9, Math.min(48, size));
        java.awt.Font f = getFont().deriveFont((float) s);
        setFont(f);
        gutter.setFont(f);
        Settings.get().setInt("editor.font.size", s);
        applyTabStops();
        revalidate();
    }

    public int getFontSize() {
        return getFont() == null ? Settings.DEFAULT_FONT_SIZE : getFont().getSize();
    }

    private void applyTabStops() {
        int charWidth = getFontMetrics(getFont()).charWidth(' ');
        if (charWidth <= 0) {
            charWidth = 8;
        }
        TabStop[] stops = new TabStop[20];
        for (int i = 0; i < stops.length; i++) {
            stops[i] = new TabStop((i + 1) * tabSize * charWidth, TabStop.ALIGN_LEFT, TabStop.LEAD_NONE);
        }
        SimpleAttributeSet attrs = new SimpleAttributeSet();
        StyleConstants.setTabSet(attrs, new TabSet(stops));
        StyledDocument doc = (StyledDocument) getDocument();
        doc.setParagraphAttributes(0, doc.getLength(), attrs, false);
    }

    public int getTabSize() {
        return tabSize;
    }

    public LineNumberGutter getGutter() {
        return gutter;
    }

    public SyntaxHighlighter getSyntaxHighlighter() {
        return highlighter;
    }

    public int getLineHeight() {
        return Math.max(1, getFontMetrics(getFont()).getHeight());
    }

    /** 一屏大约能显示多少行。 */
    public int getVisibleLineCount() {
        int h = getParent() == null ? getHeight() : getParent().getHeight();
        return Math.max(1, h / getLineHeight());
    }

    // ------------------------------------------------------------------ 文档监听

    private void installDocumentListener() {
        getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                handleChange(e, true);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                handleChange(e, false);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                // 属性变化（语法高亮）不触发脏标记与钩子，避免自激
            }
        });
    }

    private void handleChange(DocumentEvent e, boolean insert) {
        if (!dirty) {
            dirty = true;
            firePropertyChange("dirty", Boolean.FALSE, Boolean.TRUE);
        }
        highlightDebouncer.trigger();
        if (!suppressHooks) {
            EventBus.get().publish(new Events.DocumentChangedEvent(file, dirty));
            if (insert && typingHook != null) {
                try {
                    String inserted = e.getDocument().getText(e.getOffset(), e.getLength());
                    typingHook.afterInsert(this, e.getOffset(), inserted);
                } catch (BadLocationException ex) {
                    Log.warn("读取插入文本失败: " + ex.getMessage());
                }
            }
        }
    }

    /** 让外部（例如一键格式化后）主动刷新。 */
    public void notifyContentReplaced() {
        highlightDebouncer.trigger();
        refireDirty();
    }

    private void refireDirty() {
        if (!dirty) {
            dirty = true;
            firePropertyChange("dirty", Boolean.FALSE, Boolean.TRUE);
        }
        EventBus.get().publish(new Events.DocumentChangedEvent(file, dirty));
    }

    /** 立即执行一次高亮（不等防抖）。 */
    public void rehighlight() {
        highlighter.highlight();
        // 属性是整段替换的，部分平台只会重绘变化区域，
        // 极端情况下表现为"下面一半文字不刷新"，这里主动整块重绘一次。
        repaint();
    }

    public List<Token> getTokens() {
        List<Token> tokens = highlighter.getTokens();
        if (tokens == null) {
            rehighlight();
            tokens = highlighter.getTokens();
        }
        return tokens;
    }

    // ------------------------------------------------------------------ 光标与当前行

    private void installCaretListener() {
        addCaretListener(new CaretListener() {
            @Override
            public void caretUpdate(CaretEvent e) {
                updateCurrentLineHighlight();
                updateBracketHighlight();
                gutter.setCurrentLine(getCaretLine());
                EventBus.get().publish(new Events.CaretMovedEvent(getCaretLine(), getCaretColumn()));
            }
        });
    }

    private void updateCurrentLineHighlight() {
        try {
            Highlighter h = getHighlighter();
            if (currentLineTag != null) {
                h.removeHighlight(currentLineTag);
                currentLineTag = null;
            }
            if (!Settings.get().getBoolean("editor.highlight.currentLine", true)) {
                return;
            }
            String text = getText();
            int caret = getCaretPosition();
            // 注意：这里必须传"行号"，不是偏移量。
            // 早期版本写成 lineEndOffset(text, caret + 1)，把偏移当行号，
            // 结果高亮一直延伸到文件末尾，把下面的代码整片刷成近白色（看起来像"内容没显示"）。
            int line = Texts.lineOfOffset(text, caret);
            int start = Texts.lineStartOffset(text, line);
            int end = Texts.lineEndOffset(text, line);
            if (end <= start) {
                end = Math.min(getDocument().getLength(), start + 1);
            }
            if (end > start) {
                currentLineTag = h.addHighlight(start, end, currentLinePainter);
            }
        } catch (BadLocationException ignored) {
            // 文档正在变化，忽略
        } catch (RuntimeException ignored) {
            // Highlighter 在极端情况下可能拒绝，忽略
        }
    }

    private void updateBracketHighlight() {
        try {
            Highlighter h = getHighlighter();
            if (bracketTagA != null) {
                h.removeHighlight(bracketTagA);
                bracketTagA = null;
            }
            if (bracketTagB != null) {
                h.removeHighlight(bracketTagB);
                bracketTagB = null;
            }
            String text = getText();
            int caret = getCaretPosition();
            int[] pair = BracketMatcher.findPairAt(text, caret, getTokens());
            if (pair != null) {
                bracketTagA = h.addHighlight(pair[0], pair[0] + 1, bracketPainter);
                bracketTagB = h.addHighlight(pair[1], pair[1] + 1, bracketPainter);
            }
        } catch (BadLocationException ignored) {
            // 忽略
        } catch (RuntimeException ignored) {
            // 忽略
        }
    }

    /** 当前行号（1 基）。 */
    public int getCaretLine() {
        return Texts.lineOfOffset(getText(), getCaretPosition());
    }

    /** 当前列号（1 基，按字符计）。 */
    public int getCaretColumn() {
        String text = getText();
        int caret = getCaretPosition();
        int start = Texts.lineStartOffset(text, Texts.lineOfOffset(text, caret));
        return caret - start + 1;
    }

    // ------------------------------------------------------------------ 撤销

    private void installUndo() {
        getDocument().addUndoableEditListener(new UndoableEditListener() {
            @Override
            public void undoableEditHappened(UndoableEditEvent e) {
                undoManager.addEdit(e.getEdit());
            }
        });
    }

    public void undo() {
        if (undoManager.canUndo()) {
            undoManager.undo();
            notifyContentReplaced();
        }
    }

    public void redo() {
        if (undoManager.canRedo()) {
            undoManager.redo();
            notifyContentReplaced();
        }
    }

    public boolean canUndo() {
        return undoManager.canUndo();
    }

    public boolean canRedo() {
        return undoManager.canRedo();
    }

    public GroupingUndoManager getUndoManager() {
        return undoManager;
    }

    // ------------------------------------------------------------------ 编辑原语

    /** 开始一次可整体撤销的复合编辑。 */
    public void beginCompound() {
        undoManager.beginCompound();
    }

    public void endCompound() {
        undoManager.endCompound();
    }

    /** 用文本替换 [start, end) 区间，并把光标放到替换文本末尾。 */
    public void replaceRange(int start, int end, String text) {
        boolean compound = !undoManager.isCompounding();
        if (compound) {
            undoManager.beginCompound();
        }
        try {
            Document doc = getDocument();
            // 防御性收敛：调用方可能持有"稍早"的偏移（例如在文档监听回调里计算），
            // 这里统一夹到当前文档范围内，避免 Invalid remove / bad position。
            int length = doc.getLength();
            int safeStart = Math.max(0, Math.min(start, length));
            int safeEnd = Math.max(safeStart, Math.min(end, length));
            if (safeEnd > safeStart) {
                doc.remove(safeStart, safeEnd - safeStart);
            }
            if (text != null && !text.isEmpty()) {
                doc.insertString(safeStart, text, null);
            }
            int caret = safeStart + (text == null ? 0 : text.length());
            setCaretPosition(Math.max(0, Math.min(caret, doc.getLength())));
        } catch (BadLocationException e) {
            Log.warn("编辑失败: " + e.getMessage());
        } finally {
            if (compound) {
                undoManager.endCompound();
            }
        }
    }

    /** 在当前光标处插入文本（替换选区）。 */
    public void insertText(String text) {
        int start = getSelectionStart();
        int end = getSelectionEnd();
        replaceRange(start, end, text);
    }

    /** 在当前光标处插入文本并把光标移动到文本内指定偏移。 */
    public void insertText(String text, int caretOffsetInText) {
        int start = getSelectionStart();
        replaceRange(start, getSelectionEnd(), text);
        setCaretPosition(Math.min(start + caretOffsetInText, getDocument().getLength()));
    }

    /** 是否允许扩展钩子（程序化插入时临时关闭，避免误触发 QQQ）。 */
    public void setSuppressHooks(boolean suppress) {
        this.suppressHooks = suppress;
    }

    public boolean isSuppressHooks() {
        return suppressHooks;
    }

    /** 全文替换（用于格式化）。 */
    public void replaceAllText(String text) {
        setSuppressHooks(true);
        try {
            replaceRange(0, getDocument().getLength(), text);
        } finally {
            setSuppressHooks(false);
        }
        refireDirty();
    }

    // ------------------------------------------------------------------ 文件状态

    public Path getFile() {
        return file;
    }

    public void setFile(Path file) {
        Path old = this.file;
        this.file = file;
        firePropertyChange("file", old, file);
    }

    public boolean isDirty() {
        return dirty;
    }

    public void setDirty(boolean dirty) {
        boolean old = this.dirty;
        this.dirty = dirty;
        firePropertyChange("dirty", old, dirty);
    }

    public String getSourceText() {
        return getText();
    }

    /** 显示名：文件名或 "未命名"。 */
    public String getDisplayName() {
        return file == null ? "未命名.java" : file.getFileName().toString();
    }

    // ------------------------------------------------------------------ 粘贴图片
    // 说明：不再覆盖 TransferHandler。曾经用自定义 TransferHandler 拦截图片粘贴，
    // 结果 createTransferable 返回 null，Ctrl+C / Ctrl+V 全部失效。
    // 现在图片粘贴在 paste() 里先行探测，文字粘贴完全交给 Swing 默认实现。

    // ------------------------------------------------------------------ 工具提示

    @Override
    public String getToolTipText(MouseEvent event) {
        try {
            int offset = viewToModel(event.getPoint());
            String text = getText();
            if (text.isEmpty()) {
                return null;
            }
            String word = wordAt(text, offset);
            if (word == null) {
                return null;
            }
            String doc = JavaDocs.lookup(word);
            if (doc == null) {
                return null;
            }
            return "<html><b>" + word + "</b><br>" + doc.replace(";", ";<br>") + "</html>";
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String wordAt(String text, int offset) {
        if (offset < 0 || offset >= text.length()) {
            return null;
        }
        int start = offset;
        while (start > 0 && Character.isJavaIdentifierPart(text.charAt(start - 1))) {
            start--;
        }
        int end = offset;
        while (end < text.length() && Character.isJavaIdentifierPart(text.charAt(end))) {
            end++;
        }
        return end > start ? text.substring(start, end) : null;
    }

    // ------------------------------------------------------------------ 跳转

    /** 滚动到指定偏移并把光标放上去。 */
    public void scrollToOffset(int offset) {
        int safe = Math.max(0, Math.min(offset, getDocument().getLength()));
        setCaretPosition(safe);
        try {
            Rectangle r = modelToView(safe);
            if (r != null) {
                Rectangle visible = getVisibleRect();
                if (r.y < visible.y || r.y + r.height > visible.y + visible.height) {
                    scrollRectToVisible(new Rectangle(0, Math.max(0, r.y - visible.height / 3),
                            Math.max(1, visible.width), r.height));
                }
            }
        } catch (BadLocationException ignored) {
            // 忽略
        }
    }

    // ------------------------------------------------------------------ 绘制器

    /** 当前行背景。 */
    private static final class LinePainter extends DefaultHighlighter.DefaultHighlightPainter {
        LinePainter(Color color) {
            super(color);
        }

        @Override
        public void paint(Graphics g, int p0, int p1, Shape bounds, JTextComponent c) {
            try {
                Rectangle r0 = c.modelToView(p0);
                if (r0 == null) {
                    return;
                }
                // 只画"一行"的高度：即使 p0/p1 跨行（例如空行给出 +1 的冗余），
                // 也绝不向下方多刷，避免盖住后续代码。
                int lineHeight = c.getFontMetrics(c.getFont()).getHeight();
                int width = Math.max(0, c.getWidth() - c.getInsets().right);
                g.setColor(getColor());
                g.fillRect(0, r0.y, width, lineHeight);
            } catch (BadLocationException ignored) {
                // 忽略
            }
        }
    }

    /** 括号匹配高亮。 */
    private static final class BracketPainter extends DefaultHighlighter.DefaultHighlightPainter {
        BracketPainter(Color color) {
            super(color);
        }
    }

    // ------------------------------------------------------------------ 尺寸

    /**
     * 给滚动面板一个稳定的"建议视口尺寸"。
     *
     * <p>这是解决"分隔条被超长文本撑得拖不动"的<b>正确</b>位置：
     * {@link JTextPane} 实现了 {@link javax.swing.Scrollable}，
     * {@code JScrollPane} 的首选尺寸来自本方法，而不是 {@code getPreferredSize()}。</p>
     *
     * <p>反例（曾经踩过）：把 {@code getPreferredSize()} 固定成 560×320，
     * 会让文本视图高度只有 320px —— 只排版到十几行，下面的内容既不显示也不能滚动，
     * 表现为"第 16 行以下全空白"。</p>
     */
    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(560, 320);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(80, 40);
    }
}
