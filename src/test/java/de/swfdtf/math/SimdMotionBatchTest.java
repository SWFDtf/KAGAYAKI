package de.swfdtf.math;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Skalarer Stapelpfad ({@code #1193}); Zeitgrenze nur auf ruhigen Maschinen mit mindestens acht Kernen. */
class SimdMotionBatchTest {

    private static final int N = 10_000;

    @Test
    void batchIntegrationMatchesPerParticleReference() {
        double[] x = new double[N];
        double[] y = new double[N];
        double[] vx = new double[N];
        double[] vy = new double[N];
        for (int i = 0; i < N; i++) {
            x[i] = i;
            y[i] = -i;
            vx[i] = 0.5 * i;
            vy[i] = 1.0 / (i + 1);
        }
        double[] rx = x.clone();
        double[] ry = y.clone();
        for (int i = 0; i < N; i++) {
            rx[i] = rx[i] + vx[i] * 0.1;
            ry[i] = ry[i] + vy[i] * 0.1;
        }
        SimdMotionBatch.integrate(x, y, vx, vy, 0.1, N);
        for (int i = 0; i < N; i++) {
            assertEquals(rx[i], x[i], 0.0);
            assertEquals(ry[i], y[i], 0.0);
        }
        assertThrows(IllegalArgumentException.class, () -> SimdMotionBatch.integrate(x, y, vx, vy, 0.1, N + 1));
    }

    @Test
    void tenThousandParticlesIntegrateUnderTwoTenthsMillisecondOnQuietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        Assumptions.assumeTrue(cores >= 8 && load >= 0.0 && load < 0.75 * cores,
                "timing gate only on quiet machines with at least 8 cores");
        double[] x = new double[N];
        double[] y = new double[N];
        double[] vx = new double[N];
        double[] vy = new double[N];
        long best = Long.MAX_VALUE;
        for (int rep = 0; rep < 20; rep++) {
            long t0 = System.nanoTime();
            SimdMotionBatch.integrate(x, y, vx, vy, 1.0 / 60.0, N);
            best = Math.min(best, System.nanoTime() - t0);
        }
        assertTrue(best < 200_000L, "integration took " + best + " ns");
    }
}
