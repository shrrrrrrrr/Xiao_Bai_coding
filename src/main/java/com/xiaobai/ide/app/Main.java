package com.xiaobai.ide.app;

import com.xiaobai.ide.core.Log;
import com.xiaobai.ide.core.Settings;
import com.xiaobai.ide.editor.theme.EditorTheme;
import com.xiaobai.ide.ui.MainFrame;
import com.xiaobai.ide.ui.Theme;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 程序入口。
 *
 * <p>启动顺序：设置主题 → 建立主窗口 → 打开项目（命令行参数指定，或使用示例项目）→ 聚焦编辑器。</p>
 *
 * <pre>
 * java -jar XiaoBaiCoding.jar                # 打开示例项目 ~/XiaoBaiProjects/Lab02
 * java -jar XiaoBaiCoding.jar D:\my-project  # 打开指定项目目录
 * </pre>
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            System.err.println("当前环境没有图形界面，无法启动 IDE。");
            System.exit(2);
            return;
        }
        // 统一使用 UTF-8，避免中文 Windows 默认 GBK 带来的乱码
        System.setProperty("file.encoding", "UTF-8");
        Settings.get();
        Theme.installLookAndFeel();
        EditorTheme.initFromSettings();

        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    UIManager.put("swing.boldMetal", Boolean.FALSE);
                    MainFrame frame = new MainFrame();
                    frame.setVisible(true);

                    Path project = resolveProject(args);
                    if (project != null) {
                        frame.openProject(project);
                    }
                    frame.showWelcome();
                    frame.focusEditor();
                    Log.info("IDE 已启动，项目: " + project);
                } catch (Throwable t) {
                    Log.error("启动失败", t);
                    javax.swing.JOptionPane.showMessageDialog(null,
                            "启动失败：\n" + t, "Xiao_Bai_coding", javax.swing.JOptionPane.ERROR_MESSAGE);
                }
            }
        });
    }

    private static Path resolveProject(String[] args) {
        if (args != null && args.length > 0) {
            Path candidate = Paths.get(args[0]);
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
            Log.warn("命令行指定的项目不存在，改用示例项目: " + candidate);
        }
        return SampleProject.ensureSampleProject();
    }
}
