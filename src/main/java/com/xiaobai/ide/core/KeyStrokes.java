package com.xiaobai.ide.core;

import javax.swing.KeyStroke;

/**
 * 把 {@code "Ctrl+Shift+F"} 这类易读写法解析成 {@link KeyStroke}。
 *
 * <p>支持：Ctrl / Control、Shift、Alt、Meta（Cmd）、⌘，以及
 * {@code F1..F12}、{@code Enter}、{@code Tab}、{@code Esc}、{@code Space}、
 * {@code Up/Down/Left/Right}、{@code Home/End}、{@code PageUp/PageDown}、
 * {@code Delete/Backspace}、{@code Insert}、{@code , . / ; ' [ ] - = `} 等。
 * 单字符键（如 {@code /}、{@code [}）会生成"按下该字符"的事件，
 * 以便绑定在 {@code KEY_PRESSED} 之外也能工作。</p>
 */
public final class KeyStrokes {

    private KeyStrokes() {
    }

    public static KeyStroke parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        String s = text.trim();
        int modifiers = 0;
        // 逐段剥离修饰键
        boolean changed = true;
        while (changed) {
            changed = false;
            String lower = s.toLowerCase();
            if (lower.startsWith("ctrl+") || lower.startsWith("control+")) {
                modifiers |= java.awt.event.InputEvent.CTRL_DOWN_MASK;
                s = s.substring(s.indexOf('+') + 1);
                changed = true;
            } else if (lower.startsWith("shift+")) {
                modifiers |= java.awt.event.InputEvent.SHIFT_DOWN_MASK;
                s = s.substring(s.indexOf('+') + 1);
                changed = true;
            } else if (lower.startsWith("alt+")) {
                modifiers |= java.awt.event.InputEvent.ALT_DOWN_MASK;
                s = s.substring(s.indexOf('+') + 1);
                changed = true;
            } else if (lower.startsWith("meta+") || lower.startsWith("cmd+") || s.startsWith("⌘")) {
                modifiers |= java.awt.event.InputEvent.META_DOWN_MASK;
                int idx = s.indexOf('+');
                s = idx >= 0 ? s.substring(idx + 1) : s.replace("⌘", "");
                changed = true;
            }
        }
        Integer keyCode = virtualKey(s);
        if (keyCode != null) {
            return KeyStroke.getKeyStroke(keyCode.intValue(), modifiers);
        }
        if (s.length() == 1) {
            char c = s.charAt(0);
            if (modifiers != 0) {
                // 带修饰键时必须绑定"按下"事件：KEY_TYPED 事件不携带 Ctrl/Alt
                Integer vk = charToVirtualKey(c);
                if (vk != null) {
                    return KeyStroke.getKeyStroke(vk.intValue(), modifiers);
                }
            }
            if (Character.isLetter(c)) {
                return KeyStroke.getKeyStroke(Character.toUpperCase(c), modifiers);
            }
            if (Character.isDigit(c)) {
                return KeyStroke.getKeyStroke(c, modifiers);
            }
            // 无修饰键的标点：用 typed 事件绑定（与 JTextPane 的输入拦截一致）
            return KeyStroke.getKeyStroke(c);
        }
        return KeyStroke.getKeyStroke(s);
    }

    /** 常见标点对应的虚拟键码，用于构造带修饰键的"按下"事件。 */
    private static Integer charToVirtualKey(char c) {
        switch (c) {
            case '/':
                return java.awt.event.KeyEvent.VK_SLASH;
            case '\\':
                return java.awt.event.KeyEvent.VK_BACK_SLASH;
            case '.':
                return java.awt.event.KeyEvent.VK_PERIOD;
            case ',':
                return java.awt.event.KeyEvent.VK_COMMA;
            case ';':
                return java.awt.event.KeyEvent.VK_SEMICOLON;
            case '=':
                return java.awt.event.KeyEvent.VK_EQUALS;
            case '-':
                return java.awt.event.KeyEvent.VK_MINUS;
            case '`':
                return java.awt.event.KeyEvent.VK_BACK_QUOTE;
            case '[':
                return java.awt.event.KeyEvent.VK_OPEN_BRACKET;
            case ']':
                return java.awt.event.KeyEvent.VK_CLOSE_BRACKET;
            case '\'':
                return java.awt.event.KeyEvent.VK_QUOTE;
            case ' ':
                return java.awt.event.KeyEvent.VK_SPACE;
            case '1':
                return java.awt.event.KeyEvent.VK_1;
            case '2':
                return java.awt.event.KeyEvent.VK_2;
            case '3':
                return java.awt.event.KeyEvent.VK_3;
            case '4':
                return java.awt.event.KeyEvent.VK_4;
            case '5':
                return java.awt.event.KeyEvent.VK_5;
            case '6':
                return java.awt.event.KeyEvent.VK_6;
            case '7':
                return java.awt.event.KeyEvent.VK_7;
            case '8':
                return java.awt.event.KeyEvent.VK_8;
            case '9':
                return java.awt.event.KeyEvent.VK_9;
            case '0':
                return java.awt.event.KeyEvent.VK_0;
            default:
                return null;
        }
    }

    private static Integer virtualKey(String token) {
        String t = token.toUpperCase();
        if (t.matches("F([1-9]|1[0-2])")) {
            int n = Integer.parseInt(t.substring(1));
            return java.awt.event.KeyEvent.VK_F1 + (n - 1);
        }
        if ("ENTER".equals(t) || "RETURN".equals(t)) {
            return java.awt.event.KeyEvent.VK_ENTER;
        }
        if ("TAB".equals(t)) {
            return java.awt.event.KeyEvent.VK_TAB;
        }
        if ("ESC".equals(t) || "ESCAPE".equals(t)) {
            return java.awt.event.KeyEvent.VK_ESCAPE;
        }
        if ("SPACE".equals(t)) {
            return java.awt.event.KeyEvent.VK_SPACE;
        }
        if ("UP".equals(t)) {
            return java.awt.event.KeyEvent.VK_UP;
        }
        if ("DOWN".equals(t)) {
            return java.awt.event.KeyEvent.VK_DOWN;
        }
        if ("LEFT".equals(t)) {
            return java.awt.event.KeyEvent.VK_LEFT;
        }
        if ("RIGHT".equals(t)) {
            return java.awt.event.KeyEvent.VK_RIGHT;
        }
        if ("HOME".equals(t)) {
            return java.awt.event.KeyEvent.VK_HOME;
        }
        if ("END".equals(t)) {
            return java.awt.event.KeyEvent.VK_END;
        }
        if ("PAGEUP".equals(t) || "PGUP".equals(t)) {
            return java.awt.event.KeyEvent.VK_PAGE_UP;
        }
        if ("PAGEDOWN".equals(t) || "PGDN".equals(t)) {
            return java.awt.event.KeyEvent.VK_PAGE_DOWN;
        }
        if ("DELETE".equals(t) || "DEL".equals(t)) {
            return java.awt.event.KeyEvent.VK_DELETE;
        }
        if ("BACKSPACE".equals(t)) {
            return java.awt.event.KeyEvent.VK_BACK_SPACE;
        }
        if ("INSERT".equals(t)) {
            return java.awt.event.KeyEvent.VK_INSERT;
        }
        return null;
    }

    /** 反查：把 KeyStroke 显示成 {@code Ctrl+Shift+F} 的形式。 */
    public static String format(KeyStroke ks) {
        if (ks == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int mods = ks.getModifiers();
        if ((mods & java.awt.event.InputEvent.CTRL_DOWN_MASK) != 0) {
            sb.append("Ctrl+");
        }
        if ((mods & java.awt.event.InputEvent.ALT_DOWN_MASK) != 0) {
            sb.append("Alt+");
        }
        if ((mods & java.awt.event.InputEvent.SHIFT_DOWN_MASK) != 0) {
            sb.append("Shift+");
        }
        if ((mods & java.awt.event.InputEvent.META_DOWN_MASK) != 0) {
            sb.append("Meta+");
        }
        int code = ks.getKeyCode();
        if (code == java.awt.event.KeyEvent.VK_UNDEFINED) {
            sb.append(ks.getKeyChar());
        } else {
            sb.append(java.awt.event.KeyEvent.getKeyText(code));
        }
        return sb.toString();
    }
}
