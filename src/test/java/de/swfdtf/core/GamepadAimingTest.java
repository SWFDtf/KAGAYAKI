package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für Flick-Stick ({@code #2430}) und Gyro-Real-World-Sensitivity ({@code #2431}). */
class GamepadAimingTest {

    @Test
    void flickRightTurnsExactlyNinetyDegreesWithinHundredMillisecondsWithoutOvershoot() {
        for (int fps : new int[] {60, 120, 144, 240, 1000}) {
            FlickStickSolver solver = new FlickStickSolver();
            double dt = 1.0 / fps;
            double yaw = 0.0;
            double previous = 0.0;
            double time = 0.0;
            double yawAtHundredMs = Double.NaN;
            for (int frame = 0; frame < fps / 2; frame++) {
                yaw += solver.update(1.0, 0.0, dt);
                time += dt;
                assertTrue(yaw <= 90.0 + 1e-9, fps + " Hz: Überschwinger " + yaw);
                assertTrue(yaw >= previous - 1e-12, fps + " Hz: nicht monoton");
                previous = yaw;
                if (time <= 0.100 + 1e-9) {
                    yawAtHundredMs = yaw;
                } else {
                    assertFalse(solver.flicking(), fps + " Hz: Rampe läuft nach 100 ms noch");
                }
            }
            // Stand am letzten Frame innerhalb der 100-ms-Rampe.
            assertEquals(90.0, yawAtHundredMs, 0.1, fps + " Hz");
            assertEquals(90.0, yaw, 1e-9, fps + " Hz (gehalten)");
        }
    }

    @Test
    void flickDirectionsAndContinuousRotationAfterFlick() {
        FlickStickSolver left = new FlickStickSolver();
        double yaw = 0.0;
        for (int i = 0; i < 20; i++) {
            yaw += left.update(-1.0, 0.0, 0.01);
        }
        assertEquals(-90.0, yaw, 1e-9);

        FlickStickSolver solver = new FlickStickSolver();
        yaw = 0.0;
        for (int i = 0; i < 20; i++) {
            yaw += solver.update(0.0, 1.0, 0.01);
        }
        assertEquals(0.0, yaw, 1e-9);
        // Stick hält Schwelle und wandert im Kreis um 45° nach rechts → stufenlose Rotation um +45°.
        for (int step = 1; step <= 45; step++) {
            double rad = Math.toRadians(step);
            yaw += solver.update(Math.sin(rad), Math.cos(rad), 0.01);
        }
        assertEquals(45.0, yaw, 1e-9);
        assertTrue(solver.engaged());
        // Unter der Schwelle (0,5 < 0,85): keine Bewegung.
        assertEquals(0.0, solver.update(0.5, 0.0, 0.01));
        assertFalse(solver.engaged());
    }

    @Test
    void fourTimesRwsTurnsFortyFiveDegreeSwingIntoExactlyOneEightyIndependentOfFramerate() {
        GyroRwsScaler rws = new GyroRwsScaler(4.0);
        double reference = Double.NaN;
        for (int fps : new int[] {30, 60, 90, 144, 240, 500}) {
            // 45° Schwenk in 0,5 s (90 °/s), exakt aufgeteilt auf die Frames der jeweiligen Rate.
            int frames = fps / 2;
            double rate = 45.0 / (frames / (double) fps);
            double camera = 0.0;
            for (int i = 0; i < frames; i++) {
                camera += rws.cameraDegrees(rate, 1.0 / fps);
            }
            assertEquals(180.0, camera, 1e-9, fps + " Hz");
            if (Double.isNaN(reference)) {
                reference = camera;
            }
            assertEquals(reference, camera, 1e-9);
        }
        // 1.0x RWS: 360° Controller = 360° Kamera.
        assertEquals(360.0, new GyroRwsScaler(1.0).cameraDegrees(360.0, 1.0), 1e-12);
        // Deterministisch: identische Eingaben → bitgleiche Ausgabe.
        assertEquals(Double.doubleToRawLongBits(rws.cameraDegrees(90.0, 1.0 / 60)),
                Double.doubleToRawLongBits(new GyroRwsScaler(4.0).cameraDegrees(90.0, 1.0 / 60)));
    }

    @Test
    void accelerationCurveInterpolatesBetweenThresholds() {
        GyroRwsScaler curve = new GyroRwsScaler(1.0, 4.0, 20.0, 120.0);
        assertEquals(1.0, curve.sensitivityAt(10.0));
        assertEquals(2.5, curve.sensitivityAt(70.0), 1e-12);
        assertEquals(4.0, curve.sensitivityAt(-500.0));
        double[] both = curve.cameraDegrees(0.0, 200.0, 0.5);
        assertEquals(0.0, both[0]);
        assertEquals(400.0, both[1], 1e-12);
        // Framerate-unabhängig auch mit Kurve bei konstanter Geschwindigkeit (70 °/s → 2.5x).
        double at60 = 0.0;
        for (int i = 0; i < 60; i++) {
            at60 += curve.cameraDegrees(70.0, 1.0 / 60);
        }
        double at144 = 0.0;
        for (int i = 0; i < 144; i++) {
            at144 += curve.cameraDegrees(70.0, 1.0 / 144);
        }
        assertEquals(175.0, at60, 1e-9);
        assertEquals(at60, at144, 1e-9);
    }
}
