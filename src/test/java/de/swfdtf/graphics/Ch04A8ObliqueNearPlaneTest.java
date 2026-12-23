package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ObliqueNearPlane} (Kapitel 4, Ziel #1795). */
class Ch04A8ObliqueNearPlaneTest {

    private static final Matrix4f PROJECTION = new Matrix4f().perspective(
            (float) Math.toRadians(60.0), 16.0f / 9.0f, 0.1f, 100.0f);

    @Test
    void ch04a8_1795_geometryBetweenCameraAndPortalVanishesWhileBeyondStaysComplete() {
        Vector4f portal = new Vector4f(0.0f, 0.0f, -1.0f, -5.0f);
        Matrix4f oblique = ObliqueNearPlane.apply(PROJECTION, portal);

        assertTrue(clipSum(oblique, 0.0f, 0.0f, -3.0f) < 0.0f, "Geometrie vor dem Portal muss verschwinden");
        assertTrue(clipSum(oblique, 0.0f, 0.0f, -5.0001f) > 0.0f, "Geometrie knapp hinter dem Portal bleibt");
        assertTrue(clipSum(oblique, 0.0f, 0.0f, -7.0f) > 0.0f, "Geometrie hinter dem Portal bleibt");
    }

    @Test
    void ch04a8_1795_sweepOfObliquePlanesMatchesSideOfPlaneForEveryPoint() {
        int checked = 0;
        for (int yawDeg = -60; yawDeg <= 60; yawDeg += 20) {
            for (int pitchDeg = -60; pitchDeg <= 60; pitchDeg += 20) {
                for (int offset = 2; offset <= 20; offset += 6) {
                    Vector4f plane = planeFacing(yawDeg, pitchDeg, -offset);
                    Matrix4f oblique = ObliqueNearPlane.apply(PROJECTION, plane);
                    for (float x = -20.0f; x <= 20.0f; x += 4.0f) {
                        for (float y = -10.0f; y <= 10.0f; y += 5.0f) {
                            for (float z = -0.5f; z >= -60.0f; z -= 5.5f) {
                                float side = plane.x * x + plane.y * y + plane.z * z + plane.w;
                                if (Math.abs(side) < 1.0e-3f) {
                                    continue;
                                }
                                float sum = clipSum(oblique, x, y, z);
                                assertTrue(Math.signum(sum) == Math.signum(side),
                                        "Vorzeichen falsch bei yaw=" + yawDeg + " pitch=" + pitchDeg
                                                + " p=(" + x + "," + y + "," + z + ")");
                                checked++;
                            }
                        }
                    }
                }
            }
        }
        assertTrue(checked > 1000, "zu wenige Punkte geprüft: " + checked);
    }

    @Test
    void ch04a8_1795_onlyNearRowChangesSoXyAndWStayIdentical() {
        Matrix4f oblique = ObliqueNearPlane.apply(PROJECTION, new Vector4f(0.0f, 0.0f, -1.0f, -5.0f));
        float[] before = new float[16];
        float[] after = new float[16];
        PROJECTION.get(before);
        oblique.get(after);
        for (int column = 0; column < 4; column++) {
            for (int row = 0; row < 4; row++) {
                if (row != 2) {
                    assertEquals(before[column * 4 + row], after[column * 4 + row], 0.0f,
                            "Zeile " + row + " darf sich nicht ändern");
                }
            }
        }
    }

    @Test
    void ch04a8_1795_cameraExactlyOnPlaneStillHonoursSideRule() {
        Vector4f plane = new Vector4f(0.0f, 0.0f, -1.0f, 0.0f);
        Matrix4f oblique = ObliqueNearPlane.apply(PROJECTION, plane);
        assertTrue(clipSum(oblique, 0.0f, 0.0f, -1.0f) > 0.0f);
        assertTrue(clipSum(oblique, 0.0f, 0.0f, 1.0f) < 0.0f);
    }

    @Test
    void ch04a8_1795_planeFacingTheCameraIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ObliqueNearPlane.apply(PROJECTION, new Vector4f(0.0f, 0.0f, 1.0f, 5.0f)));
    }

    private static float clipSum(Matrix4f projection, float x, float y, float z) {
        Vector4f clip = projection.transform(new Vector4f(x, y, z, 1.0f));
        return clip.z + clip.w;
    }

    private static Vector4f planeFacing(int yawDeg, int pitchDeg, float d) {
        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(pitchDeg);
        float nx = (float) (Math.sin(yaw) * Math.cos(pitch));
        float ny = (float) Math.sin(pitch);
        float nz = (float) (-Math.cos(yaw) * Math.cos(pitch));
        return new Vector4f(nx, ny, nz, d);
    }
}
