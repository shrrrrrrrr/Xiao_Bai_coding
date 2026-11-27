package com.xiaobai.ide.api;

import javax.swing.JComponent;
import java.nio.file.Path;

/**
 * 【对接接口 · Word 实验报告编辑器】由"Word 侧边栏"模块的同学实现。
 *
 * <p>这是 SSS/TTT 与 AI 总结的落点：IDE 的 AI 总结面板生成文字后，通过
 * {@link #reload()} 让 Word 编辑器重新加载磁盘上的 docx；对方也可以直接调用
 * {@link #insertSectionText(String, String)} 把文字写进指定栏目。</p>
 *
 * <h3>接入方式</h3>
 * <pre>
 * ServiceRegistry.get().register(WordViewService.class, new MyWordEditor());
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
     * 若该模块不实现，IDE 会退回到内置的 {@code WordReportWriter} 直接改 docx。
     *
     * @param sectionLabel 栏目名，见 {@link com.xiaobai.ide.report.ReportSection}
     * @param text         段落文字，使用 \n 分段
     * @return 是否成功
     */
    boolean insertSectionText(String sectionLabel, String text);

    /** 编辑器组件，宿主放入右侧工具窗口。 */
    JComponent getComponent();
}
