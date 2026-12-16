package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #1843}: Auch beim Verkleinern des Elternfensters unterschreitet kein Kind-Panel seine
 * {@code minSize}; dazu Divider-Ziehen, Doppelklick-Reset und verschachtelte Teilungen.
 */
class SplitPaneWidgetTest {

    private static final class Panel extends UiNode {
    }

    private static SplitPaneWidget horizontal(Panel a, Panel b) {
        SplitPaneWidget split = new SplitPaneWidget(SplitPaneWidget.Orientation.HORIZONTAL, 0.4);
        split.setPanes(a, b).setMinSizes(120.0f, 200.0f);
        return split;
    }

    @Test
    void shrinkingTheParentNeverPushesAChildBelowItsMinSize() {
        Panel a = new Panel();
        Panel b = new Panel();
        SplitPaneWidget split = horizontal(a, b);
        for (int width = 1200; width >= 0; width -= 7) {
            split.layout(new Rect2f(10.0f, 20.0f, width, 300.0f));
            assertTrue(a.getBounds().width() >= 120.0f - 1.0e-3f, "erstes Panel bei Breite " + width);
            assertTrue(b.getBounds().width() >= 200.0f - 1.0e-3f, "zweites Panel bei Breite " + width);
            assertEquals(300.0f, a.getBounds().height(), 1.0e-3f);
            // Panels liegen lückenlos hintereinander: Divider dazwischen.
            assertEquals(a.getBounds().right() + split.getDividerThickness(), b.getBounds().x(), 1.0e-3f);
        }
    }

    @Test
    void verticalSplitKeepsMinHeightsWhileShrinking() {
        Panel top = new Panel();
        Panel bottom = new Panel();
        SplitPaneWidget split = new SplitPaneWidget(SplitPaneWidget.Orientation.VERTICAL, 0.7);
        split.setPanes(top, bottom).setMinSizes(80.0f, 60.0f);
        for (int height = 800; height >= 0; height -= 9) {
            split.layout(new Rect2f(0.0f, 0.0f, 500.0f, height));
            assertTrue(top.getBounds().height() >= 80.0f - 1.0e-3f, "oben bei Höhe " + height);
            assertTrue(bottom.getBounds().height() >= 60.0f - 1.0e-3f, "unten bei Höhe " + height);
        }
    }

    @Test
    void ratioIsKeptWhenGrowingBackAndOverflowIsReported() {
        Panel a = new Panel();
        Panel b = new Panel();
        SplitPaneWidget split = horizontal(a, b);
        split.layout(new Rect2f(0.0f, 0.0f, 1006.0f, 100.0f));
        float firstAtWide = a.getBounds().width();
        assertEquals(400.0f, firstAtWide, 1.0e-3f, "0.4 * (1006 - 6)");
        split.layout(new Rect2f(0.0f, 0.0f, 100.0f, 100.0f));
        assertTrue(split.isOverflowing(), "100 px reichen nicht für 120 + 6 + 200");
        assertEquals(0.4, split.getRatio(), 1.0e-12, "Klemmen verändert das Verhältnis nicht");
        split.layout(new Rect2f(0.0f, 0.0f, 1006.0f, 100.0f));
        assertEquals(firstAtWide, a.getBounds().width(), 1.0e-3f);
        assertFalse(split.isOverflowing());
    }

