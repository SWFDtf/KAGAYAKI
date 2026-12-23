package de.swfdtf.vjava.plugin;

import com.intellij.openapi.editor.Editor;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import de.swfdtf.vjava.plugin.preview.DialoguePreviewModel;
import de.swfdtf.vjava.plugin.preview.DialoguePreviewPanel;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Acceptance test of #5353 on the demo game: the preview follows the caret in under 300 ms, painting included.
 */
public class DialoguePreviewToolWindowTest extends BasePlatformTestCase {

    @Override
    protected String getTestDataPath() {
        return System.getProperty("kagayaki.root") + "/demo/project";
    }

    public void testPreviewFollowsCaretWithin300Milliseconds() {
        myFixture.copyFileToProject("project.vjava.json");
        myFixture.copyFileToProject("main.vjava");
        myFixture.copyDirectoryToProject("assets/images", "assets/images");
        myFixture.configureFromExistingVirtualFile(
                myFixture.copyFileToProject("kapitel/02_flucht_und_zwerge.vjava"));
        DialoguePreviewPanel panel = new DialoguePreviewPanel(getProject(), getTestRootDisposable());
        panel.setSize(960, 540);
        Editor editor = myFixture.getEditor();
        String text = editor.getDocument().getText();

        long worst = 0;
        worst = Math.max(worst, move(panel, editor, text.indexOf("    stiefmutter \"Jäger")));
        DialoguePreviewModel first = panel.model();
        assertEquals("Die böse Königin", first.speaker());
        assertEquals("#f85149", first.color());
        assertTrue(first.text(), first.text().startsWith("Jäger, führe das Kind"));
        assertEquals("stiefmutter_wuetend.png", first.sprite().getName());
        BufferedImage withSprite = paint(panel);

        worst = Math.max(worst, move(panel, editor, text.indexOf("    jaeger \"So lauf hin")));
        assertEquals("Der Jäger", panel.model().speaker());
        assertEquals("jaeger.png", panel.model().sprite().getName());
        BufferedImage other = paint(panel);
        assertFalse(java.util.Arrays.equals(pixels(withSprite), pixels(other)));

        worst = Math.max(worst, move(panel, editor, text.indexOf("    scene bg_wald")));
        assertNull(panel.model());
        System.out.println("#5353 worst caret-to-painted latency: " + worst / 1_000_000.0 + " ms");
        assertTrue("latency " + worst, worst < 300_000_000L);
    }

    private long move(DialoguePreviewPanel panel, Editor editor, int offset) {
        assertTrue(offset >= 0);
        long start = System.nanoTime();
        editor.getCaretModel().moveToOffset(offset + 6);
        paint(panel);
        return System.nanoTime() - start;
    }

    private static BufferedImage paint(DialoguePreviewPanel panel) {
        BufferedImage image = new BufferedImage(960, 540, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        panel.paint(graphics);
        graphics.dispose();
        return image;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, 960, 540, null, 0, 960);
    }
}
