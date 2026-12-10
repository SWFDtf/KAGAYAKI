package de.swfdtf.graphics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1639}: Kleine Zielbewegungen innerhalb der Dead-Zone lassen die Kamera-Matrix unverändert; das
 * Verlassen der Soft-Zone klemmt hart ab.
 */
class FramingTransposerTest {

    private static final double ASPECT = 16.0 / 9.0;
    private static final double DEAD_W = 0.2;
    private static final double DEAD_H = 0.15;
    private static final double SOFT_W = 0.6;
    private static final double SOFT_H = 0.5;

    private static VirtualCamera.State start() {
        return new VirtualCamera.State(new Vec3(0, 0, 10), Quat.IDENTITY, 60.0, 10.0, 2.8);
    }

    private static FramingTransposer.Settings settings(double lookAheadTime) {
        return new FramingTransposer.Settings(DEAD_W, DEAD_H, SOFT_W, SOFT_H, 0.3, 0.3, ASPECT, lookAheadTime, 0.1,
                0.5);
    }

    private static float[] viewMatrix(VirtualCamera.State state) {
        CameraBrain brain = new CameraBrain(CameraBrain.BlendCurve.CUT, 0.0);
        brain.register(new VirtualCamera("c", 1, state));
        brain.update(0.0);
        return brain.viewMatrix(new float[16]);
    }

    @Test
    void smallTargetMotionInsideDeadZoneLeavesCameraMatrixUnchanged() {
        for (double lookAhead : new double[]{0.0, 0.2}) {
            FramingTransposer t = new FramingTransposer(settings(lookAhead), start());
            VirtualCamera.State initial = t.state();
            float[] before = viewMatrix(initial);
            for (int frame = 0; frame < 240; frame++) {
                double time = frame / 60.0;
                Vec3 target = new Vec3(0.3 * Math.sin(Math.PI * time), 0.2 * Math.sin(2.0 * Math.PI * time), 0.0);
                VirtualCamera.State s = t.update(target, 1.0 / 60.0);
                assertSame(initial, s, "Dead-Zone: Zustand unverändert in Frame " + frame);
            }
            assertArrayEquals(before, viewMatrix(t.state()), 0.0f, "View-Matrix bitgleich (Look-Ahead " + lookAhead
                    + ")");
        }
    }

    @Test
    void softZoneFollowsDampedAndSettlesOnDeadZoneEdgeWithoutOvershoot() {
        FramingTransposer t = new FramingTransposer(settings(0.0), start());
        double halfWidth = 10.0 * Math.tan(Math.toRadians(30.0)) * ASPECT;
        Vec3 target = new Vec3(0.4 * halfWidth, 0.0, 0.0);
        t.update(target, 1.0 / 60.0);
        double previous = t.screenPosition(target)[0];
        assertTrue(previous < 0.4 && previous > DEAD_W, "nach einem Tick erst teilweise nachgeführt: " + previous);
        for (int i = 0; i < 600; i++) {
            t.update(target, 1.0 / 60.0);
            double nx = t.screenPosition(target)[0];
            assertTrue(nx <= previous + 1e-12, "monoton, kein Überschwingen");
            assertTrue(nx >= DEAD_W - 1e-9, "nie über den Dead-Zone-Rand hinaus");
            previous = nx;
        }
        assertEquals(DEAD_W, previous, 1e-3, "landet am Dead-Zone-Rand");
    }

