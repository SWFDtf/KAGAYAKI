package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link DeformedAabbSolver} (Ziel {@code #1601}). */
class DeformedAabbSolverTest {

    private static final double EPS = 1e-9;

    @Test
    void noLatticePoseEscapesConservativeAabb() {
        Random rnd = new Random(1601L);
        int cols = 4;
        int rows = 4;
        for (int trial = 0; trial < 10_000; trial++) {
            double[] ctrl = new double[2 * cols * rows];
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    int k = 2 * (r * cols + c);
                    ctrl[k] = c + (rnd.nextDouble() - 0.5) * 2;
                    ctrl[k + 1] = r + (rnd.nextDouble() - 0.5) * 2;
                }
            }
            double[] box = DeformedAabbSolver.lattice(ctrl, cols, rows);
            double u = rnd.nextDouble();
            double v = rnd.nextDouble();
            double px = 0;
            double py = 0;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    double w = bernstein(cols - 1, c, u) * bernstein(rows - 1, r, v);
                    int k = 2 * (r * cols + c);
                    px += w * ctrl[k];
                    py += w * ctrl[k + 1];
                }
            }
            assertInside(box, px, py);
        }
    }

    @Test
    void noSkinnedPoseEscapesConservativeAabb() {
        Random rnd = new Random(16012L);
        double[] rest = {-1.5, -0.5, 2.0, 1.5};
        for (int trial = 0; trial < 10_000; trial++) {
            int bones = 1 + rnd.nextInt(4);
            double[] transforms = new double[4 * bones];
            double[] weights = new double[bones];
            double sum = 0;
            for (int b = 0; b < bones; b++) {
                double a = rnd.nextDouble() * 2 * Math.PI;
                transforms[4 * b] = Math.cos(a);
                transforms[4 * b + 1] = Math.sin(a);
                transforms[4 * b + 2] = rnd.nextDouble() * 10 - 5;
                transforms[4 * b + 3] = rnd.nextDouble() * 10 - 5;
                weights[b] = rnd.nextDouble();
                sum += weights[b];
            }
            double[] box = DeformedAabbSolver.skinned(rest, transforms);
            double rx = rest[0] + rnd.nextDouble() * (rest[2] - rest[0]);
            double ry = rest[1] + rnd.nextDouble() * (rest[3] - rest[1]);
            double px = 0;
            double py = 0;
            for (int b = 0; b < bones; b++) {
                double w = weights[b] / sum;
                double tx = transforms[4 * b] * rx - transforms[4 * b + 1] * ry + transforms[4 * b + 2];
                double ty = transforms[4 * b + 1] * rx + transforms[4 * b] * ry + transforms[4 * b + 3];
                px += w * tx;
                py += w * ty;
            }
            assertInside(box, px, py);
        }
    }

    @Test
    void rejectsInvalidLatticeAndBoneInputs() {
        assertThrows(IllegalArgumentException.class, () -> DeformedAabbSolver.lattice(new double[4], 1, 2));
        assertThrows(IllegalArgumentException.class,
                () -> DeformedAabbSolver.skinned(new double[] {0, 0, 1, 1}, new double[0]));
    }

    private static void assertInside(double[] box, double x, double y) {
        assertTrue(x >= box[0] - EPS && x <= box[2] + EPS && y >= box[1] - EPS && y <= box[3] + EPS,
                "Pose (" + x + ", " + y + ") ragt aus der AABB heraus");
    }

    private static double bernstein(int n, int i, double t) {
        double binom = 1;
        for (int k = 1; k <= i; k++) {
            binom = binom * (n - k + 1) / k;
        }
        return binom * Math.pow(t, i) * Math.pow(1 - t, n - i);
    }
}
