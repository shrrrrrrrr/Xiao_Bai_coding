package com.xiaobai.ide.report;

import com.xiaobai.ide.magic.MagicBlock;
import com.xiaobai.ide.magic.MagicKind;
import com.xiaobai.ide.magic.SourceProvider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 从源码注释里提取出来的报告素材。
 *
 * <p>它只保留"重点难点"和"心得"两类注释块，且保留出处（文件:行号），
 * 便于在界面上追溯"这句话是从哪段代码旁边的注释生成的"——答辩时这一点很加分。</p>
 */
public final class ReportContent {

    /** 一条素材。 */
    public static final class Note {
        public final String text;
        public final String source;

        public Note(String text, String source) {
            this.text = text;
            this.source = source;
        }
    }

    private final List<Note> difficultyNotes = new ArrayList<Note>();
    private final List<Note> summaryNotes = new ArrayList<Note>();

    public List<Note> notesFor(ReportSection section) {
        return section == ReportSection.DIFFICULTY ? difficultyNotes : summaryNotes;
    }

    void add(MagicBlock block) {
        if (block.isEmptyContent()) {
            return;
        }
        String source = (block.file == null ? "?" : block.file.getFileName().toString()) + ":" + block.lineNumber;
        Note note = new Note(block.contentText(), source);
        if (block.kind == MagicKind.DIFFICULTY) {
            difficultyNotes.add(note);
        } else if (block.kind == MagicKind.SUMMARY) {
            summaryNotes.add(note);
        }
    }

    /** 两个栏目是否都为空。 */
    public boolean isEmpty() {
        return difficultyNotes.isEmpty() && summaryNotes.isEmpty();
    }

    public boolean has(ReportSection section) {
        return !notesFor(section).isEmpty();
    }

    /** 把素材拼成喂给 AI 的纯文本。 */
    public String materialFor(ReportSection section) {
        List<Note> notes = notesFor(section);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < notes.size(); i++) {
            Note note = notes.get(i);
            sb.append("【素材").append(i + 1).append("（来自 ").append(note.source).append("）】\n");
            sb.append(note.text.trim()).append('\n');
            sb.append('\n');
        }
        return sb.toString().trim();
    }

    /** 所有素材合并（用于离线生成时判断内容量）。 */
    public String allText() {
        StringBuilder sb = new StringBuilder();
        for (Note note : difficultyNotes) {
            sb.append(note.text).append('\n');
        }
        for (Note note : summaryNotes) {
            sb.append(note.text).append('\n');
        }
        return sb.toString().trim();
    }

    public static ReportContent from(List<SourceProvider.Snapshot> snapshots) {
        ReportContent content = new ReportContent();
        List<MagicBlock> blocks = new ArrayList<MagicBlock>();
        for (SourceProvider.Snapshot snapshot : snapshots) {
            blocks.addAll(com.xiaobai.ide.magic.MagicParser.parse(snapshot.text, snapshot.file));
        }
        Collections.sort(blocks, new Comparator<MagicBlock>() {
            @Override
            public int compare(MagicBlock a, MagicBlock b) {
                String fa = a.file == null ? "" : a.file.toString();
                String fb = b.file == null ? "" : b.file.toString();
                int byFile = fa.compareTo(fb);
                return byFile != 0 ? byFile : Integer.compare(a.startOffset, b.startOffset);
            }
        });
        for (MagicBlock block : blocks) {
            content.add(block);
        }
        return content;
    }
}
