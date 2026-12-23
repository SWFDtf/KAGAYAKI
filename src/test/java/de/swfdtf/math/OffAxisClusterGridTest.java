package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1788}: Eine schräge Off-Axis-Spiegelkamera zeigt dieselbe korrekte Punktlicht-Abdeckung wie die
 * Standard-Perspektive. Jeder Punkt innerhalb eines Lichtradius liegt in einer Zelle, die das Licht abdeckt.
 */
class OffAxisClusterGridTest {

    private static final int TILES_X = 8;
    private static final int TILES_Y = 6;
    private static final int SLICES = 8;
    private static final double NEAR = 0.5;
    private static final double FAR = 50.0;

    /** Row-major Frustum-Matrix nach OpenGL-Konvention (wie {@code glFrustum}). */
    private static double[] frustum(double l, double r, double b, double t, double n, double f) {
        return new double[] {
            2 * n / (r - l), 0, (r + l) / (r - l), 0,
            0, 2 * n / (t - b), (t + b) / (t - b), 0,
            0, 0, -(f + n) / (f - n), -2 * f * n / (f - n),
            0, 0, -1, 0,
        };
    }

    private static void checkCoverage(double[] proj, long seed) {
        OffAxisClusterGrid grid = new OffAxisClusterGrid(proj, TILES_X, TILES_Y, SLICES, NEAR, FAR);
        Random rnd = new Random(seed);
        int lights = 0;
        int checkedPoints = 0;
        int violations = 0;
        while (lights < 25) {
            double[] c = randomViewPoint(rnd);
            if (grid.clusterOf(c) < 0) {
                continue;
            }
            lights++;
            double radius = 0.5 + rnd.nextDouble() * 2.0;
            List<Integer> covered = grid.coveredBy(c, radius);
            for (int s = 0; s < 200; s++) {
                double[] q = {
                    c[0] + (rnd.nextDouble() * 2 - 1) * radius,
                    c[1] + (rnd.nextDouble() * 2 - 1) * radius,
                    c[2] + (rnd.nextDouble() * 2 - 1) * radius,
                };
                double dx = q[0] - c[0];
                double dy = q[1] - c[1];
                double dz = q[2] - c[2];
                if (dx * dx + dy * dy + dz * dz > radius * radius) {
                    continue;
                }
                int cell = grid.clusterOf(q);
                if (cell < 0) {
                    continue;
                }
                checkedPoints++;
                double[] box = grid.box(cell);
                for (int k = 0; k < 3; k++) {
                    assertTrue(q[k] >= box[k] - 1e-9 && q[k] <= box[k + 3] + 1e-9, "Punkt außerhalb seiner Zellbox");
                }
                if (!covered.contains(cell)) {
                    violations++;
                }
            }
        }
        assertEquals(0, violations, "Punkte im Licht, deren Zelle nicht abgedeckt ist");
        assertTrue(checkedPoints > 500, "zu wenige geprüfte Punkte: " + checkedPoints);
    }

    private static double[] randomViewPoint(Random rnd) {
        return new double[] {
            (rnd.nextDouble() * 2 - 1) * 20.0,
            (rnd.nextDouble() * 2 - 1) * 15.0,
            -(1.0 + rnd.nextDouble() * 39.0),
        };
    }

    @Test
    void symmetricPerspectiveCoversPointLightsCorrectly() {
        checkCoverage(frustum(-0.8, 0.8, -0.6, 0.6, NEAR, FAR), 1L);
    }

    @Test
    void offAxisMirrorCameraCoversPointLightsLikeStandardPerspective() {
        checkCoverage(frustum(-0.3, 1.2, -0.8, 0.4, NEAR, FAR), 2L);
    }
}
