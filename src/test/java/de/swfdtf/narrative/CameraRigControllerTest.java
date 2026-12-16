package de.swfdtf.narrative;

import de.swfdtf.math.Easing;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #4238}: Kamerafahrt über 60 Frames erreicht den Ziel-Transform mit {@code < 0,001}. */
class CameraRigControllerTest {

    private static final float TOLERANCE = 0.001f;

    private static CameraRigController rig() {
        return new CameraRigController(new Vector3f(0f, 1f, 10f), new Vector3f(0f, 1f, 0f), 60f);
    }

    @Test
    void sixtyFrameMoveReachesTargetTransformForEveryEasing() {
        for (Easing.EaseType ease : Easing.EaseType.values()) {
            CameraRigController rig = rig();
            rig.dolly(4f, 60, ease);
            rig.pan(2f, 0.5f, 60, ease);
            rig.focusTarget(new Vector3f(3f, 2f, -1f), 60, ease);
            rig.zoom(35f, 60, ease);
            rig.letterbox(0.12f, 60, ease);
            rig.shake(0.5f, 60);
            for (int f = 0; f < 60; f++) {
                assertFalse(rig.idle(), "zu früh fertig in Frame " + f);
                rig.advance();
            }
            assertTrue(rig.idle());

            // Erwartung unabhängig berechnet: dolly -4 in z, pan (2, 0.5), Fokuspunkt absolut.
            Matrix4f expected = new Matrix4f().setLookAt(2f, 1.5f, 6f, 3f, 2f, -1f, 0f, 1f, 0f);
            assertMatrix(expected, rig.viewMatrix(new Matrix4f()));
            Matrix4f projection = new Matrix4f().setPerspective((float) Math.toRadians(35), 16f / 9f, 0.1f, 1000f);
            assertMatrix(projection, rig.projectionMatrix(16f / 9f, new Matrix4f()));
            assertEquals(0.12f, rig.letterboxFraction(), TOLERANCE);
        }
    }

    @Test
    void easingAndShakeAffectIntermediateFramesOnly() {
        CameraRigController linear = rig();
        CameraRigController eased = rig();
        linear.dolly(4f, 60, Easing.EaseType.LINEAR);
        eased.dolly(4f, 60, Easing.EaseType.EASE_IN);
        for (int f = 0; f < 30; f++) {
            linear.advance();
            eased.advance();
        }
        assertEquals(8f, linear.position().z, TOLERANCE);
        assertTrue(eased.position().z > 8.1f, "ease_in muss in der Mitte zurückliegen");

        CameraRigController shaking = rig();
        Matrix4f still = shaking.viewMatrix(new Matrix4f());
        shaking.shake(1f, 10);
        shaking.advance();
        assertNotEquals(still, shaking.viewMatrix(new Matrix4f()));
        for (int f = 0; f < 9; f++) {
            shaking.advance();
        }
        assertMatrix(still, shaking.viewMatrix(new Matrix4f()));
    }

    @Test
    void invalidMovesAreRejected() {
        CameraRigController rig = rig();
        assertThrows(IllegalArgumentException.class, () -> rig.dolly(10f, 60, Easing.EaseType.LINEAR));
        assertThrows(IllegalArgumentException.class, () -> rig.zoom(180f, 60, Easing.EaseType.LINEAR));
        assertThrows(IllegalArgumentException.class, () -> rig.letterbox(0.6f, 60, Easing.EaseType.LINEAR));
        assertThrows(IllegalArgumentException.class, () -> rig.zoom(30f, 0, Easing.EaseType.LINEAR));
        assertTrue(rig.idle());
    }

    private static void assertMatrix(Matrix4f expected, Matrix4f actual) {
        float[] e = expected.get(new float[16]);
        float[] a = actual.get(new float[16]);
        for (int i = 0; i < 16; i++) {
            assertEquals(e[i], a[i], TOLERANCE, "Element " + i);
        }
    }
}
