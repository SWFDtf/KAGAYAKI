package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link DioramaTurntable} (#1763). */
class DioramaTurntableTest {

    private static final double FOV_Y = Math.toRadians(45.0);
    private static final double ASPECT = 16.0 / 9.0;

    /** Kleinste (r = 0,01 m) und größte (r = 10 m) Sphere füllen den Rahmen gleich stark. */
    @Test
    void smallRingAndLargeStatueFillFrameEqually() {
        double small = fillRatio(0.01);
        double large = fillRatio(10.0);
        assertEquals(1.0, small, 1e-9);
        assertEquals(1.0, large, 1e-9);
    }

    /** Der Turntable hält den Abstand zum Mittelpunkt der Sphere, egal welcher Winkel. */
    @Test
    void turntableOrbitKeepsDistanceToSphereCentre() {
        Vec3 center = new Vec3(3.0, 1.0, -2.0);
        for (int i = 0; i < 36; i++) {
            Vec3 cam = DioramaTurntable.cameraOnTurntable(center, 4.0, Math.toRadians(i * 10.0), Math.toRadians(20.0));
            double dist = Math.sqrt(sq(cam.x() - center.x()) + sq(cam.y() - center.y()) + sq(cam.z() - center.z()));
            assertEquals(4.0, dist, 1e-9);
        }
    }

    /** Das Drei-Punkt-Licht hat Key als hellstes Licht, Fill schwächer und Rim von hinten. */
    @Test
    void threePointRigHasKeyFillRimOrder() {
        DioramaTurntable.Light[] rig = DioramaTurntable.threePointRig();
        assertEquals(3, rig.length);
        assertEquals(1.0, rig[0].intensity(), 1e-12);
        assertTrue(rig[1].intensity() < rig[0].intensity());
        assertTrue(rig[2].direction().z() < 0.0, "Rim kommt von hinten");
        for (DioramaTurntable.Light light : rig) {
            double len = Math.sqrt(sq(light.direction().x()) + sq(light.direction().y())
                    + sq(light.direction().z()));
            assertEquals(1.0, len, 1e-12);
        }
    }

    /** Das Framing hält den Abstand bei größerem Radius proportional, so wie es die Sphere verlangt. */
    @Test
    void framingDistanceScalesLinearlyWithRadius() {
        double near = DioramaTurntable.framingDistance(1.0, FOV_Y, ASPECT, 1.0);
        double far = DioramaTurntable.framingDistance(10.0, FOV_Y, ASPECT, 1.0);
        assertEquals(10.0, far / near, 1e-9);
    }

    /**
     * Anteil des Bildes, den die Sphere belegt, normiert auf 1 bei genau passendem Framing.
     *
     * @param radius Radius der Sphere
     * @return Füllgrad
     */
    private static double fillRatio(double radius) {
        double distance = DioramaTurntable.framingDistance(radius, FOV_Y, ASPECT, 1.0);
        double hFov = 2.0 * Math.atan(Math.tan(FOV_Y * 0.5) * ASPECT);
        double halfMin = Math.min(FOV_Y, hFov) * 0.5;
        return (radius / distance) / Math.sin(halfMin);
    }

    private static double sq(double v) {
        return v * v;
    }
}
