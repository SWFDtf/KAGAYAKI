package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1701}: 30 FPS und 144 FPS erreichen den Zielwert bei t = 1,0 s innerhalb 0,5 % Toleranz. */
class SmoothDampExactTest {

    private static final double SMOOTH_TIME = 0.25;
    private static final double TOLERANCE = 0.005;

    private static double scalarAt(double fps, double seconds) {
        SmoothDampExact.Scalar s = new SmoothDampExact.Scalar(0.0, 0.0);
        int steps = (int) Math.round(seconds * fps);
        double dt = 1.0 / fps;
        for (int i = 0; i < steps; i++) {
            s = SmoothDampExact.step(s, 1.0, SMOOTH_TIME, dt);
        }
        return s.value();
    }

    @Test
    void scalarReachesTargetAtOneSecondWithinHalfPercentAtBothFramerates() {
        double at30 = scalarAt(30.0, 1.0);
        double at144 = scalarAt(144.0, 1.0);
        assertEquals(1.0, at30, TOLERANCE, "30 FPS");
        assertEquals(1.0, at144, TOLERANCE, "144 FPS");
        assertTrue(Math.abs(at30 - at144) <= TOLERANCE, "Framerate-Abweichung " + (at30 - at144));
    }

    @Test
    void vectorReachesTargetAtOneSecondWithinHalfPercentAtBothFramerates() {
        Vec3 target = new Vec3(2.0, -1.0, 0.5);
        Vec3 max30 = runVector(30.0, target);
        Vec3 max144 = runVector(144.0, target);
        double tol = TOLERANCE * target.length();
        assertTrue(max30.sub(target).length() <= tol, "30 FPS: " + max30);
        assertTrue(max144.sub(target).length() <= tol, "144 FPS: " + max144);
        assertTrue(max30.sub(max144).length() <= tol, "Framerate-Abweichung");
    }

    @Test
    void scalarNeverOvershootsTheTarget() {
        SmoothDampExact.Scalar s = new SmoothDampExact.Scalar(0.0, 40.0);
        double maxValue = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < 400; i++) {
            s = SmoothDampExact.step(s, 1.0, SMOOTH_TIME, 0.25);
            maxValue = Math.max(maxValue, s.value());
        }
        assertTrue(maxValue <= 1.0 + 1e-9, "Überschwingen " + maxValue);
    }

    @Test
    void orientationConvergesToTargetAtBothFramerates() {
        Quat target = Quat.fromAxisAngle(new Vec3(0.0, 1.0, 0.0), Math.toRadians(90.0));
        double at30 = angleAfter(30.0, target);
        double at144 = angleAfter(144.0, target);
        double initial = Math.toRadians(90.0);
        assertTrue(at30 <= TOLERANCE * initial, "30 FPS Restwinkel " + at30);
        assertTrue(at144 <= TOLERANCE * initial, "144 FPS Restwinkel " + at144);
    }

    private static Vec3 runVector(double fps, Vec3 target) {
        SmoothDampExact.Vector s = new SmoothDampExact.Vector(Vec3.ZERO, Vec3.ZERO);
        int steps = (int) Math.round(fps);
        for (int i = 0; i < steps; i++) {
            s = SmoothDampExact.step(s, target, SMOOTH_TIME, 1.0 / fps);
        }
        return s.value();
    }

    private static double angleAfter(double fps, Quat target) {
        SmoothDampExact.Rotation s = new SmoothDampExact.Rotation(Quat.IDENTITY, Vec3.ZERO);
        int steps = (int) Math.round(fps);
        for (int i = 0; i < steps; i++) {
            s = SmoothDampExact.step(s, target, SMOOTH_TIME, 1.0 / fps);
        }
        Quat diff = target.mul(s.orientation().conjugate());
        return SmoothDampExact.log(diff).length();
    }
}
