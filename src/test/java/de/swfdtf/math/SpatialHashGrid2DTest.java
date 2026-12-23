package de.swfdtf.math;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1104}: Bereichsabfrage über 2 000 Entitäten liefert dieselben Treffer wie Brute Force. */
class SpatialHashGrid2DTest {

    private static final int N = 2000;

    @Test
    void rangeQueriesMatchBruteForceWithoutDuplicates() {
        Random rnd = new Random(11);
        double[] x = new double[N];
        double[] y = new double[N];
        SpatialHashGrid2D grid = new SpatialHashGrid2D(25.0, 10, N);
        for (int i = 0; i < N; i++) {
            x[i] = rnd.nextDouble() * 1000.0 - 200.0;
            y[i] = rnd.nextDouble() * 1000.0 - 200.0;
            grid.insert(i, x[i], y[i]);
        }
        assertEquals(N, grid.size());
        int[] out = new int[N];
        for (int q = 0; q < 300; q++) {
            double x0 = rnd.nextDouble() * 900.0 - 200.0;
            double y0 = rnd.nextDouble() * 900.0 - 200.0;
            double x1 = x0 + rnd.nextDouble() * 150.0;
            double y1 = y0 + rnd.nextDouble() * 150.0;
            int n = grid.query(x0, y0, x1, y1, out);
            int[] got = Arrays.copyOf(out, n);
            Arrays.sort(got);
            int[] expected = new int[N];
            int m = 0;
            for (int i = 0; i < N; i++) {
                if (x[i] >= x0 && x[i] <= x1 && y[i] >= y0 && y[i] <= y1) {
                    expected[m++] = i;
                }
            }
            assertArrayEquals(Arrays.copyOf(expected, m), got, "query " + q);
        }
    }

    @Test
    void clearReusesStorageAndCapacityIsEnforced() {
        SpatialHashGrid2D grid = new SpatialHashGrid2D(10.0, 4, 2);
        grid.insert(1, 0, 0);
        grid.insert(2, 1, 1);
        assertThrows(IllegalStateException.class, () -> grid.insert(3, 2, 2));
        grid.clear();
        assertEquals(0, grid.size());
        int[] out = new int[4];
        assertEquals(0, grid.query(-100, -100, 100, 100, out));
        assertThrows(IllegalArgumentException.class, () -> new SpatialHashGrid2D(0.0, 4, 2));
    }

    @Test
    void frameQueryUnderThreeTenthsMillisecondOnQuietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        Assumptions.assumeTrue(cores >= 8 && load >= 0.0 && load < 0.75 * cores,
                "timing gate only on quiet machines with at least 8 cores");
        Random rnd = new Random(3);
        SpatialHashGrid2D grid = new SpatialHashGrid2D(25.0, 10, N);
        for (int i = 0; i < N; i++) {
            grid.insert(i, rnd.nextDouble() * 1000.0, rnd.nextDouble() * 1000.0);
        }
        int[] out = new int[N];
        long best = Long.MAX_VALUE;
        for (int rep = 0; rep < 5; rep++) {
            long t0 = System.nanoTime();
            for (int q = 0; q < 100; q++) {
                grid.query(400.0, 400.0, 480.0, 480.0, out);
            }
            best = Math.min(best, (System.nanoTime() - t0) / 100);
        }
        assertTrue(best < 300_000L, "query took " + best + " ns");
    }
}
