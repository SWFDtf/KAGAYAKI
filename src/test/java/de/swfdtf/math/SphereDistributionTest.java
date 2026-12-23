package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1785}: Verhältnis von maximalem zu minimalem Nachbarabstand auf dem Fibonacci-Gitter bleibt
 * unter 1,25.
 */
class SphereDistributionTest {

    @Test
    void fibonacciNearestNeighbourSpreadStaysBelowOneAndAQuarter() {
        for (int n : new int[] {100, 1000, 4000}) {
            double[] pts = SphereDistribution.fibonacci(n);
            double minNn = Double.POSITIVE_INFINITY;
            double maxNn = 0.0;
            for (int i = 0; i < n; i++) {
                double nn = Double.POSITIVE_INFINITY;
                for (int j = 0; j < n; j++) {
                    if (i == j) {
                        continue;
                    }
                    double dx = pts[3 * i] - pts[3 * j];
                    double dy = pts[3 * i + 1] - pts[3 * j + 1];
                    double dz = pts[3 * i + 2] - pts[3 * j + 2];
                    nn = Math.min(nn, Math.sqrt(dx * dx + dy * dy + dz * dz));
                }
                minNn = Math.min(minNn, nn);
                maxNn = Math.max(maxNn, nn);
            }
            double ratio = maxNn / minNn;
            assertTrue(ratio < 1.25, "n=" + n + " max/min=" + ratio);
        }
    }

    @Test
    void fibonacciPointsLieOnUnitSphere() {
        double[] pts = SphereDistribution.fibonacci(500);
        for (int i = 0; i < 500; i++) {
            double len = Math.sqrt(pts[3 * i] * pts[3 * i] + pts[3 * i + 1] * pts[3 * i + 1]
                    + pts[3 * i + 2] * pts[3 * i + 2]);
            assertEquals(1.0, len, 1e-12);
        }
    }

    @Test
    void icosphereHasTenTimesFourToTheSubdivisionPlusTwoVertices() {
        for (int s = 0; s <= 3; s++) {
            double[] pts = SphereDistribution.icosphere(s);
            int count = pts.length / 3;
            assertEquals(10 * (1 << (2 * s)) + 2, count, "Stufe " + s);
            for (int i = 0; i < count; i++) {
                double len = Math.sqrt(pts[3 * i] * pts[3 * i] + pts[3 * i + 1] * pts[3 * i + 1]
                        + pts[3 * i + 2] * pts[3 * i + 2]);
                assertEquals(1.0, len, 1e-12);
            }
        }
    }
}
