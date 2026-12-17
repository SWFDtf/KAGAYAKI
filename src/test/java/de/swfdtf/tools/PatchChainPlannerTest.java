package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link PatchChainPlanner} (#2843): Dijkstra wählt bei fünf Versionen den Pfad mit minimaler Download-Größe.
 */
class PatchChainPlannerTest {

    private static final String[] VERSIONS = {"v1.0", "v1.1", "v1.2", "v1.3", "v1.4"};

    private static List<PatchChainPlanner.Edge> randomForwardEdges(long seed) {
        Random random = new Random(seed);
        List<PatchChainPlanner.Edge> edges = new ArrayList<>();
        for (int i = 0; i < VERSIONS.length; i++) {
            for (int j = i + 1; j < VERSIONS.length; j++) {
                edges.add(new PatchChainPlanner.Edge(VERSIONS[i], VERSIONS[j], 1_000L + random.nextInt(900_000)));
            }
        }
        return edges;
    }

    private static long bruteForceMinimum(List<PatchChainPlanner.Edge> edges, int from, int to) {
        if (from == to) {
            return 0L;
        }
        long best = Long.MAX_VALUE;
        for (PatchChainPlanner.Edge edge : edges) {
            if (!edge.from().equals(VERSIONS[from])) {
                continue;
            }
            int next = List.of(VERSIONS).indexOf(edge.to());
            if (next > to) {
                continue;
            }
            long rest = bruteForceMinimum(edges, next, to);
            if (rest != Long.MAX_VALUE) {
                best = Math.min(best, edge.bytes() + rest);
            }
        }
        return best;
    }

    @Test
    void pathWithMinimalDownloadSizeIsChosenForFiveVersionsAndIsFast() {
        List<PatchChainPlanner.Edge> edges = randomForwardEdges(7L);
        Optional<PatchChainPlanner.Plan> plan = PatchChainPlanner.plan(edges, "v1.0", "v1.4");
        assertTrue(plan.isPresent());
        assertEquals(bruteForceMinimum(edges, 0, 4), plan.get().totalBytes(), "minimale Download-Größe");
        assertEquals("v1.0", plan.get().versions().get(0));
        assertEquals("v1.4", plan.get().versions().get(plan.get().versions().size() - 1));
        for (int i = 0; i < plan.get().hops(); i++) {
            String a = plan.get().versions().get(i);
            String b = plan.get().versions().get(i + 1);
            assertTrue(edges.stream().anyMatch(e -> e.from().equals(a) && e.to().equals(b)), "Kante existiert");
        }

        long bestNanos = Long.MAX_VALUE;
        for (int run = 0; run < 50; run++) {
            long start = System.nanoTime();
            PatchChainPlanner.plan(edges, "v1.0", "v1.4");
            bestNanos = Math.min(bestNanos, System.nanoTime() - start);
        }
        double millis = bestNanos / 1_000_000.0;
        System.out.printf("PatchChainPlanner best-of-50: %.4f ms%n", millis);
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8 && load >= 0 && load < 0.5 * cores) {
            assertTrue(millis < 5.0, "Dijkstra braucht " + millis + " ms");
        }
    }

    @Test
    void squashedDirectPatchWinsWhenCheaperThanChain() {
        List<PatchChainPlanner.Edge> edges = new ArrayList<>(List.of(
                new PatchChainPlanner.Edge("v1.0", "v1.1", 500L),
                new PatchChainPlanner.Edge("v1.1", "v1.2", 500L),
                new PatchChainPlanner.Edge("v1.0", "v1.2", 300L)));
        PatchChainPlanner.Plan plan = PatchChainPlanner.plan(edges, "v1.0", "v1.2").orElseThrow();
        assertEquals(List.of("v1.0", "v1.2"), plan.versions());
        assertEquals(300L, plan.totalBytes());
        assertEquals(1, plan.hops());
    }

    @Test
    void unreachableTargetYieldsEmptyPlan() {
        List<PatchChainPlanner.Edge> edges = List.of(new PatchChainPlanner.Edge("v1.0", "v1.1", 10L));
        assertFalse(PatchChainPlanner.plan(edges, "v1.0", "v2.0").isPresent());
    }
}
