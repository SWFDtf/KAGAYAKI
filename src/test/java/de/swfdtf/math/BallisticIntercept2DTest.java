package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1196}: der abgefeuerte Schuss trifft das bewegte Ziel am berechneten Schnittpunkt. */
class BallisticIntercept2DTest {

    @Test
    void flatAndHighShotsHitMovingTargetAtComputedPoint() {
        double ox = 0.0;
        double oy = 0.0;
        double tx = 300.0;
        double ty = 120.0;
        double ux = -40.0;
        double uy = 0.0;
        double speed = 200.0;
        double g = 9.81 * 10.0;
        List<BallisticIntercept2D.Shot> shots = BallisticIntercept2D.solve(ox, oy, tx, ty, ux, uy, speed, g);
        assertEquals(2, shots.size(), "flat and high solution");
        for (BallisticIntercept2D.Shot s : shots) {
            assertEquals(speed, Math.hypot(s.vx(), s.vy()), 1e-6);
            double px = ox + s.vx() * s.time();
            double py = oy + s.vy() * s.time() - 0.5 * g * s.time() * s.time();
            double qx = tx + ux * s.time();
            double qy = ty + uy * s.time();
            assertEquals(0.0, Math.hypot(px - qx, py - qy), 1e-6, "miss at t=" + s.time());
        }
        assertTrue(shots.get(0).vy() < shots.get(1).vy() || shots.get(0).time() < shots.get(1).time());
    }

    @Test
    void unreachableTargetYieldsNoShot() {
        List<BallisticIntercept2D.Shot> none = BallisticIntercept2D.solve(0, 0, 1e4, 0, 0, 0, 10.0, 9.81);
        assertTrue(none.isEmpty());
    }
}
