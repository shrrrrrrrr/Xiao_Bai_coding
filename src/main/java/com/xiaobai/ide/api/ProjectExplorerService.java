package com.xiaobai.ide.api;

import javax.swing.JComponent;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * 【对接接口 · 资源管理器（项目视图）】由"资源管理器"模块的同学实现。
 *
 * <p>编辑器核心需要通过它获得项目根、用户选中的文件，并在"另存/新建/定位"时请求刷新或定位。
 * 资源管理器内部使用什么模型（JTree、自绘列表、懒加载）由该模块决定。</p>
 *
 * <h3>接入方式</h3>
 * <pre>
 * ServiceRegistry.get().register(ProjectExplorerService.class, new MyProjectExplorer());
 * </pre>
 */
public interface ProjectExplorerService {

    /** 打开一个项目根目录。 */
    void openProject(Path root);

    /** 当前项目根，未打开时为 null。 */
    Path getProjectRoot();

    /** 当前在资源管理器中选中的文件/目录，可能为 null。 */
    Path getSelectedPath();

    /** 重新扫描项目（文件系统有变化时调用）。 */
    void refresh();

    /** 在资源管理器中展开并选中某个文件（例如编辑器切换标签时反向定位）。 */
    void revealFile(Path file);

    /**
     * 监听"用户在资源管理器中选中文件"事件。
     * 编辑器核心据此打开文件；同一 listener 只注册一次。
     */
    void addSelectionListener(Consumer<Path> listener);

    void removeSelectionListener(Consumer<Path> listener);

    /** 资源管理器面板组件，宿主会放入左侧工具窗口。 */
    JComponent getComponent();
}
