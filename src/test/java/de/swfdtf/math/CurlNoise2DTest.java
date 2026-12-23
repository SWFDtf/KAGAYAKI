package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1105}: numerische Divergenz des Curl-Feldes liegt über das Gitter bei {@code |div| < 1e-3}. */
class CurlNoise2DTest {

    @Test
    void curlFieldIsDivergenceFreeOverSamplingGrid() {
        CurlNoise2D field = new CurlNoise2D(42L);
        double h = 1e-3;
        double[] a = new double[2];
        double[] b = new double[2];
        double maxDiv = 0.0;
        for (int i = 0; i < 40; i++) {
            for (int j = 0; j < 40; j++) {
                double x = i * 0.25 + 0.1;
                double y = j * 0.25 + 0.1;
                field.curl(x + h, y, a);
                double uxp = a[0];
                field.curl(x - h, y, a);
                double uxm = a[0];
                field.curl(x, y + h, b);
                double vyp = b[1];
                field.curl(x, y - h, b);
                double vym = b[1];
                double div = (uxp - uxm) / (2 * h) + (vyp - vym) / (2 * h);
                maxDiv = Math.max(maxDiv, Math.abs(div));
            }
        }
        assertTrue(maxDiv < 1e-3, "max divergence " + maxDiv);
    }

    @Test
    void noiseIsDeterministicPerSeedAndBounded() {
        CurlNoise2D f1 = new CurlNoise2D(9L);
        CurlNoise2D f2 = new CurlNoise2D(9L);
        for (int i = 0; i < 100; i++) {
            double x = i * 0.37;
            double y = i * 0.11;
            assertEquals(f1.noise(x, y), f2.noise(x, y), 0.0);
            assertTrue(Math.abs(f1.noise(x, y)) <= 1.5);
        }
    }
}
