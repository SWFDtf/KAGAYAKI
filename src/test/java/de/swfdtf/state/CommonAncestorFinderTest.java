package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashSet;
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

    /** Mit Merge-Knoten ist das Ergebnis stets ein echter gemeinsamer Vorfahr; getrennte Wurzeln liefern leer. */
    @Test
    void resultIsCommonAncestorInMergeDagAndEmptyForDisjointRoots() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        List<ContentHash> ids = buildDag(dag, 2_000, true, 3);
        ContentHash otherRoot = dag.commit(new byte[] {9, 9}, List.of(), TimelineNode.ChoiceEdge.none("x")).id();
        CommonAncestorFinder finder = CommonAncestorFinder.build(dag);
        SplittableRandom random = new SplittableRandom(5);
        for (int q = 0; q < 200; q++) {
            ContentHash a = ids.get(random.nextInt(ids.size()));
            ContentHash b = ids.get(random.nextInt(ids.size()));
            ContentHash lca = finder.lowestCommonAncestor(a, b).orElseThrow();
            Set<ContentHash> common = new HashSet<>(dag.ancestors(a));
            common.retainAll(dag.ancestors(b));
            assertTrue(common.contains(lca));
        }
        assertTrue(finder.lowestCommonAncestor(ids.get(10), otherRoot).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> finder.lowestCommonAncestor(ContentHash.of(new byte[] {1}), otherRoot));
    }

    /**
     * Akzeptanz {@code #2235}: LCA-Suche in einem 50.000-Knoten-DAG unter 0,2 ms (best-of-N, ns). Die harte
     * Grenze greift nur auf Rechnern mit mindestens 8 Kernen und Load-Average unter 3/4 der Kerne.
     */
    @Test
    void lcaQueryInFiftyThousandNodeDagIsBelowPointTwoMilliseconds() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        List<ContentHash> ids = buildDag(dag, 50_000, true, 2235);
        CommonAncestorFinder finder = CommonAncestorFinder.build(dag);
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
        System.out.println("[#2235] LCA best-of-30 mittlere Suche: " + best + " ns (sink " + sink + ")");
        int cpus = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cpus >= 8 && load >= 0 && load < cpus * 0.75) {
            assertTrue(best < 200_000, "LCA-Suche zu langsam: " + best + " ns");
        }
    }
}