    @Test
    void leavingSoftZoneClampsHardInTheSameTick() {
        for (double[] jump : new double[][]{{1.5, 0.0}, {-1.5, 0.0}, {0.0, 1.2}, {0.0, -1.2}, {1.5, -1.2}}) {
            FramingTransposer t = new FramingTransposer(settings(0.0), start());
            double halfWidth = 10.0 * Math.tan(Math.toRadians(30.0)) * ASPECT;
            double halfHeight = 10.0 * Math.tan(Math.toRadians(30.0));
            Vec3 target = new Vec3(jump[0] * halfWidth, jump[1] * halfHeight, 0.0);
            t.update(target, 1.0 / 60.0);
            double[] n = t.screenPosition(target);
            assertTrue(Math.abs(n[0]) <= SOFT_W + 1e-9, "X liegt höchstens auf dem Soft-Zonen-Rand: " + n[0]);
            assertTrue(Math.abs(n[1]) <= SOFT_H + 1e-9, "Y liegt höchstens auf dem Soft-Zonen-Rand: " + n[1]);
            if (Math.abs(jump[0]) > 1.0) {
                assertTrue(Math.abs(n[0]) > DEAD_W, "ungedämpfter Anteil nur bis zum Soft-Rand");
            }
        }
    }

    @Test
    void zeroDampingFollowsInstantlyToDeadZoneEdge() {
        FramingTransposer.Settings s = new FramingTransposer.Settings(DEAD_W, DEAD_H, SOFT_W, SOFT_H, 0.0, 0.0,
                ASPECT, 0.0, 0.0, 0.0);
        FramingTransposer t = new FramingTransposer(s, start());
        Vec3 target = new Vec3(4.0, 2.0, 0.0);
        t.update(target, 1.0 / 60.0);
        double[] n = t.screenPosition(target);
        assertEquals(DEAD_W, n[0], 1e-9);
        assertEquals(DEAD_H, n[1], 1e-9);
    }

    @Test
    void dampingIsFrameRateIndependent() {
        double halfWidth = 10.0 * Math.tan(Math.toRadians(30.0)) * ASPECT;
        Vec3 target = new Vec3(0.4 * halfWidth, 0.0, 0.0);
        double[] result = new double[2];
        int[] rates = {30, 240};
        for (int r = 0; r < rates.length; r++) {
            FramingTransposer t = new FramingTransposer(settings(0.0), start());
            for (int i = 0; i < rates[r]; i++) {
                t.update(target, 1.0 / rates[r]);
            }
            result[r] = t.screenPosition(target)[0];
        }
        assertEquals(result[0], result[1], 1e-9, "nach 1 s gleiche Position bei 30 und 240 Hz");
    }

    @Test
    void lookAheadLeadsMovingTargetAndStaysBounded() {
        double lead = 0.0;
        double plain = 0.0;
        for (int variant = 0; variant < 2; variant++) {
            FramingTransposer t = new FramingTransposer(new FramingTransposer.Settings(0.05, 0.05, 0.6, 0.5, 0.2,
                    0.2, ASPECT, variant == 0 ? 0.0 : 0.4, 0.1, 1.5), start());
            Vec3 target = Vec3.ZERO;
            for (int i = 0; i < 360; i++) {
                target = new Vec3(i / 60.0 * 2.0, 0.0, 0.0);
                t.update(target, 1.0 / 60.0);
            }
            double nx = t.screenPosition(target)[0];
            if (variant == 0) {
                plain = nx;
            } else {
                lead = nx;
            }
        }
        assertTrue(lead < plain - 0.02, "mit Look-Ahead liegt das Ziel weiter hinter der Mitte: " + lead + " vs "
                + plain);
    }

    @Test
    void movementChangesStateObjectButKeepsOrientationAndLens() {
        FramingTransposer t = new FramingTransposer(settings(0.0), start());
        VirtualCamera.State before = t.state();
        VirtualCamera.State after = t.update(new Vec3(20.0, 0.0, 0.0), 1.0 / 60.0);
        assertNotSame(before, after);
        assertEquals(before.rotation(), after.rotation());
        assertEquals(before.fovDegrees(), after.fovDegrees());
        assertEquals(before.position().z(), after.position().z(), 1e-12, "nur seitlich verschoben");
    }

    @Test
    void invalidSettingsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FramingTransposer.Settings(0.5, 0.1, 0.3, 0.5, 0, 0,
                ASPECT, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new FramingTransposer.Settings(0.1, 0.1, 0.3, 1.5, 0, 0,
                ASPECT, 0, 0, 0));
    }
}
