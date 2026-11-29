package de.swfdtf.graphics;

import de.swfdtf.core.Xxh3;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link CameraBrain} und {@link VirtualCamera} ({@code #1627}).
 */
class CameraBrainTest {

    private static final double DT = 1.0 / 60.0;
    private static final int TICKS = 180;

    /**
     * Golden-Hash (XXH3-64 über alle View-/Projektionsmatrizen des Szenarios, Little-Endian-Floatbits).
     * Ermittelt auf macOS ARM64; jede Plattform muss exakt diesen Wert liefern.
     */
    private static final long GOLDEN_HASH = 0xECAC1EC6DA8A8486L;

    private static VirtualCamera.State state(double x, double y, double z, Quat rotation, double fov, double focus,
                                             double aperture) {
        return new VirtualCamera.State(new Vec3(x, y, z), rotation, fov, focus, aperture);
    }

    /** Szenario: Prioritätswechsel A→B, Unterbrechung mitten in der Überblendung, Deaktivierung, bewegte Kamera. */
    private static long runScenario(CameraBrain.BlendCurve curve) {
        CameraBrain brain = new CameraBrain(curve, 1.0);
        VirtualCamera wide = new VirtualCamera("wide", 10,
                state(0.0, 2.0, 10.0, Quat.fromAxisAngle(Vec3.UNIT_X, -0.1), 60.0, 10.0, 2.8));
        Quat closeRot = Quat.fromAxisAngle(Vec3.UNIT_Y, 0.6).mul(Quat.fromAxisAngle(Vec3.UNIT_X, -0.2));
        VirtualCamera close = new VirtualCamera("close", 5, state(3.0, 1.5, 2.0, closeRot, 35.0, 2.0, 1.4));
        brain.register(wide);
        brain.register(close);
        ByteBuffer bytes = ByteBuffer.allocate(TICKS * 32 * Float.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        float[] view = new float[16];
        float[] proj = new float[16];
        for (int tick = 0; tick < TICKS; tick++) {
            if (tick == 30) {
                close.setPriority(20);
            }
            if (tick == 75) {
                wide.setPriority(30);
            }
            if (tick == 150) {
                wide.setEnabled(false);
            }
            double t = tick * DT;
            close.setState(state(3.0 + 0.5 * StrictMath.sin(t), 1.5, 2.0 - t * 0.25,
                    closeRot.mul(Quat.fromAxisAngle(Vec3.UNIT_Y, 0.1 * t)), 35.0, 2.0 + t, 1.4));
            brain.update(DT);
            brain.viewMatrix(view);
            brain.projectionMatrix(16.0 / 9.0, 0.1, 500.0, proj);
            for (float f : view) {
                bytes.putInt(Float.floatToRawIntBits(f));
            }
            for (float f : proj) {
                bytes.putInt(Float.floatToRawIntBits(f));
            }
        }
        return Xxh3.hash64(bytes.array());
    }

    @Test
    void priorityChangeProducesBitIdenticalMatricesWithFixedDt() {
        long first = runScenario(CameraBrain.BlendCurve.EASE_IN_OUT);
        long second = runScenario(CameraBrain.BlendCurve.EASE_IN_OUT);
        System.out.printf("CameraBrain: Golden-Hash 0x%016XL%n", first);
        assertEquals(first, second, "zwei Läufe müssen bitidentisch sein");
        assertEquals(GOLDEN_HASH, first, "plattformübergreifender Golden-Hash");
        assertTrue(first != runScenario(CameraBrain.BlendCurve.LINEAR), "Kurve muss das Ergebnis beeinflussen");
    }

    @Test
    void highestPriorityWinsAndBlendsPositionRotationFovAndDepthOfField() {
        CameraBrain brain = new CameraBrain(CameraBrain.BlendCurve.LINEAR, 1.0);
        VirtualCamera a = new VirtualCamera("a", 10, state(0, 0, 0, Quat.IDENTITY, 60, 10, 2.8));
        VirtualCamera b = new VirtualCamera("b", 5,
                state(10, 0, 0, Quat.fromAxisAngle(Vec3.UNIT_Y, Math.PI / 2), 30, 2, 1.4));
        brain.register(a);
        brain.register(b);
        assertThrows(IllegalStateException.class, () -> brain.viewMatrix(new float[16]));
        brain.update(DT);
        assertSame(a, brain.liveCamera());
        assertFalse(brain.isBlending());
        assertEquals(60.0, brain.output().fovDegrees());

        b.setPriority(20);
        for (int i = 0; i < 30; i++) {
            brain.update(DT);
        }
        assertSame(b, brain.liveCamera());
        assertTrue(brain.isBlending());
        VirtualCamera.State mid = brain.output();
        assertEquals(0.5, brain.blendProgress(), 1e-9);
        assertEquals(5.0, mid.position().x(), 1e-9);
        assertEquals(45.0, mid.fovDegrees(), 1e-9);
        assertEquals(6.0, mid.focusDistance(), 1e-9);
        assertEquals(2.1, mid.aperture(), 1e-9);
        double yaw = 2.0 * Math.atan2(mid.rotation().y(), mid.rotation().w());
        assertTrue(yaw > 0.3 && yaw < Math.PI / 2 - 0.3, "Rotation liegt zwischen den Kameras: " + yaw);

        for (int i = 0; i < 31; i++) {
            brain.update(DT);
        }
        assertFalse(brain.isBlending());
        assertSame(b.state(), brain.output());

        // Gleichstand: die zuletzt angehobene Kamera gewinnt.
        a.setPriority(20);
        brain.update(DT);
        assertSame(a, brain.liveCamera());

        a.setEnabled(false);
        b.setEnabled(false);
        brain.update(DT);
        assertNull(brain.liveCamera());
        assertTrue(brain.unregister(a));
        assertThrows(IllegalArgumentException.class, () -> brain.register(b));
    }

    @Test
    void viewMatrixInvertsCameraTransformAndAppliesToCamera3D() {
        CameraBrain brain = new CameraBrain(CameraBrain.BlendCurve.CUT, 0.0);
        Quat rot = Quat.fromAxisAngle(Vec3.UNIT_Y, 0.7);
        VirtualCamera cam = new VirtualCamera("c", 1, state(1, 2, 3, rot, 50, 5, 2));
        brain.register(cam);
        brain.update(DT);
        float[] v = brain.viewMatrix(new float[16]);
        // Die Kameraposition muss auf den Ursprung abgebildet werden.
        assertEquals(0.0, v[0] * 1 + v[4] * 2 + v[8] * 3 + v[12], 1e-5);
        assertEquals(0.0, v[1] * 1 + v[5] * 2 + v[9] * 3 + v[13], 1e-5);
        assertEquals(0.0, v[2] * 1 + v[6] * 2 + v[10] * 3 + v[14], 1e-5);
        // Ein Punkt in Blickrichtung landet auf der negativen z-Achse.
        Vec3 ahead = new Vec3(1, 2, 3).add(rot.rotate(new Vec3(0, 0, -4)));
        assertEquals(-4.0, v[2] * ahead.x() + v[6] * ahead.y() + v[10] * ahead.z() + v[14], 1e-5);
        float[] p = brain.projectionMatrix(2.0, 0.1, 100.0, new float[16]);
        assertEquals(-1.0f, p[11]);
        Camera3D camera3d = new Camera3D();
        brain.applyTo(camera3d);
        assertEquals(50.0f, camera3d.getFovDegrees(), 1e-4);
    }
}
