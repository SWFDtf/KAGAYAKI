package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den deterministischen Drei-Wege-Merge über LCA und Vektoruhren ({@code #2225}).
 */
class ThreeWayMergeEngineTest {

    /**
     * Akzeptanz {@code #2225}: disjunkte Branch-Fortschritte zweier Geräte werden ohne Datenverlust
     * zusammengeführt; das Ergebnis ist unabhängig davon, welches Gerät merged.
     */
    @Test
    void mergesDisjointBranchProgressWithoutDataLoss() {
        MerkleTimelineDag pc = new MerkleTimelineDag();
        Map<String, Object> base = new TreeMap<>(Map.of("chapter", 3, "gold", 100, "flag.intro", true));
        TimelineNode root = pc.commitState(base, List.of(), TimelineNode.ChoiceEdge.none("sync"));
        MerkleTimelineDag deck = new MerkleTimelineDag();
        deck.importFrom(pc);

        Map<String, Object> pcState = new TreeMap<>(base);
        pcState.put("flag.forest_done", true);
        pcState.put("gold", 140);
        TimelineNode pcHead = pc.commitState(pcState, List.of(root.id()), new TimelineNode.ChoiceEdge("c1", 0, "Wald"));
        VectorClock pcClock = VectorClock.empty().increment("pc");

        Map<String, Object> deckState = new TreeMap<>(base);
        deckState.put("flag.river_done", true);
        deckState.put("chapter", 4);
        TimelineNode deckHead = deck.commitState(deckState, List.of(root.id()),
                new TimelineNode.ChoiceEdge("c1", 1, "Fluss"));
        VectorClock deckClock = VectorClock.empty().increment("deck");

        ThreeWayMergeEngine engine = new ThreeWayMergeEngine();
        pc.importFrom(deck);
        ThreeWayMergeEngine.MergeResult onPc = engine.merge(pc, pcHead.id(), pcClock, deckHead.id(), deckClock, "pc");
        deck.importFrom(pc);
        ThreeWayMergeEngine.MergeResult onDeck = engine.merge(deck, deckHead.id(), deckClock, pcHead.id(), pcClock,
                "pc");

        Map<String, Object> expected = new TreeMap<>(Map.of("chapter", 4, "gold", 140, "flag.intro", true,
                "flag.forest_done", true, "flag.river_done", true));
        assertEquals(expected, onPc.state());
        assertTrue(onPc.conflicts().isEmpty());
        assertEquals(root.id(), onPc.base().orElseThrow());
        assertEquals(onPc.head(), onDeck.head(), "symmetrischer, deterministischer Merge-Knoten");
        assertEquals(VectorClock.Order.AFTER, onPc.clock().compare(pcClock.merge(deckClock)));
        assertEquals(List.of(pcHead.id(), deckHead.id()).stream().sorted().toList(),
                pc.node(onPc.head()).orElseThrow().parents());

        ThreeWayMergeEngine.MergeResult fastForward = engine.merge(pc, root.id(), VectorClock.empty(), onPc.head(),
                onPc.clock(), "pc");
        assertEquals(onPc.head(), fastForward.head());
    }

    @Test
    void resolvesConflictsByVectorClockOrDeterministicCombination() {
        ThreeWayMergeEngine engine = new ThreeWayMergeEngine();
        Map<String, Object> base = Map.of("gold", 10, "name", "a", "seen", false);
        Map<String, Object> local = Map.of("gold", 30, "name", "b", "seen", true);
        Map<String, Object> remote = Map.of("gold", 20, "name", "c", "seen", false);
        VectorClock older = VectorClock.of(Map.of("pc", 1L));
        VectorClock newer = VectorClock.of(Map.of("pc", 1L, "deck", 1L));

        ThreeWayMergeEngine.FieldMerge remoteWins = engine.mergeFields(base, local, remote, older, newer);
        assertEquals(20, remoteWins.state().get("gold"));
        assertEquals("c", remoteWins.state().get("name"));
        assertEquals(true, remoteWins.state().get("seen"), "nur lokal geändert -> lokal");
        assertEquals(ThreeWayMergeEngine.Resolution.CLOCK_REMOTE, remoteWins.conflicts().get(0).resolution());

        VectorClock a = VectorClock.of(Map.of("pc", 2L));
        VectorClock b = VectorClock.of(Map.of("deck", 2L));
        ThreeWayMergeEngine.FieldMerge combined = engine.mergeFields(base, local, remote, a, b);
        ThreeWayMergeEngine.FieldMerge mirrored = engine.mergeFields(base, remote, local, b, a);
        assertEquals(30, combined.state().get("gold"), "numerisches Maximum");
        assertEquals("c", combined.state().get("name"));
        assertEquals(combined.state(), mirrored.state(), "symmetrisch");
        assertEquals(VectorClock.Order.CONCURRENT, a.compare(b));
    }

    /** Akzeptanz {@code #2225}: {@code PersistentAccess}-Flags zweier Geräte werden verlustfrei vereinigt. */
    @Test
    void mergesPersistentAccessFlagsOfTwoDevices() {
        SimplePersistentAccess base = new SimplePersistentAccess();
        base.set("clears", 1);
        base.unlockCg("cg.prolog");
        SimplePersistentAccess pc = new SimplePersistentAccess();
        pc.set("clears", 2);
        pc.set("pc.only", "x");
        pc.unlockCg("cg.prolog");
        pc.unlockCg("cg.forest");
        pc.unlockEnding("end.good");
        pc.markLineRead("line.1");
        SimplePersistentAccess deck = new SimplePersistentAccess();
        deck.set("clears", 1);
        deck.set("deck.only", true);
        deck.unlockCg("cg.prolog");
        deck.unlockTrack("bgm.river");
        deck.unlockAchievement("ach.swim");
        deck.markLineRead("line.2");

        SimplePersistentAccess target = new SimplePersistentAccess();
        List<ThreeWayMergeEngine.FieldDecision> conflicts = new ThreeWayMergeEngine().mergePersistent(base, pc, deck,
                VectorClock.empty().increment("pc"), VectorClock.empty().increment("deck"), target);

        assertTrue(conflicts.isEmpty());
        assertEquals(2, target.get("clears"));
        assertEquals("x", target.get("pc.only"));
        assertEquals(true, target.get("deck.only"));
        assertEquals(Set.of("cg.prolog", "cg.forest"), target.getUnlockedCgs());
        assertEquals(Set.of("bgm.river"), target.getUnlockedTracks());
        assertEquals(Set.of("end.good"), target.getUnlockedEndings());
        assertEquals(Set.of("ach.swim"), target.getUnlockedAchievements());
        assertEquals(Set.of("line.1", "line.2"), target.getReadLines());
    }
}
