package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link CommonAncestorFinder} ({@code #2235}). Den eigentlichen Zeitnachweis liefert zusätzlich der
 * JMH-Benchmark {@code CommonAncestorFinderBenchmark} ({@code ./gradlew jmhBench -PjmhArgs=CommonAncestorFinder}).
 */
class CommonAncestorFinderTest {

    private static List<ContentHash> buildDag(MerkleTimelineDag dag, int nodes, boolean merges, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        List<ContentHash> ids = new ArrayList<>(nodes);
        for (int i = 0; i < nodes; i++) {
            byte[] payload = ByteBuffer.allocate(4).putInt(i).array();
            List<ContentHash> parents;
            if (i == 0) {
                parents = List.of();
            } else if (merges && i % 500 == 0) {
                parents = List.of(ids.get(i - 1), ids.get(random.nextInt(i - 1)));
            } else if (random.nextInt(10) == 0) {
                parents = List.of(ids.get(random.nextInt(i)));
            } else {
                parents = List.of(ids.get(i - 1));
            }
            ids.add(dag.commit(payload, parents, TimelineNode.ChoiceEdge.none("n")).id());
        }
        return ids;
    }

    /** Auf baumförmigen Historien identisch mit der naiven Vorfahrenmengen-Suche des DAGs. */
    @Test
    void matchesNaiveLcaOnTreeShapedHistory() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        List<ContentHash> ids = buildDag(dag, 3_000, false, 7);
        CommonAncestorFinder finder = CommonAncestorFinder.build(dag);
        assertEquals(3_000, finder.size());
        SplittableRandom random = new SplittableRandom(11);
        for (int q = 0; q < 300; q++) {
            ContentHash a = ids.get(random.nextInt(ids.size()));
            ContentHash b = ids.get(random.nextInt(ids.size()));
            assertEquals(dag.lowestCommonAncestor(a, b), finder.lowestCommonAncestor(a, b));
        }
        assertEquals(Optional.of(ids.get(5)), finder.lowestCommonAncestor(ids.get(5), ids.get(5)));
        assertEquals(0, finder.depth(ids.get(0)));
    }

    /**
     * Akzeptanz-Teil „exakt": Auch mit Merge-Knoten (inkl. dichter Merges, Criss-Cross, Mehrfach-Eltern und
     * getrennter Wurzeln) ist das Ergebnis identisch mit der naiven Vorfahrenmengen-Referenz.
     */
    @Test
    void matchesNaiveReferenceExactlyOnMergeDags() {
        for (long seed = 1; seed <= 12; seed++) {
            MerkleTimelineDag dag = new MerkleTimelineDag();
            List<ContentHash> ids = buildRandomMergeDag(dag, 1_500, seed);
            CommonAncestorFinder finder = CommonAncestorFinder.build(dag);
            assertTrue(finder.mergeCount() > 50, "zu wenige Merges: " + finder.mergeCount());
            SplittableRandom random = new SplittableRandom(seed * 31);
            for (int q = 0; q < 400; q++) {
                ContentHash a = ids.get(random.nextInt(ids.size()));
                ContentHash b = ids.get(random.nextInt(ids.size()));
                assertEquals(naiveLca(dag, a, b), finder.lowestCommonAncestor(a, b), "seed " + seed);
                assertEquals(dag.lowestCommonAncestor(a, b), finder.lowestCommonAncestor(a, b));
            }
        }
    }

    /** Criss-Cross: zwei gleich junge beste gemeinsame Vorfahren, Gleichstand per kleinstem Hash. */
    @Test
    void crissCrossTieBreakMatchesDag() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        ContentHash root = commit(dag, 0, List.of());
        ContentHash x = commit(dag, 1, List.of(root));
        ContentHash y = commit(dag, 2, List.of(root));
        ContentHash m1 = commit(dag, 3, List.of(x, y));
        ContentHash m2 = commit(dag, 4, List.of(y, x));
        ContentHash a = commit(dag, 5, List.of(m1));
        ContentHash b = commit(dag, 6, List.of(m2));
        CommonAncestorFinder finder = CommonAncestorFinder.build(dag);
        ContentHash expected = x.compareTo(y) < 0 ? x : y;
        assertEquals(Optional.of(expected), finder.lowestCommonAncestor(a, b));
        assertEquals(dag.lowestCommonAncestor(a, b), finder.lowestCommonAncestor(a, b));
        assertEquals(Optional.of(m1), finder.lowestCommonAncestor(m1, a));
    }

    /** Getrennte Wurzeln liefern leer, unbekannte Knoten werden abgewiesen. */
    @Test
    void emptyForDisjointRootsAndRejectsUnknownNodes() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        List<ContentHash> ids = buildDag(dag, 2_000, true, 3);
        ContentHash otherRoot = dag.commit(new byte[] {9, 9}, List.of(), TimelineNode.ChoiceEdge.none("x")).id();
        CommonAncestorFinder finder = CommonAncestorFinder.build(dag);
        assertTrue(finder.lowestCommonAncestor(ids.get(10), otherRoot).isEmpty());
        assertTrue(finder.lowestCommonAncestor(ids.get(1_999), otherRoot).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> finder.lowestCommonAncestor(ContentHash.of(new byte[] {1}), otherRoot));
    }

    private static ContentHash commit(MerkleTimelineDag dag, int payload, List<ContentHash> parents) {
        return dag.commit(new byte[] {(byte) payload, 7}, parents, TimelineNode.ChoiceEdge.none("n")).id();
    }

    /** Zufalls-DAG mit dichten Merges (jeder ~8. Knoten, 2–3 Eltern) und gelegentlich neuen Wurzeln. */
    private static List<ContentHash> buildRandomMergeDag(MerkleTimelineDag dag, int nodes, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        List<ContentHash> ids = new ArrayList<>(nodes);
        for (int i = 0; i < nodes; i++) {
            List<ContentHash> parents;
            int roll = random.nextInt(100);
            if (i == 0 || roll == 0) {
                parents = List.of();
            } else if (roll < 13 && i > 2) {
                Set<ContentHash> chosen = new LinkedHashSet<>();
                int count = 2 + random.nextInt(2);
                while (chosen.size() < count) {
                    chosen.add(ids.get(random.nextInt(i)));
                }
                parents = new ArrayList<>(chosen);
            } else if (roll < 40) {
                parents = List.of(ids.get(random.nextInt(i)));
            } else {
                parents = List.of(ids.get(i - 1));
            }
            ids.add(commit(dag, i, parents));
        }
        return ids;
    }

    /** Unabhängige naive Referenz: Schnitt der Vorfahrenmengen, höchste Generation, dann kleinster Hash. */
    private static Optional<ContentHash> naiveLca(MerkleTimelineDag dag, ContentHash a, ContentHash b) {
        Set<ContentHash> common = new HashSet<>(dag.ancestors(a));
        common.retainAll(dag.ancestors(b));
        return common.stream().max(Comparator.comparingInt(dag::generation)
                .thenComparing(Comparator.<ContentHash>reverseOrder()));
    }

    /**
     * Akzeptanz {@code #2235}: LCA-Suche in einem 50.000-Knoten-DAG mit Merges unter 0,2 ms (best-of-N, ns),
     * Ergebnisse stichprobenartig gegen die naive Referenz geprüft. Die harte
     * Grenze greift nur auf Rechnern mit mindestens 8 Kernen und Load-Average unter 3/4 der Kerne.
     */
    @Test
    void lcaQueryInFiftyThousandNodeDagIsBelowPointTwoMilliseconds() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        List<ContentHash> ids = buildDag(dag, 50_000, true, 2235);
        CommonAncestorFinder finder = CommonAncestorFinder.build(dag);
        assertEquals(99, finder.mergeCount());
        SplittableRandom random = new SplittableRandom(42);
        int pairs = 1_000;
        ContentHash[] left = new ContentHash[pairs];
        ContentHash[] right = new ContentHash[pairs];
        for (int p = 0; p < pairs; p++) {
            left[p] = ids.get(random.nextInt(ids.size()));
            right[p] = ids.get(random.nextInt(ids.size()));
        }
        long best = Long.MAX_VALUE;
        int sink = 0;
        for (int round = 0; round < 30; round++) {
            long start = System.nanoTime();
            for (int p = 0; p < pairs; p++) {
                sink += finder.lowestCommonAncestor(left[p], right[p]).map(ContentHash::hashCode).orElse(0);
            }
            best = Math.min(best, (System.nanoTime() - start) / pairs);
        }
        for (int p = 0; p < 20; p++) {
            assertEquals(naiveLca(dag, left[p], right[p]), finder.lowestCommonAncestor(left[p], right[p]));
        }
        System.out.println("[#2235] LCA best-of-30 mittlere Suche: " + best + " ns (sink " + sink + ")");
        int cpus = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cpus >= 8 && load >= 0 && load < cpus * 0.75) {
            assertTrue(best < 200_000, "LCA-Suche zu langsam: " + best + " ns");
        }
    }
}
