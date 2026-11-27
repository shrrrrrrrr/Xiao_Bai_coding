package com.xiaobai.ide.editor.completion;

import com.xiaobai.ide.editor.JavaEditor;

import java.util.List;

/**
 * 补全提供者：想贡献补全候选的模块实现这个接口即可。
 *
 * <p>例如后续接入"从项目里索引类名"的模块，只要注册一个新的 Provider，
 * 不用改动补全弹窗本身。</p>
 */
public interface CompletionProvider {

    /** 提供候选项。 */
    List<CompletionItem> collect(JavaEditor editor, String prefix);
}
