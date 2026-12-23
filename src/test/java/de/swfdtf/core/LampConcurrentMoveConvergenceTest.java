package de.swfdtf.core;

import de.swfdtf.state.LwwElementSet;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Konvergenz gleichzeitig verschobener Lampen über zwei Studio-Repliken ({@code #1821}).
 *
 * <p>Geprüft wird der konfliktfreie Austausch über {@link LwwElementSet} ohne Netzwerk-Transport.
 * Der WebSocket-Transport ist nicht Teil dieses Tests.
 */
class LampConcurrentMoveConvergenceTest {

    private static final long CONVERGENCE_LIMIT_NANOS = 100_000_000L;

    /**
     * Position einer Lampe in Weltkoordinaten.
     *
     * @param x X-Koordinate
     * @param y Y-Koordinate
     * @param z Z-Koordinate
     */
    private record LampPosition(double x, double y, double z) {
    }

    @Test
    void concurrentMovesOfTwoDifferentLampsConvergeWithoutConflict() {
        LwwElementSet<String, LampPosition> designerA = new LwwElementSet<>("designer-a");
        LwwElementSet<String, LampPosition> designerB = new LwwElementSet<>("designer-b");

        designerA.put("lamp-left", new LampPosition(1.0, 2.0, 3.0));
        designerB.put("lamp-right", new LampPosition(-4.0, 2.0, 0.5));

        exchange(designerA, designerB);

        Map<String, LampPosition> expected = Map.of(
                "lamp-left", new LampPosition(1.0, 2.0, 3.0),
                "lamp-right", new LampPosition(-4.0, 2.0, 0.5));
        assertEquals(expected, designerA.view());
        assertEquals(expected, designerB.view());
    }

    @Test
    void sameLampMovedConcurrentlyResolvesToOneDeterministicWinner() {
        LwwElementSet<String, LampPosition> designerA = new LwwElementSet<>("designer-a");
        LwwElementSet<String, LampPosition> designerB = new LwwElementSet<>("designer-b");

        designerA.put("lamp-left", new LampPosition(1.0, 0.0, 0.0));
        designerB.put("lamp-left", new LampPosition(9.0, 0.0, 0.0));

        exchange(designerA, designerB);

        assertEquals(designerA.get("lamp-left"), designerB.get("lamp-left"));
        assertTrue(designerA.get("lamp-left").isPresent());
    }

    @Test
    void convergenceWithinHundredMillisecondsOnQuietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        Assumptions.assumeTrue(cores >= 8 && load >= 0.0 && load < 0.75 * cores,
                "Zeitgrenze nur bei >= 8 Kernen und geringer Last");

        LwwElementSet<String, LampPosition> designerA = new LwwElementSet<>("designer-a");
        LwwElementSet<String, LampPosition> designerB = new LwwElementSet<>("designer-b");

        long start = System.nanoTime();
        designerA.put("lamp-left", new LampPosition(1.0, 2.0, 3.0));
        designerB.put("lamp-right", new LampPosition(-4.0, 2.0, 0.5));
        exchange(designerA, designerB);
        long elapsed = System.nanoTime() - start;

        assertEquals(designerA.view(), designerB.view());
        assertTrue(elapsed < CONVERGENCE_LIMIT_NANOS, "Konvergenz dauerte " + elapsed + " ns");
    }

    private static <K, V> void exchange(LwwElementSet<K, V> a, LwwElementSet<K, V> b) {
        b.apply(a.drainChanges());
        a.apply(b.drainChanges());
    }
}
