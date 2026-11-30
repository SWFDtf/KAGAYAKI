package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link PoissonDiscSampler} ({@code #4447}).
 */
class PoissonDiscSamplerTest {

    private static final int TREES = 10_000;
    private static final float SIZE = 300f;
    private static final float R_MIN = 1f;
    private static final float R_MAX = 2f;

    /** Waldflächen-Radius: dicht in der Mitte (Tal), licht zum Rand (Hang), auf [1, 2] geklemmt. */
    private static final PoissonDiscSampler.RadiusField2D FOREST = (x, y) -> {
        float u = x * (1f / SIZE) - 0.5f;
        float v = y * (1f / SIZE) - 0.5f;
        return 1f + 4f * (u * u + v * v);
    };

    /** Zählt Paare mit {@code |a − b| < max(r(a), r(b))} (Brute Force, gleiche float-Arithmetik wie der Sampler). */
    private static int violations2D(float[] xy, float[] r, int n) {
        int bad = 0;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                float dx = xy[2 * i] - xy[2 * j];
                float dy = xy[2 * i + 1] - xy[2 * j + 1];
                float m = Math.max(r[i], r[j]);
                if (dx * dx + dy * dy < m * m) {
                    bad++;
                }
            }
        }
        return bad;
    }

    /**
     * Akzeptanz {@code #4447}: 10 000 Baumpunkte mit variabler Mindestdistanz verletzen an keiner Stelle den lokalen
     * Mindestabstand (alle Paare geprüft) und werden in unter 5 ms erzeugt (best-of-N, harte Grenze nur auf ruhiger
     * Maschine).
     */
    @Test
    void tenThousandTreePointsRespectLocalMinimumDistanceAndTakeUnderFiveMillis() {
        float[] xy = new float[2 * TREES];
        float[] radius = new float[TREES];
        int[] count = new int[1];
        long best = MathBench.bestOfNanos(100, 60, () -> count[0] =
                new PoissonDiscSampler(4447L, PoissonDiscSampler.DEFAULT_CANDIDATES)
                        .sample2D(SIZE, SIZE, R_MIN, R_MAX, FOREST, TREES, xy, radius));
        System.out.printf("#4447 Poisson disc: %d tree points, best=%d ns%n", count[0], best);

        assertEquals(TREES, count[0]);
        assertEquals(0, violations2D(xy, radius, TREES));
        float lo = Float.MAX_VALUE;
        float hi = 0f;
        for (int i = 0; i < TREES; i++) {
            assertTrue(xy[2 * i] >= 0f && xy[2 * i] < SIZE && xy[2 * i + 1] >= 0f && xy[2 * i + 1] < SIZE);
            assertEquals(Math.min(R_MAX, Math.max(R_MIN, FOREST.radius(xy[2 * i], xy[2 * i + 1]))), radius[i]);
            lo = Math.min(lo, radius[i]);
            hi = Math.max(hi, radius[i]);
        }
        assertTrue(hi - lo > 0.5f, "radius must actually vary: [" + lo + ", " + hi + "]");
        if (MathBench.quietMachine()) {
            assertTrue(best < 5_000_000L, "10k Poisson points must take < 5 ms, best=" + best + " ns");
        }
    }

    @Test
    void sameSeedReproducesAndSaturatedDomainStaysValid() {
        float[] a = new float[2 * 4000];
        float[] b = new float[2 * 4000];
        float[] r = new float[4000];
        PoissonDiscSampler sampler = new PoissonDiscSampler(7L, PoissonDiscSampler.DEFAULT_CANDIDATES);
        int n1 = sampler.sample2D(60f, 40f, 1f, 1f, (x, y) -> 1f, 4000, a, r);
        int n2 = sampler.sample2D(60f, 40f, 1f, 1f, (x, y) -> 1f, 4000, b, null);
        assertEquals(n1, n2);
        assertArrayEquals(a, b);
        // Gebiet ist gesättigt (Abbruch, weil keine aktiven Punkte mehr): dichte Packung, keine Verletzung.
        assertTrue(n1 > 1500 && n1 < 4000, "count " + n1);
        assertEquals(0, violations2D(a, r, n1));
        // NaN aus der Radiusfunktion fällt auf rMin zurück.
        assertTrue(sampler.sample2D(10f, 10f, 1f, 2f, (x, y) -> Float.NaN, 200, a, r) > 0);
        assertEquals(1f, r[0]);
        assertThrows(IllegalArgumentException.class, () -> new PoissonDiscSampler(1L, 0));
        assertThrows(IllegalArgumentException.class, () -> sampler.sample2D(10f, 10f, 2f, 1f, (x, y) -> 1f, 10,
                a, null));
        assertThrows(IllegalArgumentException.class, () -> sampler.sample2D(10f, 10f, 1f, 1f, (x, y) -> 1f, 10,
                new float[5], null));
    }

    @Test
    void threeDimensionalSamplingRespectsVariableDistance() {
        int max = 3000;
        float[] xyz = new float[3 * max];
        float[] r = new float[max];
        int n = new PoissonDiscSampler(99L, PoissonDiscSampler.DEFAULT_CANDIDATES)
                .sample3D(20f, 20f, 20f, 1f, 2f, (x, y, z) -> 1f + z / 20f, max, xyz, r);
        assertTrue(n > 500, "count " + n);
        int bad = 0;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                float dx = xyz[3 * i] - xyz[3 * j];
                float dy = xyz[3 * i + 1] - xyz[3 * j + 1];
                float dz = xyz[3 * i + 2] - xyz[3 * j + 2];
                float m = Math.max(r[i], r[j]);
                if (dx * dx + dy * dy + dz * dz < m * m) {
                    bad++;
                }
            }
        }
        assertEquals(0, bad);
        float[] sorted = Arrays.copyOf(r, n);
        Arrays.sort(sorted);
        assertTrue(sorted[n - 1] - sorted[0] > 0.5f);
    }
}
