package de.swfdtf.graphics;

import de.swfdtf.graphics.MeasureTape3D.Box;
import de.swfdtf.graphics.MeasureTape3D.Hit;
import de.swfdtf.graphics.MeasureTape3D.Ray;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link MeasureTape3D} (Kapitel 4, Ziel #1779). */
class Ch04A8MeasureTapeTest {

    private static final double TOL = MeasureTape3D.EXACT_TOLERANCE_METERS;

    @Test
    void ch04a8_1779_distanceBetweenTwoReferenceCubesIsExactWithinOneMillimetre() {
        Box cubeA = Box.axisAligned(new Vec3(0.0, 0.0, 0.0), new Vec3(0.5, 0.5, 0.5));
        Box cubeB = Box.axisAligned(new Vec3(3.0, 0.0, 0.0), new Vec3(0.5, 0.5, 0.5));

        Hit hitA = MeasureTape3D.raycast(new Ray(new Vec3(-10.0, 0.0, 0.0), Vec3.UNIT_X), cubeA).orElseThrow();
        Hit hitB = MeasureTape3D.raycast(new Ray(new Vec3(-10.0, 0.0, 0.0), Vec3.UNIT_X), cubeB).orElseThrow();

        assertEquals(-0.5, hitA.point().x(), 1.0e-12);
        assertEquals(2.5, hitB.point().x(), 1.0e-12);
        assertEquals(3.0, MeasureTape3D.distance(hitA.point(), hitB.point()), TOL);
    }

    @Test
    void ch04a8_1779_rotatedAndScaledCubeIsHitThroughItsRealFaces() {
        double yaw = Math.toRadians(30.0);
        Box rotated = Box.yawRotated(new Vec3(0.0, 0.0, 10.0), yaw, new Vec3(1.0, 0.5, 2.0));
        Hit hit = MeasureTape3D.raycast(new Ray(Vec3.ZERO, Vec3.UNIT_Z), rotated).orElseThrow();

        assertEquals(8.0, hit.distance(), 1.0e-9);
        assertEquals(8.0, hit.point().z(), 1.0e-9);
        assertEquals(8.0, MeasureTape3D.distance(Vec3.ZERO, hit.point()), TOL);
        Vec3 expectedNormal = new Vec3(Math.cos(yaw), 0.0, -Math.sin(yaw));
        assertEquals(1.0, hit.normal().dot(expectedNormal), 1.0e-9);
    }

    @Test
    void ch04a8_1779_nearestHitPicksFrontmostCube() {
        Box far = Box.axisAligned(new Vec3(8.0, 0.0, 0.0), new Vec3(1.0, 1.0, 1.0));
        Box near = Box.axisAligned(new Vec3(4.0, 0.0, 0.0), new Vec3(0.5, 0.5, 0.5));

        Optional<Hit> hit = MeasureTape3D.nearestHit(new Ray(Vec3.ZERO, Vec3.UNIT_X), List.of(far, near));

        assertTrue(hit.isPresent());
        assertEquals(3.5, hit.get().distance(), 1.0e-9);
        assertTrue(hit.get().box() == near);
    }

    @Test
    void ch04a8_1779_missAndOriginInsideReturnNoHit() {
        Box cube = Box.axisAligned(Vec3.ZERO, new Vec3(1.0, 1.0, 1.0));

        assertFalse(MeasureTape3D.raycast(new Ray(new Vec3(-5.0, 3.0, 0.0), Vec3.UNIT_X), cube).isPresent());
        assertFalse(MeasureTape3D.raycast(new Ray(Vec3.ZERO, Vec3.UNIT_X), cube).isPresent());
        assertFalse(MeasureTape3D.raycast(new Ray(new Vec3(5.0, 0.0, 0.0), Vec3.UNIT_X), cube).isPresent());
    }

    @Test
    void ch04a8_1779_heightAndAngleAreExact() {
        assertEquals(2.5, MeasureTape3D.height(new Vec3(4.0, 0.0, 1.0), new Vec3(4.0, 2.5, 1.0)), TOL);
        assertEquals(90.0, MeasureTape3D.angleDegrees(new Vec3(1.0, 0.0, 0.0), Vec3.ZERO,
                new Vec3(0.0, 1.0, 0.0)), 1.0e-9);
        assertEquals(53.13010235, MeasureTape3D.inclinationDegrees(Vec3.ZERO, new Vec3(3.0, 4.0, 0.0)), 1.0e-6);
    }

    @Test
    void ch04a8_1779_invalidBoxAndRayArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Box(Vec3.ZERO, Vec3.UNIT_X, Vec3.UNIT_X,
                Vec3.UNIT_Z, new Vec3(1.0, 1.0, 1.0)));
        assertThrows(IllegalArgumentException.class, () -> Box.axisAligned(Vec3.ZERO, new Vec3(0.0, 1.0, 1.0)));
        assertThrows(IllegalArgumentException.class, () -> new Ray(Vec3.ZERO, Vec3.ZERO));
    }
}
