package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4937}: Testgraph mit fünf eingebauten Fehlern meldet alle fünf.
 */
class AnimGraphLinterTest {

    @Test
    void testGraphWithFiveDefectsReportsAllFive() {
        AnimGraphDocument doc = new AnimGraphDocument();
        doc.parameter("speed", 0f);
        doc.parameter("unused_param", 1f); // Fehler 5: ungenutzter Parameter

        doc.addClip("idle_clip", "idle", 1f, true, 0, 0);
        doc.addClip("walk_clip", "walk", 1f, true, 100, 0);
        doc.addClip("orphan_clip", "orphan", 1f, true, 200, 0); // Fehler 1: unerreichbarer Knoten

        AnimGraphDocument.Node sm = doc.addStateMachine("loco", 0.2f, 50, 100);
        sm.defaultState = "idle";
        sm.states.add(new AnimGraphDocument.State("idle", "idle_clip"));
        sm.states.add(new AnimGraphDocument.State("dead_end", "walk_clip")); // Fehler 3: fehlender Ausgang
        sm.states.add(new AnimGraphDocument.State("unreachable", "walk_clip")); // Fehler 2: unerreichbarer Zustand
        sm.states.add(new AnimGraphDocument.State("trap_a", "walk_clip"));
        sm.states.add(new AnimGraphDocument.State("trap_b", "walk_clip"));

        AnimGraphDocument.Transition toTrap = new AnimGraphDocument.Transition("idle", "trap_a");
        toTrap.conditions.add(new AnimGraphDocument.Condition("speed", AnimGraphDocument.Op.GT, 0.5f));
        sm.transitions.add(toTrap);
        sm.transitions.add(new AnimGraphDocument.Transition("idle", "dead_end"));
        // Fehler 4: Zyklus trap_a <-> trap_b ohne Ausgang
        sm.transitions.add(new AnimGraphDocument.Transition("trap_a", "trap_b"));
        sm.transitions.add(new AnimGraphDocument.Transition("trap_b", "trap_a"));

        doc.output = "loco";

        AnimGraphLinter.Report report = new AnimGraphLinter().lint(doc);
        assertFalse(report.isClean());
        assertTrue(report.hasIssue(AnimGraphLinter.IssueKind.UNREACHABLE_NODE));
        assertTrue(report.hasIssue(AnimGraphLinter.IssueKind.UNREACHABLE_STATE));
        assertTrue(report.hasIssue(AnimGraphLinter.IssueKind.MISSING_TRANSITION));
        assertTrue(report.hasIssue(AnimGraphLinter.IssueKind.CYCLE_WITHOUT_EXIT));
        assertTrue(report.hasIssue(AnimGraphLinter.IssueKind.UNUSED_PARAMETER));
        assertEquals(1, report.count(AnimGraphLinter.IssueKind.UNREACHABLE_NODE));
        assertEquals(1, report.count(AnimGraphLinter.IssueKind.UNUSED_PARAMETER));
        assertEquals(1, report.count(AnimGraphLinter.IssueKind.CYCLE_WITHOUT_EXIT));
    }

    @Test
    void cleanGraphReportsNoIssues() {
        AnimGraphDocument doc = new AnimGraphDocument();
        doc.parameter("speed", 0f);
        doc.addClip("idle_clip", "idle", 1f, true, 0, 0);
        doc.addClip("walk_clip", "walk", 1f, true, 100, 0);
        AnimGraphDocument.Node sm = doc.addStateMachine("loco", 0.2f, 50, 100);
        sm.defaultState = "idle";
        sm.states.add(new AnimGraphDocument.State("idle", "idle_clip"));
        sm.states.add(new AnimGraphDocument.State("walk", "walk_clip"));
        AnimGraphDocument.Transition t1 = new AnimGraphDocument.Transition("idle", "walk");
        t1.conditions.add(new AnimGraphDocument.Condition("speed", AnimGraphDocument.Op.GT, 0.1f));
        AnimGraphDocument.Transition t2 = new AnimGraphDocument.Transition("walk", "idle");
        t2.conditions.add(new AnimGraphDocument.Condition("speed", AnimGraphDocument.Op.LE, 0.1f));
        sm.transitions.add(t1);
        sm.transitions.add(t2);
        doc.output = "loco";

        assertTrue(new AnimGraphLinter().lint(doc).isClean());
    }
}
