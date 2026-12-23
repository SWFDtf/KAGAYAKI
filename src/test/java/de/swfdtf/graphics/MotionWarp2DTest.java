package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotionWarp2DTest {

    @Test
    void endsOnMovingAnchorWithinHalfPixel() {
        RootMotion2D grab = new RootMotion2D(new double[] {0, 0, 0, 0}, new double[] {0.2, 10, 0, 0},
                new double[] {0.6, 60, -20, 0.2}, new double[] {1.0, 70, 0, 0.2});
        MotionWarp2D warp = new MotionWarp2D(grab, 0.2, 0.71);
        for (double dt : new double[] {1.0 / 60, 1.0 / 30, 0.1}) {
            RootMotion2D.Delta pose = new RootMotion2D.Delta(5, 5, 0);
            double t = 0;
            boolean checked = false;
            while (t < 1.0 - 1e-9) {
                double next = Math.min(1.0, t + dt);
                RootMotion2D.Delta anchor = new RootMotion2D.Delta(120 + 30 * next, 40 - 25 * next, 0.8);
                RootMotion2D.Delta before = pose;
                pose = warp.advance(pose, t, next, anchor);
                assertTrue(Math.hypot(pose.dx() - before.dx(), pose.dy() - before.dy()) < 80);
                if (t < 0.71 && next >= 0.71) {
                    RootMotion2D.Delta atEnd = warp.advance(before, t, 0.71, anchor);
                    assertEquals(0, Math.hypot(atEnd.dx() - anchor.dx(), atEnd.dy() - anchor.dy()), 0.5);
                    assertEquals(0.8, atEnd.rotation(), 1e-6);
                    checked = true;
                }
                t = next;
            }
            assertTrue(checked);
        }
    }

    @Test
    void windowWithoutAuthoredMotionUsesTime() {
        RootMotion2D idle = new RootMotion2D(new double[] {0, 0, 0, 0}, new double[] {1, 0, 0, 0});
        MotionWarp2D warp = new MotionWarp2D(idle, 0, 1);
        RootMotion2D.Delta anchor = new RootMotion2D.Delta(10, 0, 0);
        RootMotion2D.Delta half = warp.advance(new RootMotion2D.Delta(0, 0, 0), 0, 0.5, anchor);
        assertEquals(5, half.dx(), 1e-9);
        assertEquals(10, warp.advance(half, 0.5, 1, anchor).dx(), 1e-9);
    }
}
