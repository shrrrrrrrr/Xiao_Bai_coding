package com.xiaobai.ide.api;

import javax.swing.JComponent;
import java.nio.file.Path;

/**
 * 【对接接口 · Word 实验报告编辑器】由"Word 编辑器"模块的同学（B 模块）实现。
 *
 * <p>这是 SSS/TTT 与 AI 总结的落点：IDE 生成文字后，优先通过
 * {@link #insertSectionText(String, String)} 写进对方的文档模型（单一数据源），
 * 对方保存即可；若对方返回 false，IDE 退回内置 {@code WordReportWriter} 直接改 docx。</p>
 *
 * <h3>与 B 模块现有类的一一对应</h3>
 * <pre>
 * WordEditor.open(Path)              &lt;==&gt;  setDocument(Path)
 * WordEditor.getCurrentPath()        &lt;==&gt;  getDocument()
 * WordEditor.save() 之后             &lt;==&gt;  reload()
 * WordEditor.enableReportMode()      &lt;==&gt;  enableReportMode(boolean)
 * WordAdapter.updateBlock(id, text)  &lt;==&gt;  insertSectionText(label, text)
 * WordEditorPane（或外层容器）        &lt;==&gt;  getComponent()
 * </pre>
 */
public interface WordViewService {

    /** 绑定要显示的 docx 文档。 */
    void setDocument(Path docxFile);

    /** 当前绑定的文档。 */
    Path getDocument();

    /** 文档被外部修改后重新加载。 */
    void reload();

    /** 滚动到某个栏目（栏目名例如"实验中的重点难点及解决方案"）。 */
    void revealSection(String sectionLabel);

    /**
     * 把文字写入指定栏目的单元格（由 Word 编辑器自己实现排版）。
     * 返回 false 或抛异常时，IDE 会退回直接修改 docx。
     *
     * @param sectionLabel 栏目名，见 {@link com.xiaobai.ide.report.ReportSection}
     * @param text         段落文字，使用 \n 分段
     * @return 是否成功
     */
    boolean insertSectionText(String sectionLabel, String text);

    /** 编辑器组件，宿主放入右侧工具窗口。 */
    JComponent getComponent();

    /** 打开文档（对齐 B 模块的 {@code WordEditor.open}）。 */
    default void open(Path docxFile) {
        setDocument(docxFile);
    }

    /**
     * 进入/退出"实验报告模式"（只显示可填写栏目、禁用无关工具栏）。
     *
     * @return 是否支持该模式；默认不支持
     */
    default boolean enableReportMode(boolean enabled) {
        return false;
    }

    /** 文档是否有未保存修改。默认 false。 */
    default boolean isModified() {
        return false;
    }
}