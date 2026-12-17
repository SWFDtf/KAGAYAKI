package de.swfdtf.gameplay;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft Abhängigkeiten, Rang-Limits und Respec des Talentbaums ({@code #4049}). */
class TalentTreeTest {

    private StatContainer stats;
    private TalentTree tree;

    @BeforeEach
    void setUp() {
        stats = new StatContainer();
        stats.defineBase("crit", 0.0);
        stats.defineBase("attack", 10.0);
        tree = new TalentTree(stats, 100);
        tree.add(new TalentTree.Node("a", 5, 1, TalentTree.Requirement.ALL, List.of(), "crit", 1.0));
        tree.add(new TalentTree.Node("b", 5, 2, TalentTree.Requirement.ALL,
                List.of(new TalentTree.Prerequisite("a", 2)), "crit", 2.0));
        tree.add(new TalentTree.Node("c", 5, 3, TalentTree.Requirement.ALL,
                List.of(new TalentTree.Prerequisite("b", 3)), "attack", 5.0));
        tree.add(new TalentTree.Node("d", 1, 1, TalentTree.Requirement.ANY,
                List.of(new TalentTree.Prerequisite("a", 5), new TalentTree.Prerequisite("b", 1)), "crit", 0.5));
    }

    @Test
    void tierThreeTalentRequiresPredecessorRanks() {
        assertFalse(tree.canInvest("c"));
        assertFalse(tree.invest("c"));
        tree.invest("a");
        tree.invest("a");
        assertTrue(tree.invest("b"));
        assertTrue(tree.invest("b"));
        assertFalse(tree.invest("c"));
        assertTrue(tree.invest("b"));
        assertTrue(tree.invest("c"));
        assertEquals(1, tree.rank("c"));
    }

    @Test
    void rankLimitIsEnforced() {
        for (int i = 0; i < 5; i++) {
            assertTrue(tree.invest("a"));
        }
        assertFalse(tree.invest("a"));
        assertEquals(5, tree.rank("a"));
    }

    @Test
    void anyRequirementAcceptsSingleSatisfiedPrerequisite() {
        tree.invest("a");
        tree.invest("a");
        assertFalse(tree.canInvest("d"));
        tree.invest("b");
        assertTrue(tree.canInvest("d"));
    }

    @Test
    void respecRefundsExactlyInvestedPointsAndClearsModifiers() {
        tree.invest("a");
        tree.invest("a");
        tree.invest("b");
        tree.invest("b");
        tree.invest("b");
        tree.invest("c");
        assertEquals(8.0, stats.get("crit"), 1e-9);
        assertEquals(15.0, stats.get("attack"), 1e-9);
        assertEquals(11, tree.spentPoints());
        assertEquals(89, tree.availablePoints());

        assertEquals(11, tree.respec());

        assertEquals(100, tree.availablePoints());
        assertEquals(0, tree.spentPoints());
        assertEquals(0.0, stats.get("crit"), 1e-9);
        assertEquals(10.0, stats.get("attack"), 1e-9);
        assertEquals(0, tree.rank("c"));
    }
}
