package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kamera-Rail {@code #1324}. */
class CameraRailTest {

    private static CameraRail rail(CameraRail.Kind kind) {
        return new CameraRail(kind, List.of(
                new CameraRail.Anchor(50, 300, 0, 0, 0, 80, -150),
                new CameraRail.Anchor(400, 100, 0, -150, 0, 150, 0),
                new CameraRail.Anchor(600, 350, 0, -20, -120, 20, 120),
                new CameraRail.Anchor(900, 500, 0, -200, 0, 0, 0)));
    }

    @Test
    void constantTargetSpeedVariesLessThanOnePercent() {
        for (CameraRail.Kind kind : CameraRail.Kind.values()) {
            CameraRailEditor editor = new CameraRailEditor(rail(kind));
            editor.setSpeed(250.0);
            double[] speeds = editor.speedGraph(600);
            double min = Arrays.stream(speeds).min().orElseThrow();
            double max = Arrays.stream(speeds).max().orElseThrow();
            double mean = Arrays.stream(speeds).average().orElseThrow();
            assertTrue((max - min) / mean < 0.01, kind + " Streuung " + (max - min) / mean);
            assertEquals(250.0, mean, 2.5);
        }
    }

    @Test
    void draggingAnchorOnPreviewMovesTheRail() {
        CameraRail rail = rail(CameraRail.Kind.BEZIER);
        CameraRailEditor editor = new CameraRailEditor(rail);
        editor.layout(new Rect2f(10, 20, 1000, 500));
        assertTrue(editor.dispatchMouseDown(60, 320, GLFW.GLFW_MOUSE_BUTTON_LEFT));
        editor.dispatchMouseMove(90, 340);
        editor.dispatchMouseUp(90, 340, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals(80.0, rail.anchors().get(0).x(), 1.0e-6);
        assertEquals(320.0, rail.positionAtDistance(0)[1], 1.0e-6);
    }
}