    @Test
    void dragMovesDividerAndClampsToMinSizes() {
        Panel a = new Panel();
        Panel b = new Panel();
        SplitPaneWidget split = horizontal(a, b);
        split.layout(new Rect2f(0.0f, 0.0f, 1006.0f, 100.0f));
        Rect2f divider = split.dividerBounds();
        float grabX = divider.x() + divider.width() / 2.0f;

        assertTrue(split.dispatchMouseDown(grabX, 50.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT));
        assertTrue(split.isDragging());
        split.dispatchMouseMove(grabX + 100.0f, 50.0f);
        split.layout(new Rect2f(0.0f, 0.0f, 1006.0f, 100.0f));
        assertEquals(500.0f, a.getBounds().width(), 1.0f, "Divider folgt der Maus um 100 px");

        split.dispatchMouseMove(-5000.0f, 50.0f);
        split.layout(new Rect2f(0.0f, 0.0f, 1006.0f, 100.0f));
        assertEquals(120.0f, a.getBounds().width(), 1.0e-3f, "links an minSize geklemmt");

        split.dispatchMouseMove(99_999.0f, 50.0f);
        split.layout(new Rect2f(0.0f, 0.0f, 1006.0f, 100.0f));
        assertEquals(200.0f, b.getBounds().width(), 1.0e-3f, "rechts an minSize geklemmt");

        split.dispatchMouseUp(500.0f, 50.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertFalse(split.isDragging());
        double settled = split.getRatio();
        split.dispatchMouseMove(300.0f, 50.0f);
        assertEquals(settled, split.getRatio(), 0.0, "nach dem Loslassen kein Ziehen mehr");
    }

    @Test
    void doubleClickOnDividerResetsRatioButSingleClickDoesNot() {
        Panel a = new Panel();
        Panel b = new Panel();
        AtomicLong now = new AtomicLong(1_000_000_000L);
        SplitPaneWidget split = horizontal(a, b).setClock(now::get);
        split.layout(new Rect2f(0.0f, 0.0f, 1006.0f, 100.0f));
        split.setRatio(0.8);
        split.layout(new Rect2f(0.0f, 0.0f, 1006.0f, 100.0f));
        float x = split.dividerBounds().x() + 2.0f;

        split.dispatchMouseDown(x, 10.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        split.dispatchMouseUp(x, 10.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals(0.8, split.getRatio(), 0.01, "ein Klick ändert nichts");

        now.addAndGet(200_000_000L);
        split.dispatchMouseDown(x, 10.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        split.dispatchMouseUp(x, 10.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals(0.4, split.getRatio(), 1.0e-12, "Doppelklick setzt auf den Standardwert");

        split.setRatio(0.9);
        now.addAndGet(5_000_000_000L);
        split.layout(new Rect2f(0.0f, 0.0f, 1006.0f, 100.0f));
        x = split.dividerBounds().x() + 2.0f;
        split.dispatchMouseDown(x, 10.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        split.dispatchMouseUp(x, 10.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        now.addAndGet(800_000_000L);
        split.dispatchMouseDown(x, 10.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        split.dispatchMouseUp(x, 10.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertTrue(split.getRatio() > 0.8, "zu langsame Klicks sind kein Doppelklick");
    }

    @Test
    void nestedSplitsPropagateTheirMinimumToTheParentPane() {
        Panel left = new Panel();
        Panel innerA = new Panel();
        Panel innerB = new Panel();
        SplitPaneWidget inner = new SplitPaneWidget(SplitPaneWidget.Orientation.HORIZONTAL, 0.5);
        inner.setPanes(innerA, innerB).setMinSizes(90.0f, 110.0f);
        SplitPaneWidget outer = new SplitPaneWidget(SplitPaneWidget.Orientation.HORIZONTAL, 0.7);
        outer.setPanes(left, inner).setMinSizes(50.0f, 10.0f);

        Vec2f min = outer.minimumSize();
        assertEquals(50.0f + 6.0f + (90.0f + 6.0f + 110.0f), min.x(), 1.0e-3f);
        for (int width = 900; width >= 0; width -= 11) {
            outer.layout(new Rect2f(0.0f, 0.0f, width, 120.0f));
            assertTrue(left.getBounds().width() >= 50.0f - 1.0e-3f, "links bei " + width);
            assertTrue(innerA.getBounds().width() >= 90.0f - 1.0e-3f, "innen A bei " + width);
            assertTrue(innerB.getBounds().width() >= 110.0f - 1.0e-3f, "innen B bei " + width);
        }
    }

    @Test
    void measureNeverReportsLessThanTheMinimum() {
        SplitPaneWidget split = horizontal(new Panel(), new Panel());
        Vec2f measured = split.measure(10.0f, 10.0f);
        assertEquals(326.0f, measured.x(), 1.0e-3f);
    }
}
