package com.xiaobai.ide.editor.completion;

import com.xiaobai.ide.core.Texts;
import com.xiaobai.ide.editor.JavaEditor;
import com.xiaobai.ide.editor.lang.JavaLexer;
import com.xiaobai.ide.editor.lang.Token;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 内置的 Java 补全：关键字 + 常用类型 + 当前文件里出现过的标识符。
 *
 * <p>它不追求 IDEA 那种基于类型系统的智能补全（那需要完整的 PSI 与索引），
 * 但足以支撑课堂演示：在文件内输入 {@code Str} 能补出 {@code String}，
 * 输入 {@code syso} 能补出 {@code System.out.println()}，输入自己定义的
 * 变量名也能补出来。</p>
 */
public final class JavaCompletionProvider implements CompletionProvider {

    private static final String[] KEYWORDS = {
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class",
            "continue", "default", "do", "double", "else", "enum", "extends", "final", "finally",
            "float", "for", "if", "implements", "import", "instanceof", "int", "interface", "long",
            "new", "package", "private", "protected", "public", "return", "short", "static",
            "super", "switch", "synchronized", "this", "throw", "throws", "try", "void", "volatile",
            "while", "true", "false", "null", "var", "record"
    };

    private static final String[] TYPES = {
            "String", "StringBuilder", "Integer", "Double", "Boolean", "Character", "Object",
            "ArrayList", "LinkedList", "HashMap", "TreeMap", "HashSet", "TreeSet", "List", "Map",
            "Set", "Queue", "Deque", "Arrays", "Collections", "Objects", "Optional", "Math",
            "System", "Scanner", "File", "Files", "Paths", "Path", "IOException", "Exception",
            "RuntimeException", "Thread", "Runnable", "Comparator", "Iterator", "Iterable",
            "JFrame", "JPanel", "JButton", "JLabel", "JTextField", "JTextArea", "Graphics",
            "Color", "Font", "ActionListener", "Timer", "SwingUtilities"
    };

    /** 常用"缩写 → 展开"（IntelliJ 的 live template 风格）。 */
    private static final String[][] SNIPPETS = {
            {"sout", "System.out.println()", "打印到控制台"},
            {"souf", "System.out.printf(\"\", )", "格式化输出"},
            {"psvm", "public static void main(String[] args) {\n    \n}", "main 方法"},
            {"main", "public static void main(String[] args) {\n    \n}", "main 方法"},
            {"fori", "for (int i = 0; i < ; i++) {\n    \n}", "计数循环"},
            {"foreach", "for (String item : list) {\n    \n}", "增强 for 循环"},
            {"ifn", "if (obj != null) {\n    \n}", "空判断"},
            {"tryc", "try {\n    \n} catch (Exception e) {\n    e.printStackTrace();\n}", "try-catch"},
            {"getset", "public int getValue() {\n    return value;\n}\n\npublic void setValue(int value) {\n    this.value = value;\n}", "getter/setter"},
            {"ctor", "public ClassName() {\n    \n}", "构造函数"},
            {"implements", "implements Runnable", "实现接口"},
            {"thrownew", "throw new IllegalArgumentException(\"\");", "抛异常"}
    };

    @Override
    public List<CompletionItem> collect(JavaEditor editor, String prefix) {
        List<CompletionItem> items = new ArrayList<CompletionItem>();
        Set<String> seen = new HashSet<String>();

        for (String keyword : KEYWORDS) {
            if (seen.add(keyword)) {
                items.add(new CompletionItem(keyword, keyword, "关键字", CompletionItem.Kind.KEYWORD));
            }
        }
        for (String type : TYPES) {
            if (seen.add(type)) {
                items.add(new CompletionItem(type, type, "类型", CompletionItem.Kind.TYPE));
            }
        }
        // 文件内出现过的标识符（变量名、方法名、类名）
        String text = editor.getText();
        List<Token> tokens = JavaLexer.tokenize(text);
        Set<String> identifiers = new LinkedHashSet<String>();
        for (Token token : tokens) {
            if (token.type == com.xiaobai.ide.editor.lang.TokenType.IDENTIFIER) {
                String word = text.substring(token.start, token.end);
                if (word.length() >= 2 && !identifiers.contains(word)) {
                    identifiers.add(word);
                }
            }
        }
        for (String id : identifiers) {
            if (seen.add(id)) {
                items.add(new CompletionItem(id, id, "当前文件", CompletionItem.Kind.FIELD));
            }
        }
        for (String[] snippet : SNIPPETS) {
            String key = snippet[0];
            if (seen.add(key)) {
                int caretOffset = snippet[1].indexOf('(') + 1;
                if (caretOffset <= 0) {
                    caretOffset = snippet[1].length();
                }
                // 只对含占位空括号的模板把光标放进去
                boolean hasEmptyParen = snippet[1].contains("()") || snippet[1].contains("( )")
                        || snippet[1].contains("\"\"") || snippet[1].contains("(int i");
                items.add(new CompletionItem(snippet[1], key, snippet[2], CompletionItem.Kind.SNIPPET,
                        hasEmptyParen ? -1 : caretOffset));
            }
        }
        return items;
    }

    /** 关键字列表（自检用）。 */
    public static List<String> keywords() {
        return new ArrayList<String>(Arrays.asList(KEYWORDS));
    }

    /** 取光标处的前缀（向后找标识符开头）。 */
    public static String prefixAt(JavaEditor editor) {
        String text = editor.getText();
        int caret = editor.getSelectionStart();
        int start = caret;
        while (start > 0 && Character.isJavaIdentifierPart(text.charAt(start - 1))) {
            start--;
        }
        return text.substring(start, Math.min(caret, text.length()));
    }

    /** 判断光标前是否是"."（用于成员补全场景）。 */
    public static boolean afterDot(JavaEditor editor) {
        String text = editor.getText();
        int caret = editor.getSelectionStart();
        return caret > 0 && Texts.nvl(text, "").charAt(caret - 1) == '.';
    }
}
