package com.xiaobai.ide.magic;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 一个解析出来的魔法注释块。
 *
 * <p>例如下面这段代码会产生一个 {@link MagicKind#QUESTION}、序号为 3 的块：</p>
 * <pre>
 * /*
 * ## Question 3
 * 这是我第三步做的事情。
 * ![运行截图](assets/q3-1.png)
 * *&#47;
 * </pre>
 */
public final class MagicBlock {

    /** 类型。 */
    public final MagicKind kind;
    /** 题号（仅 QUESTION 有效，其余为 -1）。 */
    public final int questionNumber;
    /** 在文件文本中的起止偏移（包含 /* 与 *&#47;）。 */
    public final int startOffset;
    public final int endOffset;
    /** 注释内的标题行文本（已去掉前导 *）。 */
    public final String headerLine;
    /** 标题之后的内容行（已去掉注释星号与末尾空行）。 */
    public final List<String> contentLines;
    /** 所属文件。 */
    public final Path file;
    /** 起始行号（1 基）。 */
    public final int lineNumber;

    public MagicBlock(MagicKind kind, int questionNumber, int startOffset, int endOffset,
                      String headerLine, List<String> contentLines, Path file, int lineNumber) {
        this.kind = kind;
        this.questionNumber = questionNumber;
        this.startOffset = startOffset;
        this.endOffset = endOffset;
        this.headerLine = headerLine;
        this.contentLines = contentLines == null ? new ArrayList<String>() : contentLines;
        this.file = file;
        this.lineNumber = lineNumber;
    }

    /** 内容是否为空（只有标题）。 */
    public boolean isEmptyContent() {
        for (String line : contentLines) {
            if (line != null && !line.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** 把内容拼成一段文本（\n 分隔）。 */
    public String contentText() {
        StringBuilder sb = new StringBuilder();
        for (String line : contentLines) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(line);
        }
        return sb.toString();
    }

    /** 内容中引用的图片相对路径。 */
    public List<String> imageReferences() {
        List<String> images = new ArrayList<String>();
        for (String line : contentLines) {
            String ref = MarkdownImages.extractPath(line);
            if (ref != null) {
                images.add(ref);
            }
        }
        return images;
    }

    @Override
    public String toString() {
        return kind + (kind == MagicKind.QUESTION ? "#" + questionNumber : "")
                + "@" + (file == null ? "?" : file.getFileName()) + ":" + lineNumber;
    }
}
