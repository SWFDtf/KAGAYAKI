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
    void arcLengthPerStepStaysConstantEvenAroundASharpBend() {
        CameraRail rail = new CameraRail(CameraRail.Kind.BEZIER, List.of(
                new CameraRail.Anchor(50, 300, 0, 0, 0, 200, -250),
                new CameraRail.Anchor(400, 100, 0, -80, 0, 250, 10),
                new CameraRail.Anchor(600, 350, 0, -40, -200, 0, 90),
                new CameraRail.Anchor(900, 200, 0, -300, 20, 0, 0)));
        int steps = 600;
        int fine = 64;
        double min = Double.MAX_VALUE;
        double max = 0;
        double[] previous = rail.positionAtDistance(0);
        for (int i = 0; i < steps; i++) {
            double arc = 0;
            for (int j = 1; j <= fine; j++) {
                double[] next = rail.positionAtDistance(rail.length() * (i + (double) j / fine) / steps);
                arc += Math.hypot(next[0] - previous[0], next[1] - previous[1]);
                previous = next;
            }
            min = Math.min(min, arc);
            max = Math.max(max, arc);
        }
        assertTrue((max - min) / (rail.length() / steps) < 0.01, min + " " + max);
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
