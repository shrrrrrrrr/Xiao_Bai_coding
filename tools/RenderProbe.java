import com.xiaobai.ide.editor.JavaEditor;
import com.xiaobai.ide.ui.Theme;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** 复现"16 行以下不渲染"的最小程序，用于逐项排除绘制原因。 */
public final class RenderProbe {

    public static void main(String[] args) throws Exception {
        final String mode = args.length > 0 ? args[0] : "plain";
        Path file = Paths.get(System.getProperty("user.home"), "XiaoBaiProjects", "Lab02", "src", "lab02", "Main.java");
        final String text = new String(Files.readAllBytes(file), java.nio.charset.StandardCharsets.UTF_8);
        SwingUtilities.invokeAndWait(() -> {
            try {
                Theme.installLookAndFeel();
                if ("nohighlight".equals(mode)) {
                    com.xiaobai.ide.core.Settings.get().setBoolean("editor.highlight.currentLine", false);
                }
                JFrame frame = new JFrame("probe");
                JavaEditor editor = new JavaEditor(file, text);
                JScrollPane scroll = new JScrollPane(editor);
                scroll.setRowHeaderView(editor.getGutter());
                frame.setLayout(new BorderLayout());
                frame.add(scroll, BorderLayout.CENTER);
                frame.setSize(900, 700);
                frame.setVisible(true);
                editor.setCaretPosition(0);
                SwingUtilities.invokeLater(() -> {
                    try {
                        BufferedImage img = new BufferedImage(900, 700, BufferedImage.TYPE_INT_RGB);
                        Graphics2D g = img.createGraphics();
                        frame.printAll(g);
                        g.dispose();
                        File out = new File("build/snapshots/probe-" + mode + ".png");
                        out.getParentFile().mkdirs();
                        ImageIO.write(img, "png", out);
                        System.out.println("doc=" + editor.getDocument().getLength()
                                + " lines=" + com.xiaobai.ide.core.Texts.lineCount(editor.getText())
                                + " saved=" + out);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    System.exit(0);
                });
            } catch (Exception e) {
                e.printStackTrace();
                System.exit(1);
            }
        });
    }

    private RenderProbe() {
    }
}
