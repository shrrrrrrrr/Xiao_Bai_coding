package com.xiaobai.ide.ui;

/**
 * 自绘/硬编码颜色的面板实现本接口，即可跟随全局深浅主题切换。
 *
 * <p>Swing 的 {@code UIManager} 只能影响"标准组件"（JPanel、JTable、JTree…），
 * 而本项目里很多面板在构造时就把颜色写死了（工具窗口标题、卡片背景等）。
 * {@link Theme#refreshTree(java.awt.Component)} 会遍历整棵组件树，遇到本接口
 * 的实现就调用 {@link #applyTheme(boolean)}，从而做到"一处切换、全局生效"。</p>
 */
public interface Themed {

    /**
     * 应用主题。
     *
     * @param dark true 为深色（Darcula 风格），false 为浅色（IDEA Light）
     */
    void applyTheme(boolean dark);
}
