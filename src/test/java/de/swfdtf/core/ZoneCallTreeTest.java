package de.swfdtf.core;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft den {@link ZoneCallTree} (#1284): Hierarchie, Inklusiv-/Eigenzeit, Perzentile, Sortierung, Overhead. */
class ZoneCallTreeTest {

    private static ZoneCallTree.NodeStats find(List<ZoneCallTree.NodeStats> stats, String path) {
        return stats.stream().filter(s -> s.path().equals(path)).findFirst()
                .orElseThrow(() -> new AssertionError("Knoten fehlt: " + path + " in " + stats));
    }

    @Test
    void nestedZonesSplitInclusiveAndSelfTime() {
        AtomicLong now = new AtomicLong();
        ZoneCallTree tree = new ZoneCallTree(now::get);

        tree.enter("frame");       // t = 0
        now.set(10);
        tree.enter("shadow");      // t = 10
        now.set(30);
        tree.exit();               // shadow: incl 20, self 20
        now.set(50);
        tree.exit();               // frame: incl 50, self 30

        List<ZoneCallTree.NodeStats> stats = tree.snapshot(ZoneCallTree.SortKey.INCLUSIVE);
        ZoneCallTree.NodeStats frame = find(stats, "frame");
        ZoneCallTree.NodeStats shadow = find(stats, "frame/shadow");
        assertEquals(1, frame.depth());
        assertEquals(2, shadow.depth());
        assertEquals(50L, frame.inclusiveNanos());
        assertEquals(30L, frame.selfNanos());
        assertEquals(20L, shadow.inclusiveNanos());
        assertEquals(20L, shadow.selfNanos());
    }

    @Test
    void repeatedCallsAccumulateCountAndPercentiles() {
        AtomicLong now = new AtomicLong();
        ZoneCallTree tree = new ZoneCallTree(now::get);
        for (int i = 1; i <= 100; i++) {
            tree.enter("work");
            now.addAndGet(i);
            tree.exit();
        }

        ZoneCallTree.NodeStats work = find(tree.snapshot(ZoneCallTree.SortKey.COUNT), "work");
        assertEquals(100L, work.count());
        assertEquals(5050L, work.inclusiveNanos());
        assertEquals(95L, work.p95Nanos(), "Nearest-Rank p95 über 1..100");
        assertEquals(99L, work.p99Nanos(), "Nearest-Rank p99 über 1..100");
    }

    @Test
    void snapshotIsSortedBySelfTimeDescending() {
        AtomicLong now = new AtomicLong();
        ZoneCallTree tree = new ZoneCallTree(now::get);
        tree.enter("small");
        now.addAndGet(5);
        tree.exit();
        tree.enter("big");
        now.addAndGet(50);
        tree.exit();

        List<ZoneCallTree.NodeStats> bySelf = tree.snapshot(ZoneCallTree.SortKey.SELF);
        assertEquals("big", bySelf.get(0).path());
        assertEquals("small", bySelf.get(1).path());
    }

    @Test
    void unbalancedExitAndExcessiveDepthAreRejected() {
        ZoneCallTree tree = new ZoneCallTree(() -> 0L);
        assertThrows(IllegalStateException.class, tree::exit);
        for (int i = 0; i < ZoneCallTree.MAX_DEPTH; i++) {
            tree.enter("z");
        }
        assertThrows(IllegalStateException.class, () -> tree.enter("zu tief"));
    }

    @Test
    void resetDropsAllRecordings() {
        AtomicLong now = new AtomicLong();
        ZoneCallTree tree = new ZoneCallTree(now::get);
        tree.enter("a");
        now.set(7);
        tree.exit();
        tree.reset();
        assertTrue(tree.snapshot(ZoneCallTree.SortKey.INCLUSIVE).isEmpty());
    }

    /**
     * Overhead bei 2.000 Zonenaufrufen je Frame unter 0,2 ms (Median über viele Frames). Zeitgrenzen gelten nur auf
     * ausreichend großen, ruhigen Rechnern (mindestens 8 Kerne, Systemlast unter 3/4 der Kerne).
     */
    @Test
    void overheadOfTwoThousandZoneCallsPerFrameStaysBelowTwoTenthsOfAMillisecond() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        Assumptions.assumeTrue(cores >= 8 && load >= 0 && load < 0.75 * cores,
                "Zeitmessung nur auf ruhigen Rechnern (Kerne=" + cores + ", Last=" + load + ")");

        String[] names = new String[8];
        for (int i = 0; i < names.length; i++) {
            names[i] = "zone" + i;
        }
        ZoneCallTree tree = new ZoneCallTree();
        int frames = 600;
        int warmup = 100;
        long[] frameNanos = new long[frames];
        for (int f = 0; f < frames; f++) {
            long start = System.nanoTime();
            tree.enter("frame");
            for (int z = 0; z < 2000; z++) {
                tree.enter(names[z & 7]);
                tree.exit();
            }
            tree.exit();
            frameNanos[f] = System.nanoTime() - start;
        }
        List<Long> measured = new ArrayList<>();
        for (int f = warmup; f < frames; f++) {
            measured.add(frameNanos[f]);
        }
        long[] sorted = measured.stream().mapToLong(Long::longValue).sorted().toArray();
        long median = sorted[sorted.length / 2];
        assertTrue(median < 200_000L, "Median pro Frame " + median + " ns, erlaubt < 200000 ns "
                + Arrays.toString(Arrays.copyOf(sorted, 3)));
        assertEquals(2000L * frames, tree.snapshot(ZoneCallTree.SortKey.COUNT).stream()
                .filter(s -> s.depth() == 2).mapToLong(ZoneCallTree.NodeStats::count).sum());
    }
}
