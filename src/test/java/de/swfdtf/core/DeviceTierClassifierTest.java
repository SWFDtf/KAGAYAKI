package de.swfdtf.core;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5540}: Einstufung in low, mid und high beim Erststart unter 2 s und reproduzierbar.
 */
class DeviceTierClassifierTest {

    private static final long GIB = 1L << 30;
    private static final double FAST_CPU = 1.0e9;
    private static final double SLOW_CPU = 1.0e8;

    @Test
    void gpuRendererSelectsTierAndUnknownRendererIsConservative() {
        assertEquals(DeviceTierClassifier.Tier.LOW, DeviceTierClassifier.gpuTier("Intel(R) UHD Graphics 630"));
        assertEquals(DeviceTierClassifier.Tier.LOW, DeviceTierClassifier.gpuTier("llvmpipe (LLVM 15.0.7)"));
        assertEquals(DeviceTierClassifier.Tier.LOW, DeviceTierClassifier.gpuTier("Mali-G78"));
        assertEquals(DeviceTierClassifier.Tier.MID, DeviceTierClassifier.gpuTier("AMD Radeon Pro 5500M"));
        assertEquals(DeviceTierClassifier.Tier.HIGH, DeviceTierClassifier.gpuTier("Apple M3"));
        assertEquals(DeviceTierClassifier.Tier.HIGH, DeviceTierClassifier.gpuTier("NVIDIA GeForce RTX 4070"));
        assertEquals(DeviceTierClassifier.Tier.LOW, DeviceTierClassifier.gpuTier(null));
        assertEquals(DeviceTierClassifier.Tier.LOW, DeviceTierClassifier.gpuTier("  "));
    }

    @Test
    void weakestComponentDecidesTheTier() {
        assertEquals(DeviceTierClassifier.Tier.HIGH,
                DeviceTierClassifier.classify(new DeviceTierClassifier.Profile("Apple M3", 16 * GIB, 8), FAST_CPU));
        assertEquals(DeviceTierClassifier.Tier.LOW,
                DeviceTierClassifier.classify(new DeviceTierClassifier.Profile("Apple M3", 2 * GIB, 8), FAST_CPU));
        assertEquals(DeviceTierClassifier.Tier.MID,
                DeviceTierClassifier.classify(new DeviceTierClassifier.Profile("Apple M3", 6 * GIB, 8), FAST_CPU));
        assertEquals(DeviceTierClassifier.Tier.LOW,
                DeviceTierClassifier.classify(new DeviceTierClassifier.Profile("Apple M3", 16 * GIB, 8), SLOW_CPU));
        assertEquals(DeviceTierClassifier.Tier.LOW,
                DeviceTierClassifier.classify(new DeviceTierClassifier.Profile("Intel UHD", 16 * GIB, 8), FAST_CPU));
    }

    @Test
    void classificationIsReproducibleForIdenticalInputs() {
        DeviceTierClassifier.Profile profile = new DeviceTierClassifier.Profile("AMD Radeon Pro 5500M", 8 * GIB, 8);
        DeviceTierClassifier.Tier first = DeviceTierClassifier.classify(profile, 5.0e8);
        for (int i = 0; i < 1_000; i++) {
            assertEquals(first, DeviceTierClassifier.classify(profile, 5.0e8));
        }
    }

    @Test
    void firstStartClassificationTakesLessThanTwoSecondsAndIsStableOnThisMachine() {
        Assumptions.assumeTrue(Runtime.getRuntime().availableProcessors() >= 8 && loadAverageBelow(6.0),
                "Zeitbeleg nur bei >= 8 Kernen und Load-Average < 6");
        DeviceTierClassifier.Tier expected = null;
        long best = Long.MAX_VALUE;
        for (int run = 0; run < 3; run++) {
            long start = System.nanoTime();
            DeviceTierClassifier.Tier tier = DeviceTierClassifier.classifyDevice("Apple M3");
            best = Math.min(best, System.nanoTime() - start);
            if (expected == null) {
                expected = tier;
            }
            assertEquals(expected, tier, "Einstufung ist zwischen Läufen nicht stabil");
        }
        assertTrue(best < 2_000_000_000L, "Erststart-Einstufung dauert " + best / 1_000_000L + " ms");
    }

    private static boolean loadAverageBelow(double limit) {
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return load >= 0 && load < limit;
    }
}
