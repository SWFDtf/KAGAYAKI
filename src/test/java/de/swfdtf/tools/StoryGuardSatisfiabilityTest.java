package de.swfdtf.tools;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.ConditionGuard;
import de.swfdtf.narrative.StoryGraph;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4229}: Kante mit {@code flagA == true && flagA == false} auf einem Pfad wird als
 * {@code NAR004_UNSAT_GUARD} markiert.
 */
class StoryGuardSatisfiabilityTest {

    @Test
    void contradictoryGuardOnReachableEdgeIsMarkedUnsat() {
        StoryGraph graph = StoryGraph.builder()
                .scene("start", "start", "t.vjava", 1)
                .scene("a", "a", "t.vjava", 2)
                .scene("ending_ok", "ending_ok", "t.vjava", 3)
                .edge("start", "a", ChoiceEdge.Kind.CHOICE, "Weg",
                        ConditionGuard.parse("flagA == true && flagA == false"), 2)
                .edge("start", "ending_ok", ChoiceEdge.Kind.CHOICE, "Anderer Weg", null, 3)
                .build();

        List<StoryReachabilityAnalyzer.Diagnostic> diagnostics = StoryGuardSatisfiability.analyze(graph, "start");

        assertEquals(1, diagnostics.size());
        assertEquals(StoryGuardSatisfiability.CODE_UNSAT, diagnostics.get(0).code());
        assertEquals("start", diagnostics.get(0).nodeKey());
    }

    @Test
    void satisfiableAndUnknownGuardsAreNotMarked() {
        assertFalse(StoryGuardSatisfiability.isUnsatisfiable(ConditionGuard.parse("flagA == true")));
        assertFalse(StoryGuardSatisfiability.isUnsatisfiable(ConditionGuard.parse("not flagA or flagA")));
        assertFalse(StoryGuardSatisfiability.isUnsatisfiable(ConditionGuard.parse("len(inventar) != 0")));
    }

    @Test
    void contradictionsAreDetectedInPropositionalForm() {
        assertTrue(StoryGuardSatisfiability.isUnsatisfiable(ConditionGuard.parse("flagA && not flagA")));
        assertTrue(StoryGuardSatisfiability.isUnsatisfiable(ConditionGuard.parse("flagA != flagA")));
    }

    @Test
    void unreachableContradictionIsNotReportedByNar004() {
        StoryGraph graph = StoryGraph.builder()
                .scene("start", "start", "t.vjava", 1)
                .scene("u", "u", "t.vjava", 2)
                .scene("v", "v", "t.vjava", 3)
                .edge("start", "start", ChoiceEdge.Kind.JUMP, null, null, 1)
                .edge("u", "v", ChoiceEdge.Kind.CHOICE, "x",
                        ConditionGuard.parse("flagA == true && flagA == false"), 2)
                .build();

        assertEquals(0, StoryGuardSatisfiability.analyze(graph, "start").size());
    }
}
