package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1474}. */
class CurlAdvectionModuleTest {

    @Test
    void fieldIsDivergenceFree() {
        CurlAdvectionModule field = new CurlAdvectionModule(42L, 2f, 1f);
        float h = 1e-2f;
        float[] vx1 = new float[2];
        float[] vx0 = new float[2];
        float[] vy1 = new float[2];
        float[] vy0 = new float[2];
        for (int i = 0; i < 50; i++) {
            float x = i * 0.37f;
            float y = i * 0.61f - 4f;
            field.velocity(x + h, y, vx1);
            field.velocity(x - h, y, vx0);
            field.velocity(x, y + h, vy1);
            field.velocity(x, y - h, vy0);
            double div = (vx1[0] - vx0[0]) / (2 * h) + (vy1[1] - vy0[1]) / (2 * h);
            assertEquals(0.0, div, 2e-2, "Divergenz an Punkt " + i);
        }
    }

    @Test
    void advectionPreservesTriangleAreaSoNoParticlesCollapseIntoSinks() {
        CurlAdvectionModule field = new CurlAdvectionModule(7L, 1.5f, 1f);
        float[] tri = {0.5f, 0.5f, 0.51f, 0.5f, 0.5f, 0.51f};
        double before = triangleArea(tri);
        for (int step = 0; step < 200; step++) {
            field.advect(tri, 0.005f);
        }
        double after = triangleArea(tri);
        assertTrue(Math.abs(after - before) / before < 0.05,
                "Flächenerhaltung (Liouville) verletzt: " + before + " -> " + after);
    }

    private static double triangleArea(float[] t) {
        double ax = t[2] - t[0];
        double ay = t[3] - t[1];
        double bx = t[4] - t[0];
        double by = t[5] - t[1];
        return Math.abs(ax * by - ay * bx) / 2.0;
    }
}
