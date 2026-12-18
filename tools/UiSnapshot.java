import com.xiaobai.ide.app.SampleProject;
import com.xiaobai.ide.editor.theme.EditorTheme;
import com.xiaobai.ide.ui.MainFrame;
import com.xiaobai.ide.ui.Theme;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;

/**
 * 界面快照工具：离屏渲染主窗口，生成浅色/深色两张 PNG。
 *
 * <p>为什么不用系统截图：窗口可能被其它程序遮挡，而且答辩机器分辨率不同。
 * {@code frame.printAll(g)} 只画我们自己的组件，结果稳定可复现。</p>
 *
 * <p>用法（先执行 build.bat）：</p>
 * <pre>
 * java -cp "build\classes;build\tools" UiSnapshot          → build/snapshots/ui-light.png
 * java -cp "build\classes;build\tools" UiSnapshot dark     → build/snapshots/ui-dark.png
 * </pre>
 */
public final class UiSnapshot {

    public static void main(String[] args) throws Exception {
        final boolean dark = args.length > 0 && "dark".equalsIgnoreCase(args[0]);
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    Theme.installLookAndFeel();
                    EditorTheme.setCurrent(dark ? EditorTheme.DARK : EditorTheme.LIGHT);
                    final MainFrame frame = new MainFrame();
                    frame.setSize(1400, 880);
                    frame.setLocation(0, 0);
                    frame.setVisible(true);
                    Path project = SampleProject.ensureSampleProject();
                    frame.openProject(project);

                    final String name = dark ? "ui-dark.png" : "ui-light.png";
                    javax.swing.Timer timer = new javax.swing.Timer(3200, e -> {
                        try {
                            BufferedImage image = new BufferedImage(frame.getWidth(), frame.getHeight(),
                                    BufferedImage.TYPE_INT_RGB);
                            Graphics2D g = image.createGraphics();
                            frame.printAll(g);
                            g.dispose();
                            File out = new File("build/snapshots/" + name);
                            out.getParentFile().mkdirs();
                            ImageIO.write(image, "png", out);
                            System.out.println("saved " + out.getAbsolutePath()
                                    + " " + image.getWidth() + "x" + image.getHeight());
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                        System.exit(0);
                    });
                    timer.setRepeats(false);
                    timer.start();
                } catch (Throwable t) {
                    t.printStackTrace();
                    System.exit(1);
                }
            }
        });
    }

    private UiSnapshot() {
    }
}
