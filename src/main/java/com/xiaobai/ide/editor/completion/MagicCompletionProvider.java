package com.xiaobai.ide.editor.completion;

import com.xiaobai.ide.editor.JavaEditor;
import com.xiaobai.ide.editor.lang.MagicMarkers;

import java.util.ArrayList;
import java.util.List;

/**
 * 把三个魔法注释模板放进补全列表，用户不敲 QQQ 也能从补全框里选出来。
 *
 * <p>同时充当"功能可发现性"的设计：新同学打开补全框，看到
 * "QQQ 实验文档小节"这样的条目就会好奇按一下，从而发现整套功能。</p>
 */
public final class MagicCompletionProvider implements CompletionProvider {

    @Override
    public List<CompletionItem> collect(JavaEditor editor, String prefix) {
        List<CompletionItem> items = new ArrayList<CompletionItem>();
        items.add(new CompletionItem(MagicMarkers.QQQ_TEMPLATE, MagicMarkers.QQQ, "插入 Question 小节（写入 Markdown）",
                CompletionItem.Kind.MAGIC, MagicMarkers.QQQ_CARET_IN_TEMPLATE));
        items.add(new CompletionItem(MagicMarkers.SSS_TEMPLATE, MagicMarkers.SSS, "插入“重点难点及解决方案”（写入 Word）",
                CompletionItem.Kind.MAGIC, MagicMarkers.SSS_CARET_IN_TEMPLATE));
        items.add(new CompletionItem(MagicMarkers.TTT_TEMPLATE, MagicMarkers.TTT, "插入“心得”（写入 Word）",
                CompletionItem.Kind.MAGIC, MagicMarkers.TTT_CARET_IN_TEMPLATE));
        return items;
    }
}
