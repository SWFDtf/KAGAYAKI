package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link DeformMath2D} ({@code #1445}).
 */
class DeformMath2DTest {

    private static final int TRANSFORMS = 10_000;
    private static final int MAX_BONES = 4;

    @Test
    void propertyTenThousandRandomTransformsHaveUnitNormAndDeterminantOne() {
        SplittableRandom rnd = new SplittableRandom(1445);
        double[] bones = new double[MAX_BONES * DeformMath2D.DQ_STRIDE];
        double[] weights = new double[MAX_BONES];
        double[] out = new double[DeformMath2D.DQ_STRIDE];
        double[] m = new double[6];
        double[] p = new double[2];
        double worstNorm = 0.0;
        double worstDet = 0.0;
        for (int n = 0; n < TRANSFORMS; n++) {
            int count = 1 + rnd.nextInt(MAX_BONES);
            for (int b = 0; b < count; b++) {
                DeformMath2D.fromRigid(rnd.nextDouble(-4 * Math.PI, 4 * Math.PI),
                        rnd.nextDouble(-500, 500), rnd.nextDouble(-500, 500), bones, b * DeformMath2D.DQ_STRIDE);
                weights[b] = rnd.nextDouble(0.01, 1.0);
            }
            if (n % 2 == 0) {
                DeformMath2D.blend(bones, weights, count, out, 0);
            } else {
                DeformMath2D.interpolate(bones, 0, bones, (count - 1) * DeformMath2D.DQ_STRIDE,
                        rnd.nextDouble(), out, 0);
            }
            worstNorm = Math.max(worstNorm, Math.abs(DeformMath2D.realNorm(out, 0) - 1.0));
            DeformMath2D.toMatrix(out, 0, m);
            double det = m[0] * m[3] - m[1] * m[2];
            worstDet = Math.max(worstDet, Math.abs(det - 1.0));
            assertEquals(det, DeformMath2D.determinant(out, 0), 1e-15);

            // Starrheit: Matrix und Punkt-Transformation stimmen überein, Abstände bleiben erhalten.
            DeformMath2D.transformPoint(out, 0, 3.0, -7.0, p);
            assertEquals(m[0] * 3.0 + m[1] * -7.0 + m[4], p[0], 1e-9);
            assertEquals(m[2] * 3.0 + m[3] * -7.0 + m[5], p[1], 1e-9);
        }
        assertTrue(worstNorm < 1e-12, "Einheitsnorm verletzt: " + worstNorm);
        assertTrue(worstDet < 1e-12, "Determinante != 1.0: " + worstDet);
    }

    @Test
    void rigidRoundTripAndAreaPreservation() {
        double[] dq = DeformMath2D.fromRigid(Math.PI / 2, 5, -1, new double[4], 0);
        double[] p = DeformMath2D.transformPoint(dq, 0, 1, 0, new double[2]);
        assertEquals(5.0, p[0], 1e-12);
        assertEquals(0.0, p[1], 1e-12);

        double[] bones = new double[8];
        DeformMath2D.fromRigid(0.0, 0, 0, bones, 0);
        DeformMath2D.fromRigid(Math.PI, 2, 3, bones, 4);
        double[] mid = DeformMath2D.blend(bones, new double[] {0.5, 0.5}, 2, new double[4], 0);
        double[] a = DeformMath2D.transformPoint(mid, 0, 0, 0, new double[2]);
        double[] b = DeformMath2D.transformPoint(mid, 0, 1, 0, new double[2]);
        double[] c = DeformMath2D.transformPoint(mid, 0, 0, 1, new double[2]);
        double area = 0.5 * ((b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]));
        assertEquals(0.5, area, 1e-12, "Fläche (Volumen) bleibt bei 180°-Mischung erhalten");
        assertThrows(IllegalArgumentException.class,
                () -> DeformMath2D.blend(bones, new double[] {0.0, 0.0}, 2, new double[4], 0));
    }

    @Test
    void latticesReproduceAndInterpolateControlPoints() {
        int cols = 4;
        int rows = 3;
        double[] grid = new double[cols * rows * 2];
        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < cols; i++) {
                grid[(j * cols + i) * 2] = (double) i / (cols - 1);
                grid[(j * cols + i) * 2 + 1] = (double) j / (rows - 1);
            }
        }
        double[] out = new double[2];
        for (int k = 0; k <= 20; k++) {
            double u = k / 20.0;
            double v = 1.0 - k / 25.0;
            DeformMath2D.bernsteinLattice(grid, cols, rows, u, v, out);
            assertEquals(u, out[0], 1e-12, "Bernstein-Lattice hat lineare Präzision");
            assertEquals(v, out[1], 1e-12);
        }
        grid[(cols + 1) * 2] += 0.3;
        DeformMath2D.catmullRomLattice(grid, cols, rows, 1.0 / 3.0, 0.5, out);
        assertEquals(1.0 / 3.0 + 0.3, out[0], 1e-12, "Catmull-Rom-Lattice interpoliert Kontrollpunkte");
        assertEquals(0.5, out[1], 1e-12);
        DeformMath2D.catmullRomLattice(grid, cols, rows, 1.0, 1.0, out);
        assertEquals(1.0, out[0], 1e-12);
        assertEquals(1.0, out[1], 1e-12);
    }

    @Test
    void blendingAndLatticeEvaluationAreAllocationFree() {
        double[] bones = new double[MAX_BONES * DeformMath2D.DQ_STRIDE];
        for (int b = 0; b < MAX_BONES; b++) {
            DeformMath2D.fromRigid(b * 0.7, b, -b, bones, b * DeformMath2D.DQ_STRIDE);
        }
        double[] weights = {0.1, 0.2, 0.3, 0.4};
        double[] dq = new double[4];
        double[] p = new double[2];
        double[] grid = new double[5 * 5 * 2];
        for (int i = 0; i < grid.length; i++) {
            grid[i] = i * 0.01;
        }
        Runnable work = () -> {
            for (int i = 0; i < 10_000; i++) {
                DeformMath2D.blend(bones, weights, MAX_BONES, dq, 0);
                DeformMath2D.transformPoint(dq, 0, i, -i, p);
                DeformMath2D.bernsteinLattice(grid, 5, 5, (i % 100) / 100.0, 0.3, p);
                DeformMath2D.catmullRomLattice(grid, 5, 5, 0.7, (i % 100) / 100.0, p);
            }
        };
        work.run();
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().threadId();
        long before = mx.getThreadAllocatedBytes(tid);
        work.run();
        long allocated = mx.getThreadAllocatedBytes(tid) - before;
        assertTrue(allocated < 4096, "Deformation muss allokationsfrei sein, alloziert: " + allocated);
    }
}
