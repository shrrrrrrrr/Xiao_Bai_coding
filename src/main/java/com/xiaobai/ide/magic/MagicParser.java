package com.xiaobai.ide.magic;

import com.xiaobai.ide.core.Texts;
import com.xiaobai.ide.editor.lang.JavaLexer;
import com.xiaobai.ide.editor.lang.MagicMarkers;
import com.xiaobai.ide.editor.lang.Token;
import com.xiaobai.ide.editor.lang.TokenType;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 魔法注释解析器：把一份 Java 源文本中的 QQQ / SSS / TTT 块解析成 {@link MagicBlock}。
 *
 * <p>解析完全基于 {@link JavaLexer}，因此写在字符串常量里的 "QQQ" 不会被误识别，
 * 写在普通注释里的 {@code ## Question} 也不会。</p>
 */
public final class MagicParser {

    private MagicParser() {
    }

    /** 解析一段 Java 源码。 */
    public static List<MagicBlock> parse(String sourceText, Path file) {
        List<MagicBlock> blocks = new ArrayList<MagicBlock>();
        if (sourceText == null || sourceText.isEmpty()) {
            return blocks;
        }
        List<Token> tokens = JavaLexer.tokenize(sourceText);
        for (Token token : tokens) {
            if (token.type != TokenType.MAGIC_COMMENT) {
                continue;
            }
            String raw = sourceText.substring(token.start, token.end);
            MagicBlock block = parseBlock(raw, token.start, file, sourceText);
            if (block != null) {
                blocks.add(block);
            }
        }
        return blocks;
    }

    /** 解析单个注释块。 */
    private static MagicBlock parseBlock(String raw, int startOffset, Path file, String sourceText) {
        String inner = MagicMarkers.innerText(raw);
        List<String> rawLines = Texts.splitLines(inner);

        // 定位标题行
        int headerIndex = -1;
        String header = "";
        for (int i = 0; i < rawLines.size(); i++) {
            String clean = MagicMarkers.cleanLine(rawLines.get(i));
            if (!clean.isEmpty()) {
                headerIndex = i;
                header = clean;
                break;
            }
        }
        if (headerIndex < 0) {
            return null;
        }

        MagicKind kind;
        int number = -1;
        if (MagicMarkers.isQuestionHeader(header)) {
            kind = MagicKind.QUESTION;
            number = MagicMarkers.parseQuestionNumber(header);
        } else if (MagicMarkers.isDifficultyHeader(header)) {
            kind = MagicKind.DIFFICULTY;
        } else if (MagicMarkers.isSummaryHeader(header)) {
            kind = MagicKind.SUMMARY;
        } else {
            return null;
        }

        List<String> content = new ArrayList<String>();
        for (int i = headerIndex + 1; i < rawLines.size(); i++) {
            content.add(MagicMarkers.cleanLine(rawLines.get(i)));
        }
        // 去掉首尾空行，但保留中间的空行（用于分段）
        while (!content.isEmpty() && content.get(0).trim().isEmpty()) {
            content.remove(0);
        }
        while (!content.isEmpty() && content.get(content.size() - 1).trim().isEmpty()) {
            content.remove(content.size() - 1);
        }

        int line = Texts.lineOfOffset(sourceText, startOffset);
        return new MagicBlock(kind, number, startOffset, startOffset + raw.length(),
                header, content, file, line);
    }

    /** 只取某个类型的块。 */
    public static List<MagicBlock> ofKind(List<MagicBlock> blocks, MagicKind kind) {
        List<MagicBlock> result = new ArrayList<MagicBlock>();
        for (MagicBlock b : blocks) {
            if (b.kind == kind) {
                result.add(b);
            }
        }
        return result;
    }
}
