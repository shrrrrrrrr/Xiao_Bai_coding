import com.xiaobai.ide.editor.JavaEditor;
import com.xiaobai.ide.magic.MarkdownSyncService;
import com.xiaobai.ide.ui.MainFrame;
import com.xiaobai.ide.ui.Theme;

import javax.swing.SwingUtilities;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 魔法注释端到端自检：真实往编辑器里插入 "QQQ"，验证
 * ① 展开成块注释 ② 右侧 Markdown 文档立刻出现小节。
 *
 * <p>普通单元测试覆盖不到"文档事件 → 钩子 → 同步"这条链路，因为它依赖 Swing 的
 * 事件队列；这里用真实的 {@link MainFrame} 跑一遍，比肉眼点更可靠。</p>
 *
 * <p>用法（先执行 build.bat）：</p>
 * <pre>java -cp "build\classes;build\tools" MagicFlowCheck</pre>
 */
public final class MagicFlowCheck {

    private static int passed;
    private static int failed;

    public static void main(String[] args) throws Exception {
        final Path project = Files.createTempDirectory("xb-magic-");
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                try {
                    Theme.installLookAndFeel();
                    MainFrame frame = new MainFrame();
                    frame.setSize(1200, 800);
                    frame.setVisible(true);
                    frame.openProject(project);
                    frame.newFile();
                    JavaEditor editor = frame.currentEditor();
                    if (editor == null) {
                        fail("当前编辑器为空");
                        return;
                    }
                    editor.getDocument().insertString(0, "class A {\n", null);
                    editor.getDocument().insertString(editor.getDocument().getLength(), "QQQ", null);

                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            SwingUtilities.invokeLater(new Runnable() {
                                @Override
                                public void run() {
                                    verify(frame, project);
                                }
                            });
                        }
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                    fail("异常: " + e);
                }
            }
        });
        Thread.sleep(1500);
        System.out.println("=== 通过 " + passed + "，失败 " + failed + " ===");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void verify(MainFrame frame, Path project) {
        JavaEditor editor = frame.currentEditor();
        String text = editor.getText();
        check("QQQ 展开为块注释", text.contains("/*") && text.contains("## Question"));
        check("不残留裸标记", !text.contains("QQQ\n") && !text.trim().endsWith("QQQ"));
        Path doc = project.resolve("Lab02 Assignment.md");
        check("文档已生成", Files.isRegularFile(doc));
        try {
            String md = new String(Files.readAllBytes(doc), java.nio.charset.StandardCharsets.UTF_8);
            check("文档包含 Question 标题", md.contains("## Question"));
            MarkdownSyncService sync = frame.getSyncService();
            check("同步服务计数 > 0", sync != null && sync.getLastDocument().questionCount() > 0);
        } catch (Exception e) {
            fail("读取文档失败: " + e);
        }
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  OK   " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name);
        }
    }

    private static void fail(String message) {
        failed++;
        System.out.println("  FAIL " + message);
    }

    private MagicFlowCheck() {
    }
}
