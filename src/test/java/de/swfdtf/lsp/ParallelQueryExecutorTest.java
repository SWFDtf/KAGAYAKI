package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5329}: Unabhängige Queries laufen parallel auf virtuellen Threads, Zyklen werden erkannt,
 * und die Analyse eines großen Projekts (hier: 8 gleich große CPU-Queries) skaliert mit 8 Kernen um Faktor 5.
 * Die Zeitgrenze wird nur bei mindestens 8 Kernen und einer Last unter 3/4 der Kerne hart geprüft.
 */
@Timeout(120)
class ParallelQueryExecutorTest {

    @Test
    void dependentResultsArePassedInOrder() {
        Map<String, Object> results = new ParallelQueryExecutor()
                .add("a", List.of(), in -> 1)
                .add("b", List.of(), in -> 2)
                .add("c", List.of("a", "b"), in -> (Integer) in.get("a") + (Integer) in.get("b"))
                .add("d", List.of("c"), in -> (Integer) in.get("c") * 10)
                .run();
        assertEquals(30, results.get("d"));
        assertEquals(3, results.get("c"));
        assertEquals(List.of("a", "b", "c", "d"), List.copyOf(results.keySet()));
    }

    @Test
    void cycleIsDetectedBeforeRunning() {
        ParallelQueryExecutor exec = new ParallelQueryExecutor()
                .add("a", List.of("b"), in -> 1)
                .add("b", List.of("c"), in -> 2)
                .add("c", List.of("a"), in -> 3);
        Optional<List<String>> cycle = exec.findCycle();
        assertTrue(cycle.isPresent());
        List<String> path = cycle.get();
        assertEquals(path.get(0), path.get(path.size() - 1), "Zyklus schließt sich: " + path);
        assertTrue(path.containsAll(List.of("a", "b", "c")));
        ParallelQueryExecutor.CyclicQueryException ex = assertThrows(ParallelQueryExecutor.CyclicQueryException.class,
                exec::run);
        assertTrue(ex.getMessage().contains("->"));
    }

    @Test
    void acyclicGraphHasNoCycle() {
        assertFalse(new ParallelQueryExecutor()
                .add("x", List.of(), in -> 0)
                .add("y", List.of("x"), in -> 0)
                .findCycle().isPresent());
    }

    @Test
    void unknownDependencyIsRejected() {
        ParallelQueryExecutor exec = new ParallelQueryExecutor().add("x", List.of("nirgends"), in -> 0);
        assertThrows(IllegalArgumentException.class, exec::findCycle);
    }

    @Test
    void failingQueryPropagatesToRun() {
        ParallelQueryExecutor exec = new ParallelQueryExecutor()
                .add("boom", List.of(), in -> {
                    throw new IllegalStateException("Analysefehler");
                })
                .add("folge", List.of("boom"), in -> 1);
        assertThrows(CompletionException.class, exec::run);
    }

    @Test
    void independentQueriesRunAtTheSameTime() {
        CountDownLatch bothStarted = new CountDownLatch(2);
        ParallelQueryExecutor exec = new ParallelQueryExecutor()
                .add("left", List.of(), in -> {
                    bothStarted.countDown();
                    await(bothStarted);
                    return "l";
                })
                .add("right", List.of(), in -> {
                    bothStarted.countDown();
                    await(bothStarted);
                    return "r";
                });
        Map<String, Object> results = exec.run();
        assertEquals("l", results.get("left"));
        assertEquals("r", results.get("right"));
    }

    @Test
    void eightIndependentAnalysesScaleByFactorFive() {
        int queries = 8;
        long iterations = calibrate();
        long seqBest = Long.MAX_VALUE;
        long parBest = Long.MAX_VALUE;
        for (int round = 0; round < 3; round++) {
            long t0 = System.nanoTime();
            for (int q = 0; q < queries; q++) {
                spin(iterations, q);
            }
            seqBest = Math.min(seqBest, System.nanoTime() - t0);

            ParallelQueryExecutor exec = new ParallelQueryExecutor();
            for (int q = 0; q < queries; q++) {
                int seed = q;
                exec.add("q" + q, List.of(), in -> spin(iterations, seed));
            }
            long t1 = System.nanoTime();
            exec.run();
            parBest = Math.min(parBest, System.nanoTime() - t1);
        }
        double speedup = (double) seqBest / parBest;
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        int cores = Runtime.getRuntime().availableProcessors();
        System.out.println("[#5329] 8 Analysen: sequentiell " + seqBest / 1_000_000 + " ms, parallel "
                + parBest / 1_000_000 + " ms, Faktor " + String.format(java.util.Locale.ROOT, "%.2f", speedup)
                + " (Kerne " + cores + ", Last " + load + ")");
        if (cores >= 8 && load >= 0 && load < 0.75 * cores) {
            assertTrue(speedup >= 5.0, "Skalierung mit 8 Kernen muss mindestens Faktor 5 sein, war " + speedup);
        }
    }

    /** Wählt eine Iterationszahl, bei der eine einzelne Analyse etwa 150 ms dauert. */
    private static long calibrate() {
        long n = 1_000_000;
        while (true) {
            long t0 = System.nanoTime();
            spin(n, 0);
            long ms = (System.nanoTime() - t0) / 1_000_000;
            if (ms >= 150) {
                return n;
            }
            n *= 2;
        }
    }

    private static long spin(long iterations, long seed) {
        long acc = seed + 1;
        for (long i = 0; i < iterations; i++) {
            acc = acc * 6364136223846793005L + 1442695040888963407L;
        }
        return acc;
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Queries laufen nicht gleichzeitig");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
