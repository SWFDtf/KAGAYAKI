package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RootMotion2DTest {

    private static final RootMotion2D SWING = new RootMotion2D(
            new double[] {0, 0, 0, 0}, new double[] {0.2, 6, 0, 0}, new double[] {0.5, 48, 0, 0.3},
            new double[] {0.8, 40, 0, 0});

    private static RootMotion2D.Body play(SolidWorld2D world, double duration, double dt) {
        RootMotion2D.Body body = new RootMotion2D.Body(0, 0, 16, 32);
        double t = 0;
        while (t < duration - 1e-12) {
            double next = Math.min(duration, t + dt);
            RootMotion2D.Delta d = SWING.extract(t, next);
            body = RootMotion2D.slide(world, body, d.dx(), d.dy());
            t = next;
        }
        return body;
    }

    @Test
    void swordSwingMovesExactlyTheAuthoredDistanceAndStopsAtWalls() {
        SolidWorld2D open = (a, b, c, d) -> false;
        for (double dt : new double[] {1.0 / 60, 1.0 / 30, 0.13}) {
            assertEquals(40, play(open, 0.8, dt).x(), 1e-9);
            assertEquals(120, play(open, 2.4, dt).x(), 1e-9);
        }
        SolidWorld2D wall = (minX, minY, maxX, maxY) -> maxX > 40;
        RootMotion2D.Body stopped = play(wall, 0.5, 1.0 / 60);
        assertEquals(24, stopped.x(), 1e-6);
        assertTrue(!wall.overlaps(stopped.x(), stopped.y(), stopped.x() + 16, stopped.y() + 32));
        assertEquals(7, RootMotion2D.slide(wall, stopped, 10, 7).y(), 1e-9);
        assertEquals(0.3, SWING.extract(0, 0.5).rotation(), 1e-9);
    }
}
