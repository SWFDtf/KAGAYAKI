package de.swfdtf.tools;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.StoryGraph;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4251}: 1.000 simulierte Playthroughs eines 200-Knoten-Graphen laufen ohne
 * Fehler ab; gleicher Seed liefert gleichen Bericht. Die Zeitgrenze von 2 s wird nur auf Rechnern mit mindestens
 * 8 Kernen und einer Systemlast unter der Hälfte der Kerne hart geprüft, sonst nur ausgegeben.
 */
class StoryPlaythroughFuzzerTest {

    private static final int NODES = 200;
    private static final int ENDINGS = 10;
    private static final long SEED = 4251L;
    private static final String ENTRY = "label:n0";

    /**
     * Deterministischer Graph mit 200 Knoten: Jeder Nicht-Ending-Knoten hat eine Weiter-Kante und eine
     * Auswahlkante, die auch rückwärts führen kann (Schleifen).
     */
    private static StoryGraph graph200() {
        StoryGraph.Builder builder = StoryGraph.builder();
        for (int i = 0; i < NODES; i++) {
            builder.scene("label:n" + i, "n" + i, "graph.vjava", i + 1);
        }
        SplittableRandom random = new SplittableRandom(SEED);
        for (int i = 0; i < NODES - ENDINGS; i++) {
            builder.edge("label:n" + i, "label:n" + (i + 1), ChoiceEdge.Kind.CHOICE, "weiter", null, i + 1);
            int target = random.nextInt(NODES);
            builder.edge("label:n" + i, "label:n" + target, ChoiceEdge.Kind.CHOICE, "option", null, i + 1);
        }
        return builder.build();
    }

    private static boolean gateActive() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < 0.5 * cores;
    }

    @Test
    void thousandPlaythroughsOnTwoHundredNodesRunWithoutFailureAndWithinTwoSeconds() {
        StoryGraph graph = graph200();
        assertEquals(NODES, graph.nodes().size());
        StoryPlaythroughFuzzer.Options options =
                new StoryPlaythroughFuzzer.Options(SEED, 1000, 500, StoryPlaythroughFuzzer.Strategy.MONTE_CARLO);

        long best = Long.MAX_VALUE;
        StoryPlaythroughFuzzer.Report report = null;
        for (int round = 0; round < 5; round++) {
            long start = System.nanoTime();
            report = StoryPlaythroughFuzzer.fuzz(graph, ENTRY, options);
            best = Math.min(best, System.nanoTime() - start);
        }

        assertEquals(1000, report.playthroughs());
        assertEquals(0, report.failures(), "Fehler: " + report.firstFailure());
        assertEquals(1000, report.completed() + report.capped(), "jeder Lauf endet genau einmal");
        assertTrue(report.capped() > 0, "Schleifen müssen das Schrittlimit auslösen");
        System.out.println("[StoryPlaythroughFuzzer] best-of-5 = " + best + " ns, "
                + report.steps() + " Schritte, Knoten " + report.nodesVisited() + "/" + report.nodeCount()
                + ", Kanten " + report.edgesVisited() + "/" + report.edgeCount());
        if (gateActive()) {
            assertTrue(best < 2_000_000_000L, "best-of-5 " + best + " ns überschreitet 2 s");
        }
    }

    @Test
    void sameSeedProducesIdenticalReport() {
        StoryGraph graph = graph200();
        StoryPlaythroughFuzzer.Options options = new StoryPlaythroughFuzzer.Options(
                SEED, 500, 300, StoryPlaythroughFuzzer.Strategy.COVERAGE_GUIDED);

        StoryPlaythroughFuzzer.Report first = StoryPlaythroughFuzzer.fuzz(graph, ENTRY, options);
        StoryPlaythroughFuzzer.Report second = StoryPlaythroughFuzzer.fuzz(graph, ENTRY, options);

        assertEquals(first, second);
        assertEquals(0, first.failures());
    }

    @Test
    void coverageGuidedVisitsAtLeastAsManyEdgesAsMonteCarlo() {
        StoryGraph graph = graph200();
        StoryPlaythroughFuzzer.Report monteCarlo = StoryPlaythroughFuzzer.fuzz(graph, ENTRY,
                new StoryPlaythroughFuzzer.Options(SEED, 200, 40, StoryPlaythroughFuzzer.Strategy.MONTE_CARLO));
        StoryPlaythroughFuzzer.Report guided = StoryPlaythroughFuzzer.fuzz(graph, ENTRY,
                new StoryPlaythroughFuzzer.Options(SEED, 200, 40, StoryPlaythroughFuzzer.Strategy.COVERAGE_GUIDED));

        assertTrue(guided.edgesVisited() >= monteCarlo.edgesVisited(),
                "guided " + guided.edgesVisited() + " < mc " + monteCarlo.edgesVisited());
        assertEquals(0, guided.failures());
    }

    @Test
    void missingEntryIsRejectedWithIllegalArgument() {
        StoryGraph graph = graph200();
        StoryPlaythroughFuzzer.Options options =
                new StoryPlaythroughFuzzer.Options(SEED, 10, 10, StoryPlaythroughFuzzer.Strategy.MONTE_CARLO);

        assertThrows(IllegalArgumentException.class,
                () -> StoryPlaythroughFuzzer.fuzz(graph, "label:fehlt", options));
    }
}
