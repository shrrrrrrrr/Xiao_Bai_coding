package com.xiaobai.ide.magic;

import java.nio.file.Path;
import java.util.List;

/**
 * 源码快照来源：让同步器既能读到磁盘上的文件，也能读到编辑器里尚未保存的内容。
 *
 * <p>由 IDE 主窗口注入实现（遍历已打开的编辑器 + 磁盘文件），同步器本身不关心来源。</p>
 */
public interface SourceProvider {

    /** 一份源码快照。 */
    final class Snapshot {
        public final Path file;
        public final String text;
        public final boolean dirty;

        public Snapshot(Path file, String text, boolean dirty) {
            this.file = file;
            this.text = text;
            this.dirty = dirty;
        }
    }

    /** 返回当前项目内所有需要参与同步的 Java 源文件快照。 */
    List<Snapshot> snapshots();
}
