package com.xiaobai.ide.core.events;

import java.nio.file.Path;

/** IDE 内部事件集合。 */
public final class Events {

    private Events() {
    }

    /** 打开/切换项目。 */
    public static final class ProjectOpenedEvent {
        public final Path root;

        public ProjectOpenedEvent(Path root) {
            this.root = root;
        }
    }

    /** 项目文件发生变化（新建、删除、外部修改）。 */
    public static final class ProjectFilesChangedEvent {
        public final Path root;

        public ProjectFilesChangedEvent(Path root) {
            this.root = root;
        }
    }

    /** 文件被打开进编辑器。 */
    public static final class FileOpenedEvent {
        public final Path file;

        public FileOpenedEvent(Path file) {
            this.file = file;
        }
    }

    /** 文件被关闭。 */
    public static final class FileClosedEvent {
        public final Path file;

        public FileClosedEvent(Path file) {
            this.file = file;
        }
    }

    /** 文件已保存。 */
    public static final class FileSavedEvent {
        public final Path file;

        public FileSavedEvent(Path file) {
            this.file = file;
        }
    }

    /** 编辑器文档内容变化（file 为 null 表示未命名的临时缓冲区）。 */
    public static final class DocumentChangedEvent {
        public final Path file;
        public final boolean dirty;

        public DocumentChangedEvent(Path file, boolean dirty) {
            this.file = file;
            this.dirty = dirty;
        }
    }

    /** 光标位置变化。 */
    public static final class CaretMovedEvent {
        public final int line;
        public final int column;

        public CaretMovedEvent(int line, int column) {
            this.line = line;
            this.column = column;
        }
    }

    /** 状态栏提示。 */
    public static final class StatusMessageEvent {
        public final String message;
        public final boolean warning;

        public StatusMessageEvent(String message) {
            this(message, false);
        }

        public StatusMessageEvent(String message, boolean warning) {
            this.message = message;
            this.warning = warning;
        }
    }

    /** 魔法注释（QQQ/SSS/TTT）解析结果发生变化。 */
    public static final class MagicBlocksChangedEvent {
        public final Path file;

        public MagicBlocksChangedEvent(Path file) {
            this.file = file;
        }
    }
}
