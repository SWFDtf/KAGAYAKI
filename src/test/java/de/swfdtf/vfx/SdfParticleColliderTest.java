package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1475}. */
class SdfParticleColliderTest {

    private static final float RADIUS = 1f;

    @Test
    void normalMatchesAnalyticCircleNormal() {
        SdfParticleCollider collider = new SdfParticleCollider((x, y) -> (float) Math.hypot(x, y) - RADIUS);
        float[] n = new float[2];
        collider.normal(0.6f, 0.8f, n);
        assertEquals(0.6, n[0], 1e-3);
        assertEquals(0.8, n[1], 1e-3);
    }

    @Test
    void reflectionFollowsSurfaceNormalWithRestitution() {
        SdfParticleCollider collider = new SdfParticleCollider((x, y) -> (float) Math.hypot(x, y) - RADIUS);
        float e = 0.6f;
        // Partikel fliegt von außen schräg auf den Kreis zu.
        float px = 0.99f * 0.6f;
        float py = 0.99f * 0.8f;
        float[] pos = {px, py};
        float[] vel = {-1.2f, -0.9f};
        float nx = 0.6f;
        float ny = 0.8f;
        float vn = vel[0] * nx + vel[1] * ny;
        float vtx = vel[0] - vn * nx;
        float vty = vel[1] - vn * ny;
        assertTrue(collider.collide(pos, vel, 0, e));
        float outN = vel[0] * nx + vel[1] * ny;
        assertEquals(-e * vn, outN, 1e-3, "Normalkomponente wird mit Restitution umgekehrt");
        assertEquals(vtx, vel[0] - outN * nx, 1e-3, "Tangentialkomponente bleibt erhalten");
        assertEquals(vty, vel[1] - outN * ny, 1e-3);
        assertEquals(RADIUS, Math.hypot(pos[0], pos[1]), 1e-3, "Partikel liegt auf der Oberfläche");
    }

    @Test
    void particleOutsideIsNotTouched() {
        SdfParticleCollider collider = new SdfParticleCollider((x, y) -> (float) Math.hypot(x, y) - RADIUS);
        float[] pos = {2f, 0f};
        float[] vel = {-1f, 0f};
        assertFalse(collider.collide(pos, vel, 0, 1f));
        assertEquals(-1f, vel[0], 0f);
    }
}
