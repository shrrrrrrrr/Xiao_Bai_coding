package com.xiaobai.ide.core;

import javax.swing.KeyStroke;
import java.util.function.BooleanSupplier;

/**
 * 一个 IDE 动作（菜单项 / 工具栏按钮 / 快捷键 / 命令面板条目都复用它）。
 *
 * <p>把"动作"做成数据而不是到处写 {@code AbstractAction}，好处是：</p>
 * <ul>
 *   <li>菜单、工具栏、快捷键、Ctrl+Shift+A 动作搜索共用同一份定义，不会出现
 *       "菜单里有、快捷键没绑"的不一致；</li>
 *   <li>键位集中在一处声明，方便对照 IntelliJ IDEA 默认键位表做答辩演示。</li>
 * </ul>
 */
public final class IdeAction {

    /** 唯一标识，例如 {@code editor.comment.line}。 */
    public final String id;
    /** 菜单/搜索中显示的名称。 */
    public final String title;
    /** 分组（文件、编辑、代码、运行……），用于菜单与搜索结果的归类。 */
    public final String group;
    /** 键位描述，例如 {@code Ctrl+/}；无快捷键时为 null。 */
    public final String keyText;
    /** 实际绑定的按键（由 {@link KeyStrokes#parse(String)} 生成）。 */
    public final KeyStroke keyStroke;
    /** 动作主体。 */
    public final Runnable body;
    /** 是否可用（菜单置灰、快捷键忽略）。 */
    public final BooleanSupplier enabled;

    public IdeAction(String id, String title, String group, String keyText,
                     Runnable body, BooleanSupplier enabled) {
        this.id = id;
        this.title = title;
        this.group = group;
        this.keyText = keyText;
        this.keyStroke = keyText == null ? null : KeyStrokes.parse(keyText);
        this.body = body;
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled == null || enabled.getAsBoolean();
    }

    public void run() {
        if (isEnabled()) {
            body.run();
        }
    }

    @Override
    public String toString() {
        return title + (keyText == null ? "" : " (" + keyText + ")");
    }
}
