package com.xiaobai.ide.api;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * 【对接接口 · 运行与调试】由"运行/调试"模块的同学实现。
 *
 * <p>编辑器核心提供"运行当前文件"（Shift+F10）、"调试当前文件"（Shift+F9）、"停止"（Ctrl+F2）
 * 三个入口，把 {@link RunConfiguration} 交给该模块；具体如何编译、启动 JVM、挂接调试器
 * （JDWP）由该模块实现。</p>
 *
 * <h3>接入方式</h3>
 * <pre>
 * ServiceRegistry.get().register(RunDebugService.class, new MyRunDebugService());
 * </pre>
 */
public interface RunDebugService {

    /** 运行状态。 */
    enum State {
        /** 空闲。 */
        IDLE,
        /** 正在运行。 */
        RUNNING,
        /** 正在调试。 */
        DEBUGGING
    }

    /**
     * 一次运行的配置。由编辑器核心根据当前文件推断后传入。
     */
    final class RunConfiguration {
        /** 项目根目录。 */
        public final Path projectRoot;
        /** 当前文件（可能为 null）。 */
        public final Path file;
        /** 主类名（含包名），可能为 null（由运行模块自行推断）。 */
        public final String mainClass;
        /** 工作目录。 */
        public final Path workingDirectory;
        /** 程序参数（可为空字符串）。 */
        public final String programArguments;

        public RunConfiguration(Path projectRoot, Path file, String mainClass,
                                Path workingDirectory, String programArguments) {
            this.projectRoot = projectRoot;
            this.file = file;
            this.mainClass = mainClass;
            this.workingDirectory = workingDirectory;
            this.programArguments = programArguments == null ? "" : programArguments;
        }

        @Override
        public String toString() {
            return "RunConfiguration{mainClass=" + mainClass + ", file=" + file + "}";
        }
    }

    /** 运行。 */
    void run(RunConfiguration configuration);

    /** 调试。 */
    void debug(RunConfiguration configuration);

    /** 停止当前运行/调试。 */
    void stop();

    /** 当前状态。 */
    State getState();

    /** 状态变化监听（用于刷新工具栏按钮可用性）。 */
    void addStateListener(Consumer<State> listener);

    void removeStateListener(Consumer<State> listener);

    /** 该模块识别到的主类列表（用于"运行"下拉框），可为空列表。 */
    List<String> listMainClasses(Path projectRoot);
}
