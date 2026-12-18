package de.swfdtf.tools;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.StoryGraph;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@code #4237}: Coverage-Report mit prozentualer Kantenabdeckung und exakter Liste ungetesteter
 * {@code ChoiceEdge}-IDs.
 */
class KgyTraceCoverageAnalyzerTest {

    /** Graph start→a (CHOICE), start→b (CHOICE), a→end (JUMP), b→end (CHOICE); vier Knoten, vier Kanten. */
    private static StoryGraph graph() {
        return StoryGraph.builder()
                .scene("start", "start", "t.vjava", 1)
                .scene("a", "a", "t.vjava", 2)
                .scene("b", "b", "t.vjava", 3)
                .scene("end", "end", "t.vjava", 4)
                .edge("start", "a", ChoiceEdge.Kind.CHOICE, "A", null, 1)
                .edge("start", "b", ChoiceEdge.Kind.CHOICE, "B", null, 2)
                .edge("a", "end", ChoiceEdge.Kind.JUMP, null, null, 3)
                .edge("b", "end", ChoiceEdge.Kind.CHOICE, "Zu Ende", null, 4)
                .build();
    }

    private static int edgeId(StoryGraph graph, String from, String to) {
        int fromId = graph.nodeByKey(from).orElseThrow().id();
        int toId = graph.nodeByKey(to).orElseThrow().id();
        return graph.edges().stream()
                .filter(e -> e.from() == fromId && e.to() == toId)
                .findFirst().orElseThrow().id();
    }

    @Test
    void coverageReportContainsPercentagesAndExactUncoveredChoiceIds() {
        StoryGraph graph = graph();
        int startToA = edgeId(graph, "start", "a");
        int aToEnd = edgeId(graph, "a", "end");
        int startToB = edgeId(graph, "start", "b");
        int bToEnd = edgeId(graph, "b", "end");
        String trace = "# Playthrough 1\n"
                + "N " + graph.nodeByKey("start").orElseThrow().id() + "\n"
                + "N " + graph.nodeByKey("a").orElseThrow().id() + "\n"
                + "E " + startToA + "\n"
                + "E " + aToEnd + "\n";

        KgyTraceCoverageAnalyzer.Report report = KgyTraceCoverageAnalyzer.analyze(graph, List.of(trace));

        assertEquals(4, report.nodeCount());
        assertEquals(2, report.coveredNodes());
        assertEquals(50.0, report.nodePercent(), 0.0);
        assertEquals(4, report.edgeCount());
        assertEquals(2, report.coveredEdges());
        assertEquals(50.0, report.edgePercent(), 0.0);
        assertEquals(3, report.choiceCount());
        assertEquals(1, report.coveredChoices());
        assertEquals(100.0 / 3.0, report.choicePercent(), 1e-9);
        assertEquals(List.of(startToB, bToEnd).stream().sorted().toList(), report.uncoveredChoiceIds());
    }

    @Test
    void tracesOfOneBuildAreAggregated() {
        StoryGraph graph = graph();
        String first = "E " + edgeId(graph, "start", "a") + "\n";
        String second = "E " + edgeId(graph, "start", "b") + "\nE " + edgeId(graph, "b", "end") + "\n";

        KgyTraceCoverageAnalyzer.Report report = KgyTraceCoverageAnalyzer.analyze(graph, List.of(first, second));

        assertEquals(3, report.coveredEdges());
        assertEquals(75.0, report.edgePercent(), 0.0);
        assertEquals(List.of(), report.uncoveredChoiceIds());
    }

    @Test
    void unknownIdAndMalformedLinesAreRejected() {
        StoryGraph graph = graph();
        assertThrows(IllegalArgumentException.class,
                () -> KgyTraceCoverageAnalyzer.analyze(graph, List.of("E 99\n")));
        assertThrows(IllegalArgumentException.class,
                () -> KgyTraceCoverageAnalyzer.analyze(graph, List.of("X 1\n")));
        assertThrows(IllegalArgumentException.class,
                () -> KgyTraceCoverageAnalyzer.analyze(graph, List.of("E 1 2\n")));
    }
}
