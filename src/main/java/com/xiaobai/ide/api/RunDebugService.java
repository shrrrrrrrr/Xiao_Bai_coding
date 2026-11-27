package com.xiaobai.ide.api;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * 【对接接口 · 运行与调试】由"运行/调试"模块的同学（D 模块）实现。
 *
 * <p>编辑器核心把 {@link RunConfiguration} 交给该模块；具体如何编译、启动 JVM、
 * 挂接调试器（JDWP）由该模块实现。</p>
 *
 * <h3>与 D 模块现有类的一一对应</h3>
 * <pre>
 * JavaRunService.run(sources, outputDir, mainClass, workDir)
 *        &lt;==&gt;  run(RunConfiguration)
 *                RunConfiguration.sources   = sources
 *                RunConfiguration.outputDir = outputDir
 *                RunConfiguration.mainClass = mainClass
 *                RunConfiguration.workingDirectory = workDir
 * JavaRunService.stop()      &lt;==&gt;  stop()
 * JavaRunService.process     &lt;==&gt;  getState()：null = IDLE，存活 = RUNNING
 * JavaRunService.sendInput() &lt;==&gt;  TerminalService.sendText()
 * </pre>
 *
 * <p>可选能力用 {@code default} 方法给出空实现，D 模块只实现
 * run/debug/stop/getState 四个方法即可编译，后续加能力不会造成破坏式变更。</p>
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

    /** 一次运行的配置。 */
    final class RunConfiguration {
        /** 项目根目录。 */
        public final Path projectRoot;
        /** 当前文件（可能为 null）。 */
        public final Path file;
        /** 主类名（含包名），可能为 null。 */
        public final String mainClass;
        /** 工作目录。 */
        public final Path workingDirectory;
        /** 程序参数。 */
        public final String programArguments;
        /** 需要编译的源文件列表（对应 JavaRunService.run 的 sources）。 */
        public final List<Path> sources;
        /** 编译输出目录（对应 JavaRunService.run 的 outputDir）。 */
        public final Path outputDir;

        public RunConfiguration(Path projectRoot, Path file, String mainClass,
                                Path workingDirectory, String programArguments) {
            this(projectRoot, file, mainClass, workingDirectory, programArguments,
                    Collections.<Path>emptyList(),
                    projectRoot == null ? null : projectRoot.resolve("build").resolve("classes"));
        }

        public RunConfiguration(Path projectRoot, Path file, String mainClass,
                                Path workingDirectory, String programArguments,
                                List<Path> sources, Path outputDir) {
            this.projectRoot = projectRoot;
            this.file = file;
            this.mainClass = mainClass;
            this.workingDirectory = workingDirectory;
            this.programArguments = programArguments == null ? "" : programArguments;
            this.sources = sources == null ? Collections.<Path>emptyList() : sources;
            this.outputDir = outputDir;
        }

        @Override
        public String toString() {
            return "RunConfiguration{mainClass=" + mainClass + ", file=" + file
                    + ", sources=" + sources.size() + "}";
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

    /** 状态变化监听（用于刷新工具栏按钮）。默认忽略。 */
    default void addStateListener(Consumer<State> listener) {
        // 可选能力
    }

    default void removeStateListener(Consumer<State> listener) {
        // 可选能力
    }

    /** 主类列表（用于"运行"下拉框）。默认空。 */
    default List<String> listMainClasses(Path projectRoot) {
        return Collections.emptyList();
    }

    /** 是否支持调试；false 时 IDE 提示"暂不支持调试"而不是抛异常。 */
    default boolean supportsDebug() {
        return true;
    }
}
