package de.swfdtf.lsp;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.ConditionGuard;
import de.swfdtf.narrative.StoryGraph;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Pfadabdeckungs-Analyse ({@code #5315}): ein Ende mit widersprüchlichen Flag-Forderungen ist
 * unerreichbar, konsistente Enden sind erreichbar, und die Tiefengrenze erzeugt keine falschen Meldungen.
 */
class BranchCoverageAnalyzerTest {

    /** Ende mit {@code flag_a} und {@code not flag_a} auf demselben Pfad: unerreichbar. */
    @Test
    void endRequiringContradictoryFlagsIsReportedUnreachable() {
        StoryGraph graph = StoryGraph.builder()
                .scene("start", "Start", "story.vjava", 1)
                .scene("mid", "Mitte", "story.vjava", 5)
                .scene("end_ok", "Gutes Ende", "story.vjava", 10)
                .scene("end_bad", "Widersprüchliches Ende", "story.vjava", 20)
                .edge("start", "mid", ChoiceEdge.Kind.JUMP, null, ConditionGuard.parse("flag_a"), 2)
                .edge("mid", "end_bad", ChoiceEdge.Kind.JUMP, null, ConditionGuard.parse("not flag_a"), 6)
                .edge("start", "end_ok", ChoiceEdge.Kind.CHOICE, "Weiter", null, 3)
                .build();

        BranchCoverageAnalyzer.Report report = BranchCoverageAnalyzer.analyze(graph, 10);

        assertEquals(1, report.unreachableEnds().size());
        BranchCoverageAnalyzer.Unreachable bad = report.unreachableEnds().get(0);
        assertEquals("end_bad", ((de.swfdtf.narrative.SceneNode) bad.end()).key());
        assertTrue(bad.reason().contains("flag_a"), bad.reason());
        assertEquals(1, report.reachableEnds().size());
        assertEquals("end_ok", ((de.swfdtf.narrative.SceneNode) report.reachableEnds().get(0)).key());
    }

    @Test
    void consistentFlagsKeepEndReachable() {
        StoryGraph graph = StoryGraph.builder()
                .scene("start", "Start", "story.vjava", 1)
                .scene("mid", "Mitte", "story.vjava", 5)
                .scene("end", "Ende", "story.vjava", 9)
                .edge("start", "mid", ChoiceEdge.Kind.JUMP, null, ConditionGuard.parse("flag_a"), 2)
                .edge("mid", "end", ChoiceEdge.Kind.JUMP, null, ConditionGuard.parse("flag_a && flag_b"), 6)
                .build();

        BranchCoverageAnalyzer.Report report = BranchCoverageAnalyzer.analyze(graph, 10);

        assertTrue(report.unreachableEnds().isEmpty());
        assertEquals(1, report.reachableEnds().size());
    }

    @Test
    void depthLimitDoesNotReportEndsBehindTruncatedPaths() {
        StoryGraph graph = StoryGraph.builder()
                .scene("start", "Start", "story.vjava", 1)
                .scene("n1", "N1", "story.vjava", 2)
                .scene("n2", "N2", "story.vjava", 3)
                .scene("n3", "N3", "story.vjava", 4)
                .scene("end_bad", "Ende", "story.vjava", 5)
                .edge("start", "n1", ChoiceEdge.Kind.JUMP, null, ConditionGuard.parse("flag_a"), 1)
                .edge("n1", "n2", ChoiceEdge.Kind.JUMP, null, null, 2)
                .edge("n2", "n3", ChoiceEdge.Kind.JUMP, null, null, 3)
                .edge("n3", "end_bad", ChoiceEdge.Kind.JUMP, null, ConditionGuard.parse("not flag_a"), 4)
                .build();

        assertTrue(BranchCoverageAnalyzer.analyze(graph, 2).unreachableEnds().isEmpty(),
                "Abgeschnittene Pfade dürfen kein Ende als unerreichbar melden");
        List<BranchCoverageAnalyzer.Unreachable> deep =
                BranchCoverageAnalyzer.analyze(graph, 10).unreachableEnds();
        assertEquals(1, deep.size());
    }
}
