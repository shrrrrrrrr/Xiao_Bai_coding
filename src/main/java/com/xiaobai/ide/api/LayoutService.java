package com.xiaobai.ide.api;

/**
 * 【对接接口 · 布局协调】由负责"工作空间布局"的同学（C 模块）实现，可选。
 *
 * <p>如果对方已经有 {@code WorkspaceManager} 这类持有 {@code JSplitPane} 的对象，
 * 让它实现本接口，IDE 的"视图"菜单、{@code Alt+1}/{@code Alt+4}/{@code Alt+9}
 * 就会调用到它，而不是各改各的分隔条。</p>
 *
 * <p>注意方向：<b>布局接口由 IDE 调用，打开文件的方向相反</b>——
 * 资源管理器选中文件后应通过 {@link ProjectExplorerService#addSelectionListener}
 * 通知 IDE，由 IDE 决定是否打开。</p>
 *
 * <h3>接入方式</h3>
 * <pre>
 * ServiceRegistry.get().register(LayoutService.class, new MyWorkspaceManager(...));
 * </pre>
 *
 * <p>未注册时 IDE 使用自己的分割布局，功能不受影响。</p>
 */
public interface LayoutService {

    /** 显示/隐藏项目视图（左侧）。 */
    void setProjectViewVisible(boolean visible);

    boolean isProjectViewVisible();

    /** 显示/隐藏底部工具窗口（终端/控制台）。 */
    void setToolWindowVisible(boolean visible);

    boolean isToolWindowVisible();

    /** 显示/隐藏右侧实验文档侧边栏。 */
    void setSidebarVisible(boolean visible);

    boolean isSidebarVisible();

    /**
     * 一次性设置主要分隔位置。
     *
     * @param projectWidth     左侧项目视图宽度（像素，0 表示收起）
     * @param toolWindowHeight 底部工具窗口高度（像素，0 表示收起）
     */
    void setDividerPositions(int projectWidth, int toolWindowHeight);
}
