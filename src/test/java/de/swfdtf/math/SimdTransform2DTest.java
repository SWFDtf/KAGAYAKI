package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link SimdTransform2D} (Ziel {@code #1511}, skalarer Pfad). */
class SimdTransform2DTest {

    private static final int N = 200_000;

    @Test
    void batchBoundsEncloseEveryTransformedCornerAndAreTight() {
        Random rnd = new Random(1511L);
        float[] x = new float[N];
        float[] y = new float[N];
        float[] rot = new float[N];
        float[] sx = new float[N];
        float[] sy = new float[N];
        float[] hw = new float[N];
        float[] hh = new float[N];
        for (int i = 0; i < N; i++) {
            x[i] = rnd.nextFloat() * 100 - 50;
            y[i] = rnd.nextFloat() * 100 - 50;
            rot[i] = rnd.nextFloat() * 7;
            sx[i] = rnd.nextFloat() * 4 - 2;
            sy[i] = rnd.nextFloat() * 4 - 2;
            hw[i] = rnd.nextFloat() * 5;
            hh[i] = rnd.nextFloat() * 5;
        }
        float[] out = new float[4 * N];
        SimdTransform2D.bounds(x, y, rot, sx, sy, hw, hh, out, N);
        for (int i = 0; i < N; i += 97) {
            double c = Math.cos(rot[i]);
            double s = Math.sin(rot[i]);
            double minX = Double.POSITIVE_INFINITY;
            double minY = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY;
            double maxY = Double.NEGATIVE_INFINITY;
            for (int k = 0; k < 4; k++) {
                double lx = ((k & 1) == 0 ? -hw[i] : hw[i]) * sx[i];
                double ly = ((k & 2) == 0 ? -hh[i] : hh[i]) * sy[i];
                double wx = x[i] + lx * c - ly * s;
                double wy = y[i] + lx * s + ly * c;
                minX = Math.min(minX, wx);
                minY = Math.min(minY, wy);
                maxX = Math.max(maxX, wx);
                maxY = Math.max(maxY, wy);
            }
            assertTrue(Math.abs(out[4 * i] - minX) < 1e-3 && Math.abs(out[4 * i + 1] - minY) < 1e-3,
                    "untere Ecke weicht ab bei " + i);
            assertTrue(Math.abs(out[4 * i + 2] - maxX) < 1e-3 && Math.abs(out[4 * i + 3] - maxY) < 1e-3,
                    "obere Ecke weicht ab bei " + i);
        }
    }

    @Test
    void rejectsShortArrays() {
        float[] small = new float[1];
        assertThrows(IllegalArgumentException.class,
                () -> SimdTransform2D.bounds(small, small, small, small, small, small, small, new float[4], 2));
    }
}
