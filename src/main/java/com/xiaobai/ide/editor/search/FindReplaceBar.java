package com.xiaobai.ide.editor.search;

import com.xiaobai.ide.editor.JavaEditor;
import com.xiaobai.ide.editor.theme.EditorTheme;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Highlighter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * 编辑器顶部的查找/替换栏（Ctrl+F / Ctrl+R）。
 *
 * <p>支持：普通文本与正则、区分大小写、全部高亮、回车下一个、替换当前/全部。</p>
 */
public final class FindReplaceBar extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JTextField findField = new JTextField(22);
    private final JTextField replaceField = new JTextField(22);
    private final JCheckBox caseSensitive = new JCheckBox("区分大小写");
    private final JCheckBox regex = new JCheckBox("正则");
    private final JLabel status = new JLabel(" ");
    private final JButton closeButton = new JButton("×");
    private final JPanel replaceRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));

    private JavaEditor editor;
    private boolean replaceMode;
    private final List<Object> highlightTags = new ArrayList<Object>();
    private final Highlighter.HighlightPainter allPainter =
            new DefaultHighlighter.DefaultHighlightPainter(new Color(0xFF, 0xF2, 0x9E));
    private final Highlighter.HighlightPainter currentPainter =
            new DefaultHighlighter.DefaultHighlightPainter(new Color(0xFF, 0xC1, 0x07));

    public FindReplaceBar() {
        setLayout(new BorderLayout());
        setBackground(new Color(0xF2, 0xF4, 0xF7));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xD6, 0xDC, 0xE4)),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        Font ui = EditorTheme.uiFont(Font.PLAIN, 12);
        Font mono = new Font("Consolas", Font.PLAIN, 12);

        JPanel topRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        topRow.setOpaque(false);
        JLabel findLabel = new JLabel("查找");
        findLabel.setFont(ui);
        topRow.add(findLabel);
        findField.setFont(mono);
        topRow.add(findField);

        JButton prev = smallButton("上一个");
        JButton next = smallButton("下一个");
        prev.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                findPrevious();
            }
        });
        next.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                findNext();
            }
        });
        topRow.add(prev);
        topRow.add(next);

        caseSensitive.setFont(ui);
        caseSensitive.setOpaque(false);
        regex.setFont(ui);
        regex.setOpaque(false);
        topRow.add(caseSensitive);
        topRow.add(regex);

        status.setFont(ui);
        status.setForeground(new Color(0x77, 0x77, 0x77));
        topRow.add(status);

        closeButton.setFont(ui);
        closeButton.setFocusable(false);
        closeButton.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        closeButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                close();
            }
        });
        topRow.add(Box.createHorizontalStrut(6));
        topRow.add(closeButton);

        add(topRow, BorderLayout.NORTH);

        JLabel replaceLabel = new JLabel("替换");
        replaceLabel.setFont(ui);
        replaceField.setFont(mono);
        replaceRow.setOpaque(false);
        replaceRow.add(replaceLabel);
        replaceRow.add(replaceField);
        JButton replaceOne = smallButton("替换");
        replaceOne.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                replaceCurrent();
            }
        });
        JButton replaceAll = smallButton("全部替换");
        replaceAll.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                replaceAll();
            }
        });
        replaceRow.add(replaceOne);
        replaceRow.add(replaceAll);
        add(replaceRow, BorderLayout.CENTER);

        // 输入即搜索
        findField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshHighlights();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshHighlights();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshHighlights();
            }
        });
        caseSensitive.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshHighlights();
            }
        });
        regex.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshHighlights();
            }
        });

        // Esc 关闭
        findField.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                findNext();
            }
        });
        replaceField.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                replaceCurrent();
            }
        });
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ESCAPE"), "close-find");
        getActionMap().put("close-find", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                close();
            }
        });
        setVisible(false);
        setPreferredSize(new Dimension(100, 62));
    }

    private JButton smallButton(String text) {
        JButton button = new JButton(text);
        button.setFont(EditorTheme.uiFont(Font.PLAIN, 12));
        button.setFocusable(false);
        button.setMargin(new java.awt.Insets(1, 8, 1, 8));
        return button;
    }

    // ------------------------------------------------------------------ 打开/关闭

    public void open(JavaEditor target, boolean withReplace) {
        this.editor = target;
        this.replaceMode = withReplace;
        replaceRow.setVisible(withReplace);
        setVisible(true);
        // 若编辑器有选中内容，自动填入
        String selected = target.getSelectedText();
        if (selected != null && !selected.isEmpty() && !selected.contains("\n")) {
            findField.setText(selected);
        }
        refreshHighlights();
        revalidate();
        if (withReplace) {
            findField.requestFocusInWindow();
        } else {
            findField.requestFocusInWindow();
            findField.selectAll();
        }
    }

    public void close() {
        setVisible(false);
        clearHighlights();
        if (editor != null) {
            editor.requestFocusInWindow();
        }
    }

    public void toggleReplace(JavaEditor target) {
        if (!isVisible() || editor != target) {
            open(target, true);
            return;
        }
        replaceMode = !replaceMode;
        replaceRow.setVisible(replaceMode);
        revalidate();
        repaint();
    }

    public boolean isReplaceMode() {
        return replaceMode;
    }

    public JavaEditor getEditor() {
        return editor;
    }

    public void setEditor(JavaEditor editor) {
        this.editor = editor;
    }

    // ------------------------------------------------------------------ 搜索

    private Pattern buildPattern() {
        String query = findField.getText();
        if (query == null || query.isEmpty()) {
            return null;
        }
        try {
            int flags = caseSensitive.isSelected() ? 0 : Pattern.CASE_INSENSITIVE;
            String expr = regex.isSelected() ? query : Pattern.quote(query);
            return Pattern.compile(expr, flags);
        } catch (PatternSyntaxException e) {
            status.setText("正则语法错误");
            return null;
        }
    }

    private List<int[]> findAll(Pattern pattern) {
        List<int[]> matches = new ArrayList<int[]>();
        if (editor == null || pattern == null) {
            return matches;
        }
        String text = editor.getText();
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            matches.add(new int[]{m.start(), m.end()});
            if (matches.size() > 5000) {
                break;
            }
        }
        return matches;
    }

    private void refreshHighlights() {
        clearHighlights();
        if (editor == null) {
            return;
        }
        Pattern pattern = buildPattern();
        List<int[]> matches = findAll(pattern);
        Highlighter highlighter = editor.getHighlighter();
        for (int[] match : matches) {
            try {
                highlightTags.add(highlighter.addHighlight(match[0], match[1], allPainter));
            } catch (BadLocationException ignored) {
                // 忽略
            }
        }
        status.setText(matches.isEmpty() ? "无匹配" : matches.size() + " 处");
    }

    private void clearHighlights() {
        if (editor == null) {
            highlightTags.clear();
            return;
        }
        Highlighter highlighter = editor.getHighlighter();
        for (Object tag : highlightTags) {
            highlighter.removeHighlight(tag);
        }
        highlightTags.clear();
    }

    /** 查找下一个（回车键也走这里）。 */
    public void findNext() {
        if (editor == null) {
            return;
        }
        Pattern pattern = buildPattern();
        if (pattern == null) {
            return;
        }
        String text = editor.getText();
        int from = editor.getSelectionEnd();
        Matcher m = pattern.matcher(text);
        if (m.find(Math.min(from, text.length()))) {
            select(m.start(), m.end());
        } else if (m.find(0)) {
            select(m.start(), m.end());
        } else {
            status.setText("无匹配");
        }
    }

    public void findPrevious() {
        if (editor == null) {
            return;
        }
        Pattern pattern = buildPattern();
        if (pattern == null) {
            return;
        }
        String text = editor.getText();
        int before = editor.getSelectionStart();
        List<int[]> matches = findAll(pattern);
        int target = -1;
        for (int[] match : matches) {
            if (match[1] <= before) {
                target = match[0];
            } else {
                break;
            }
        }
        if (target < 0 && !matches.isEmpty()) {
            target = matches.get(matches.size() - 1)[0];
        }
        if (target >= 0) {
            Pattern p = pattern;
            Matcher m = p.matcher(text);
            if (m.find(target)) {
                select(m.start(), m.end());
            }
        } else {
            status.setText("无匹配");
        }
    }

    private void select(int start, int end) {
        editor.setCaretPosition(end);
        editor.select(start, end);
        editor.scrollToOffset(start);
        // 当前匹配用更深的颜色标记
        try {
            Object tag = editor.getHighlighter().addHighlight(start, end, currentPainter);
            highlightTags.add(tag);
        } catch (BadLocationException ignored) {
            // 忽略
        }
    }

    // ------------------------------------------------------------------ 替换

    public void replaceCurrent() {
        if (editor == null) {
            return;
        }
        int start = editor.getSelectionStart();
        int end = editor.getSelectionEnd();
        if (start == end) {
            findNext();
            return;
        }
        String replacement = replaceField.getText();
        editor.beginCompound();
        try {
            editor.replaceRange(start, end, replacement);
        } finally {
            editor.endCompound();
        }
        refreshHighlights();
        findNext();
    }

    public void replaceAll() {
        if (editor == null) {
            return;
        }
        Pattern pattern = buildPattern();
        if (pattern == null) {
            return;
        }
        String text = editor.getText();
        Matcher m = pattern.matcher(text);
        String replacement = replaceField.getText();
        StringBuilder sb = new StringBuilder();
        int last = 0;
        int count = 0;
        while (m.find()) {
            sb.append(text, last, m.start());
            String rep = regex.isSelected()
                    ? replaceWithGroups(text.substring(m.start(), m.end()), pattern, replacement)
                    : replacement;
            sb.append(rep);
            last = m.end();
            count++;
        }
        sb.append(text.substring(last));
        if (count > 0) {
            editor.replaceAllText(sb.toString());
            status.setText("已替换 " + count + " 处");
            refreshHighlights();
        } else {
            status.setText("无匹配");
        }
    }

    private static String replaceWithGroups(String matched, Pattern pattern, String replacement) {
        Matcher m = pattern.matcher(matched);
        if (m.matches()) {
            try {
                return m.replaceFirst(replacement);
            } catch (RuntimeException e) {
                return replacement;
            }
        }
        return replacement;
    }

    /** 焦点回到查找框。 */
    public void focusFindField() {
        findField.requestFocusInWindow();
        findField.selectAll();
    }

    /** 供外部（F3）复用上一次查询。 */
    public String getQuery() {
        return findField.getText();
    }

    /** 跟随全局深浅主题。 */
    public void applyTheme(boolean dark) {
        java.awt.Color bg = dark ? new java.awt.Color(0x3C, 0x3F, 0x41) : new java.awt.Color(0xF2, 0xF4, 0xF7);
        java.awt.Color fg = dark ? new java.awt.Color(0xC9, 0xD1, 0xD9) : new java.awt.Color(0x1F, 0x23, 0x28);
        java.awt.Color line = dark ? new java.awt.Color(0x29, 0x2B, 0x2D) : new java.awt.Color(0xD6, 0xDC, 0xE4);
        setBackground(bg);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, line),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        findField.setBackground(dark ? new java.awt.Color(0x2B, 0x2B, 0x2B) : java.awt.Color.WHITE);
        findField.setForeground(fg);
        findField.setCaretColor(fg);
        replaceField.setBackground(dark ? new java.awt.Color(0x2B, 0x2B, 0x2B) : java.awt.Color.WHITE);
        replaceField.setForeground(fg);
        replaceField.setCaretColor(fg);
        status.setForeground(dark ? new java.awt.Color(0x8B, 0x95, 0x9F) : new java.awt.Color(0x77, 0x77, 0x77));
        caseSensitive.setForeground(fg);
        regex.setForeground(fg);
        closeButton.setForeground(fg);
        closeButton.setBackground(bg);
        repaint();
    }
}
