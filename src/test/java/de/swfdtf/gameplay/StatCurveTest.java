package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link StatCurve} und {@link StatCurveRegistry} ({@code #4032}). */
class StatCurveTest {

    private static final double TOLERANCE = 0.001;
    private static final int REPETITIONS = 7;
    private static final int CALLS_PER_REPETITION = 200_000;
    private static volatile double sink;

    @Test
    void polynomialMatchesHandComputedReferencePoints() {
        // f(L) = 2 + 3L + 0.5L²
        StatCurve curve = StatCurve.polynomial(2.0, 3.0, 0.5);

        assertEquals(5.5, curve.valueAt(1), TOLERANCE);
        assertEquals(82.0, curve.valueAt(10), TOLERANCE);
        assertEquals(5199.5, curve.valueAt(99), TOLERANCE);
    }

    @Test
    void exponentialMatchesHandComputedReferencePoints() {
        // f(L) = 2^(L/10), da e^((ln 2 / 10)·L) = 2^(L/10)
        StatCurve curve = StatCurve.exponential(1.0, Math.log(2.0) / 10.0, 0.0);

        assertEquals(2.0, curve.valueAt(10), TOLERANCE);
        assertEquals(32.0, curve.valueAt(50), TOLERANCE);
        assertEquals(512.0, curve.valueAt(90), TOLERANCE);
    }

    @Test
    void lookupTableHitsKeyframesInterpolatesLinearlyAndClampsOutside() {
        StatCurve curve = StatCurve.lookupTable(Map.of(1, 10.0, 50, 100.0, 99, 500.0));

        assertEquals(10.0, curve.valueAt(1), 0.0);
        assertEquals(100.0, curve.valueAt(50), 0.0);
        assertEquals(500.0, curve.valueAt(99), 0.0);
        // Zwischen 1 (10) und 50 (100): 10 + 24/49·90 = 54,0816…
        assertEquals(54.0816, curve.valueAt(25), TOLERANCE);
        // Zwischen 50 (100) und 99 (500): 100 + 25/49·400 = 304,0816…
        assertEquals(304.0816, curve.valueAt(75), TOLERANCE);

        StatCurve flat = StatCurve.lookupTable(Map.of(10, 7.0));
        assertEquals(7.0, flat.valueAt(1), 0.0);
        assertEquals(7.0, flat.valueAt(99), 0.0);
    }

    @Test
    void levelsOutsideOneToNinetyNineAreRejected() {
        StatCurve curve = StatCurve.polynomial(1.0);

        assertThrows(IllegalArgumentException.class, () -> curve.valueAt(0));
        assertThrows(IllegalArgumentException.class, () -> curve.valueAt(100));
        assertThrows(IllegalArgumentException.class, () -> StatCurve.lookupTable(Map.of(100, 1.0)));
    }

    @Test
    void registryResolvesCurvesByIdAndRejectsDuplicatesAndUnknownIds() {
        StatCurveRegistry registry = new StatCurveRegistry();
        registry.register("hp.player", StatCurve.polynomial(100.0, 10.0));

        assertTrue(registry.contains("hp.player"));
        assertEquals(1000.0, registry.value("hp.player", 90), TOLERANCE);
        assertThrows(IllegalArgumentException.class,
                () -> registry.register("hp.player", StatCurve.polynomial(1.0)));
        assertThrows(IllegalArgumentException.class, () -> registry.value("attack.goblin", 1));
    }

    /**
     * Zeit-Nachweis für O(1): Array-Zugriff kostet auf Level 1 und Level 99 gleich viel. Best-of-N in ns. Die harte
     * Grenze gilt nur bei mindestens 8 Kernen und einer Load-Average unter der Hälfte der Kerne; sonst wird nur
     * ausgegeben.
     */
    @Test
    void lookupCostIsIndependentOfLevelBestOfN() {
        StatCurve curve = StatCurve.lookupTable(Map.of(1, 10.0, 50, 100.0, 99, 500.0));
        // Erst beide Level aufwärmen, dann abwechselnd messen: sonst trägt ein Level allein die JIT-Kompilierung.
        bestOfNanos(curve, 1);
        bestOfNanos(curve, 99);
        long lowLevelNs = Long.MAX_VALUE;
        long highLevelNs = Long.MAX_VALUE;
        for (int round = 0; round < 5; round++) {
            lowLevelNs = Math.min(lowLevelNs, bestOfNanos(curve, 1));
            highLevelNs = Math.min(highLevelNs, bestOfNanos(curve, 99));
        }
        double ratio = (double) Math.max(lowLevelNs, highLevelNs) / Math.min(lowLevelNs, highLevelNs);

        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        System.out.printf("StatCurve O(1): level1=%d ns, level99=%d ns, ratio=%.3f (%d Kerne, load %.2f)%n",
                lowLevelNs / CALLS_PER_REPETITION, highLevelNs / CALLS_PER_REPETITION, ratio, cores, load);
        if (cores >= 8 && load >= 0.0 && load < 0.5 * cores) {
            assertTrue(ratio < 2.0, "Level-abhängige Laufzeit: Verhältnis " + ratio);
        }
    }

    private static long bestOfNanos(StatCurve curve, int level) {
        // Das Level kommt aus einem Array, damit der JIT den Aufruf nicht als Konstante aus der Schleife zieht.
        int[] levels = new int[1024];
        Arrays.fill(levels, level);
        long best = Long.MAX_VALUE;
        for (int r = 0; r < REPETITIONS; r++) {
            double acc = 0.0;
            long start = System.nanoTime();
            for (int i = 0; i < CALLS_PER_REPETITION; i++) {
                acc += curve.valueAt(levels[i & 1023]);
            }
            long elapsed = System.nanoTime() - start;
            sink = acc;
            best = Math.min(best, elapsed);
        }
        return best;
    }
}
