package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Click-Through des Referenz-Overlays über den {@link ScreenManager} {@code #1376}. */
class ReferenceOverlayNodeTest {

    /** Canvas-Knoten, der jeden Klick zählt und konsumiert. */
    private static final class CanvasNode extends UiNode {
        int clicks;

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            clicks++;
            return true;
        }
    }

    @Test
    void clickThroughPassesClicksToCanvasAndOverlayOtherwiseConsumes() {
        ScreenManager screens = new ScreenManager();
        screens.setLogicalSize(800.0f, 600.0f);

        CanvasNode canvas = new CanvasNode();
        canvas.layout(new Rect2f(0.0f, 0.0f, 800.0f, 600.0f));
        Screen base = new Screen("canvas", 0, false).setRoot(canvas).setTransitionDurationSeconds(0.0);
        screens.showScreen(base);

        ReferenceOverlayNode overlay = new ReferenceOverlayNode();
        overlay.layout(new Rect2f(100.0f, 100.0f, 200.0f, 200.0f));
        overlay.setOpacity(1.5f);
        assertEquals(1.0f, overlay.getAlpha(), 0.0001f, "Deckkraft wird begrenzt");
        Screen top = new Screen("reference", 10, false).setRoot(overlay).setTransitionDurationSeconds(0.0);
        screens.showScreen(top);

        overlay.setClickThrough(true);
        assertTrue(overlay.isClickThrough());
        assertTrue(screens.dispatchMouseDown(150.0f, 150.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT));
        assertEquals(1, canvas.clicks, "Click-Through leitet den Klick an den Canvas");

        overlay.setClickThrough(false);
        assertTrue(screens.dispatchMouseDown(150.0f, 150.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT));
        assertEquals(1, canvas.clicks, "ohne Click-Through fängt das Overlay den Klick ab");
        assertFalse(overlay.isClickThrough());
    }
}
