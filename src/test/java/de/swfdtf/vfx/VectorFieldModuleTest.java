package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4889}: Partikel im Wirbelfeld folgen der analytischen Kreisbahn mit &lt; 2 % Radiusfehler.
 */
class VectorFieldModuleTest {

    @Test
    void vortexRk4FollowsAnalyticCircleWithinTwoPercentRadiusError() {
        VectorFieldModule field = new VectorFieldModule();
        float radius = 2.0f;
        float[] pos = {radius, 0.5f, 0f};
        float omega = (float) (2.0 * Math.PI);
        float dt = 1f / 60f;

        float maxRelError = 0f;
        for (int i = 0; i < 60; i++) {
            field.advectVortexRk4(pos, 0f, 0.5f, 0f, 0f, 1f, 0f, omega, dt);
            float r = (float) Math.hypot(pos[0], pos[2]);
            float relError = Math.abs(r - radius) / radius;
            maxRelError = Math.max(maxRelError, relError);
            assertEquals(0.5f, pos[1], 1e-5f);
        }
        assertTrue(maxRelError < 0.02f, "Maximaler Radiusfehler: " + (maxRelError * 100f) + " %");
        // Nach einer vollen Umdrehung kehrt der Partikel zum Startpunkt zurück
        assertEquals(radius, pos[0], 0.02f);
        assertEquals(0f, pos[2], 0.02f);
    }

    @Test
    void attractorDragAndTrilinearGridWorkAsExpected() {
        VectorFieldModule field = new VectorFieldModule();
        float[] accel = new float[3];
        field.sampleAttractor(0f, 0f, 0f, 2f, 0f, 0f, 8f, accel);
        assertTrue(accel[0] > 0f);
        assertEquals(0f, accel[1], 1e-6f);
        assertEquals(0f, accel[2], 1e-6f);

        float[] vel = {10f, 0f, -4f};
        field.applyDrag(vel, 1f, 0.5f);
        assertEquals(10f * Math.exp(-0.5), vel[0], 1e-4f);
        assertEquals(-4f * Math.exp(-0.5), vel[2], 1e-4f);

        float[] grid = new float[2 * 2 * 2 * 3];
        for (int z = 0; z < 2; z++) {
            for (int y = 0; y < 2; y++) {
                for (int x = 0; x < 2; x++) {
                    int idx = ((z * 2 + y) * 2 + x) * 3;
                    grid[idx] = x;
                    grid[idx + 1] = y * 2f;
                    grid[idx + 2] = z * 4f;
                }
            }
        }
        float[] sample = new float[3];
        VectorFieldModule.sampleGridTrilinear(grid, 2, 2, 2, 0.5f, 0.5f, 0.5f, sample);
        assertEquals(0.5f, sample[0], 1e-5f);
        assertEquals(1.0f, sample[1], 1e-5f);
        assertEquals(2.0f, sample[2], 1e-5f);
    }
}
