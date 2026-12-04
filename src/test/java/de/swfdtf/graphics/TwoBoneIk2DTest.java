package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #1043}: Two-Bone-IK mit Beugerichtung, Pole-Target und Klemmung. */
class TwoBoneIk2DTest {

    private static double[] forward(double rx, double ry, double l1, double l2, TwoBoneIk2D.Solution s) {
        double jx = rx + l1 * Math.cos(s.upperAngle());
        double jy = ry + l1 * Math.sin(s.upperAngle());
        return new double[] {jx, jy, jx + l2 * Math.cos(s.upperAngle() + s.lowerAngle()),
            jy + l2 * Math.sin(s.upperAngle() + s.lowerAngle())};
    }

    @Test
    void targetsWithinReachAreHitWithinOneHundredthOfAPixelForBothBends() {
        Random rnd = new Random(1042);
        double l1 = 80.0;
        double l2 = 55.0;
        for (int i = 0; i < 5000; i++) {
            double r = Math.abs(l1 - l2) + rnd.nextDouble() * (l1 + l2 - Math.abs(l1 - l2));
            double a = rnd.nextDouble() * 2.0 * Math.PI;
            double tx = 300.0 + r * Math.cos(a);
            double ty = -120.0 + r * Math.sin(a);
            for (int bend : new int[] {1, -1}) {
                TwoBoneIk2D.Solution s = TwoBoneIk2D.solve(300.0, -120.0, l1, l2, tx, ty, bend);
                double[] fk = forward(300.0, -120.0, l1, l2, s);
                assertTrue(s.reached());
                assertEquals(0.0, Math.hypot(fk[2] - tx, fk[3] - ty), 0.01);
                assertEquals(0.0, Math.hypot(s.endX() - tx, s.endY() - ty), 0.01);
                assertEquals(fk[0], s.jointX(), 1e-9);
                // Gelenk liegt auf der gewünschten Seite der Sichtlinie
                double cross = (tx - 300.0) * (s.jointY() + 120.0) - (ty + 120.0) * (s.jointX() - 300.0);
                assertTrue(cross * bend >= -1e-9);
            }
        }
    }

    @Test
    void targetsOutOfReachAreClampedAlongTheLineOfSight() {
        double l1 = 100.0;
        double l2 = 100.0;
        TwoBoneIk2D.Solution s = TwoBoneIk2D.solve(10.0, 20.0, l1, l2, 10.0 + 300.0, 20.0 + 400.0, 1);
        assertFalse(s.reached());
        assertEquals(0.0, s.lowerAngle(), 1e-6);
        assertEquals(10.0 + 120.0, s.endX(), 1e-6);
        assertEquals(20.0 + 160.0, s.endY(), 1e-6);
        assertEquals(Math.atan2(400.0, 300.0), s.upperAngle(), 1e-6);
        // Ziel exakt im Zentrum: unterhalb der Mindestreichweite, kein NaN
        TwoBoneIk2D.Solution inner = TwoBoneIk2D.solve(0.0, 0.0, 100.0, 40.0, 0.0, 0.0, -1);
        assertFalse(inner.reached());
        assertFalse(Double.isNaN(inner.endX()) || Double.isNaN(inner.endY()));
        assertEquals(60.0, Math.hypot(inner.endX(), inner.endY()), 1e-6);
    }

    @Test
    void poleTargetSelectsTheBendSide() {
        TwoBoneIk2D.Solution up = TwoBoneIk2D.solveWithPole(0.0, 0.0, 50.0, 50.0, 60.0, 0.0, 30.0, 100.0);
        TwoBoneIk2D.Solution down = TwoBoneIk2D.solveWithPole(0.0, 0.0, 50.0, 50.0, 60.0, 0.0, 30.0, -100.0);
        assertTrue(up.jointY() > 0.0);
        assertTrue(down.jointY() < 0.0);
        assertEquals(up.jointX(), down.jointX(), 1e-9);
        assertEquals(0.0, Math.hypot(up.endX() - 60.0, up.endY()), 1e-9);
    }

    @Test
    void rejectsNonPositiveLengths() {
        assertThrows(IllegalArgumentException.class, () -> TwoBoneIk2D.solve(0, 0, 0.0, 5.0, 1, 1, 1));
    }
}
