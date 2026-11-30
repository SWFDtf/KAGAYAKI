package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für den rollierenden XXH3-State-Hasher ({@code #2245}). */
class RollingStateHasherTest {

    private static final int VARIABLES = 2_000;
    private static final int CHANGES_PER_TICK = 16;
    private static final int ENTITY_LONGS = 256 * 4;

    @Test
    void variableDigestIsOrderIndependentAndIncremental() {
        Map<String, Object> forward = new LinkedHashMap<>();
        Map<String, Object> backward = new TreeMap<>(Comparator.reverseOrder());
        for (int i = 0; i < 100; i++) {
            forward.put("v" + i, i * 3);
            backward.put("v" + i, i * 3);
        }
        RollingStateHasher a = new RollingStateHasher();
        RollingStateHasher b = new RollingStateHasher();
        a.syncVariables(forward);
        b.syncVariables(backward);
        assertEquals(a.variableDigest(), b.variableDigest());

        a.putVariable("v7", "geändert");
        a.removeVariable("v8");
        forward.put("v7", "geändert");
        forward.remove("v8");
        RollingStateHasher fresh = new RollingStateHasher();
        fresh.syncVariables(forward);
        assertEquals(fresh.variableDigest(), a.variableDigest());
        assertNotEquals(a.variableDigest(), b.variableDigest());
        // Typ ist Teil der Kanonisierung: Integer 1 ≠ String "1".
        RollingStateHasher typed = new RollingStateHasher();
        typed.putVariable("x", 1);
        long intDigest = typed.variableDigest();
        typed.putVariable("x", "1");
        assertNotEquals(intDigest, typed.variableDigest());
    }

    @Test
    void tickHashCoversPcRngEntitiesAndRollsForward() {
        long[] entities = {1, 2, 3, 4};
        RollingStateHasher base = new RollingStateHasher();
        long h1 = base.tick(1, 10, 99, entities, 4);
        long h2 = base.tick(2, 10, 99, entities, 4);
        assertNotEquals(h1, h2);

        RollingStateHasher same = new RollingStateHasher();
        assertEquals(h1, same.tick(1, 10, 99, entities, 4));
        assertNotEquals(h1, new RollingStateHasher().tick(1, 11, 99, entities, 4));
        assertNotEquals(h1, new RollingStateHasher().tick(1, 10, 98, entities, 4));
        assertNotEquals(h1, new RollingStateHasher().tick(1, 10, 99, new long[] {1, 2, 3, 5}, 4));
        RollingStateHasher withVar = new RollingStateHasher();
        withVar.putVariable("gold", 5);
        assertNotEquals(h1, withVar.tick(1, 10, 99, entities, 4));

        // Rollierend: Eine Abweichung in Tick 1 bleibt in Tick 2 sichtbar, obwohl Tick 2 identisch ist.
        RollingStateHasher diverged = new RollingStateHasher();
        diverged.tick(1, 10, 98, entities, 4);
        assertNotEquals(h2, diverged.tick(2, 10, 99, entities, 4));
    }

    /**
     * Benchmark (best-of-N statt JMH, keine neue Abhängigkeit): 2 000 Variablen, 16 Änderungen pro Tick,
     * 256 Minigame-Entities à 4 {@code long}s. Kriterium: unter 50 µs pro Tick.
     */
    @Test
    void tickOverheadStaysBelowFiftyMicroseconds() {
        RollingStateHasher hasher = new RollingStateHasher();
        Map<String, Object> state = new LinkedHashMap<>();
        for (int i = 0; i < VARIABLES; i++) {
            state.put("var." + i, i % 3 == 0 ? "text-" + i : (Object) (i * 7L));
        }
        hasher.syncVariables(state);
        long[] entities = new long[ENTITY_LONGS];
        String[] keys = new String[VARIABLES];
        for (int i = 0; i < VARIABLES; i++) {
            keys[i] = "var." + i;
        }
        long[] tick = {0};
        long[] sink = {0};
        Runnable oneTick = () -> {
            long t = ++tick[0];
            for (int c = 0; c < CHANGES_PER_TICK; c++) {
                hasher.putVariable(keys[(int) ((t * 31 + c * 97) % VARIABLES)], t + c);
            }
            for (int e = 0; e < ENTITY_LONGS; e++) {
                entities[e] += e ^ t;
            }
            sink[0] ^= hasher.tick(t, t * 3, t * 0x9E3779B97F4A7C15L, entities, ENTITY_LONGS);
        };
        long best = bestOfNanos(20_000, 2_000, oneTick);
        System.out.printf("RollingStateHasher: best-of-2000 = %.2f µs/Tick (%d Variablen, %d Änderungen, "
                + "%d B Entities, Prüfwert %x, harte Grenze aktiv: %b)%n", best / 1_000.0, VARIABLES,
                CHANGES_PER_TICK, ENTITY_LONGS * 8,
                sink[0], quietMachine());
        assertEquals(VARIABLES, hasher.variableCount());
        assertNotEquals(0L, hasher.current());
        if (quietMachine()) {
            assertTrue(best < 50_000L, "Hash-Overhead pro Tick " + best + " ns ≥ 50 µs");
        }
    }

    private static long bestOfNanos(int warmups, int runs, Runnable work) {
        for (int i = 0; i < warmups; i++) {
            work.run();
        }
        long best = Long.MAX_VALUE;
        for (int i = 0; i < runs; i++) {
            long t0 = System.nanoTime();
            work.run();
            best = Math.min(best, System.nanoTime() - t0);
        }
        return best;
    }

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }
}
