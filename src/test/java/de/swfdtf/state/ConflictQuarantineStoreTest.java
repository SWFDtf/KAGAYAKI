package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ConflictQuarantineStore} ({@code #2239}).
 */
class ConflictQuarantineStoreTest {

    private static final String RULES = """
            @MergePolicy(PROMPT_USER)
            default route = "neutral"
            @MergePolicy(MAX)
            default affinitaet_max = 0
            """;

    private static Map<String, Object> state(String route, String chapter, int affinity) {
        Map<String, Object> s = new TreeMap<>();
        s.put("route", route);
        s.put("chapter", chapter);
        s.put("affinitaet_max", affinity);
        return s;
    }

    private static FieldMergePolicyRegistry registry() {
        FieldMergePolicyRegistry registry = new FieldMergePolicyRegistry();
        registry.registerFromVJava(RULES);
        return registry;
    }

    /**
     * Akzeptanz {@code #2239}: Keiner der beiden konkurrierenden Spielstände wird still verworfen; der Nutzer sieht
     * beide Varianten mit Timestamp und Kapitelnamen – auch nach seiner Entscheidung bleibt der andere Ast erhalten
     * und überlebt die Timeline-GC.
     */
    @Test
    void promptUserConflictQuarantinesBothVariantsWithTimestampAndChapter() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        ContentHash base = dag.commitState(state("neutral", "Kapitel 2: Das Schloss", 10), List.of(),
                TimelineNode.ChoiceEdge.none("kapitel_2")).id();
        Map<String, Object> handyState = state("schnee", "Kapitel 3: Der Wald", 40);
        Map<String, Object> pcState = state("jaeger", "Kapitel 3: Die Jagd", 25);
        ContentHash handyHead = dag.commitState(handyState, List.of(base),
                new TimelineNode.ChoiceEdge("route", 0, "schnee")).id();
        ContentHash pcHead = dag.commitState(pcState, List.of(base),
                new TimelineNode.ChoiceEdge("route", 1, "jaeger")).id();
        int nodesBefore = dag.nodeCount();

        Instant handyTime = Instant.parse("2026-12-01T08:15:00Z");
        Instant pcTime = Instant.parse("2026-12-01T09:40:00Z");
        ConflictQuarantineStore.SaveVariant handy = new ConflictQuarantineStore.SaveVariant("handy", handyHead,
                VectorClock.empty().increment("handy"), handyTime, "Kapitel 3: Der Wald");
        ConflictQuarantineStore.SaveVariant pc = new ConflictQuarantineStore.SaveVariant("pc", pcHead,
                VectorClock.empty().increment("pc"), pcTime, "Kapitel 3: Die Jagd");

        ConflictQuarantineStore store = new ConflictQuarantineStore(dag, registry());
        ConflictQuarantineStore.Outcome outcome = store.mergeOrQuarantine(pc, handy);

        assertTrue(outcome.quarantined());
        assertTrue(outcome.head().isEmpty(), "kein automatischer Merge-Kopf");
        assertEquals(nodesBefore, dag.nodeCount(), "kein Merge-Knoten überschreibt die Varianten");
        assertEquals(1, store.pending().size());
        ConflictQuarantineStore.ConflictCase conflict = store.pending().get(0);
        assertEquals(List.of("route"), conflict.fields());
        assertEquals(base, conflict.base().orElseThrow());
        assertEquals(2, conflict.branches().size());

        ConflictQuarantineStore.ConflictBranch first = conflict.branches().get(0);
        ConflictQuarantineStore.ConflictBranch second = conflict.branches().get(1);
        assertEquals(handyTime, first.variant().savedAt());
        assertEquals("Kapitel 3: Der Wald", first.variant().chapterName());
        assertEquals(handyState, first.state());
        assertEquals(pcTime, second.variant().savedAt());
        assertEquals("Kapitel 3: Die Jagd", second.variant().chapterName());
        assertEquals(pcState, second.state());
        assertEquals("Kapitel 3: Der Wald · 2026-12-01T08:15:00Z · handy", first.label());
        assertTrue(second.label().contains("Kapitel 3: Die Jagd") && second.label().contains("2026-12-01T09:40"));

        // Erneuter Sync derselben Divergenz legt keinen zweiten Fall an.
        store.mergeOrQuarantine(handy, pc);
        assertEquals(1, store.all().size());

        // Nutzer wählt den PC-Stand; der Handy-Ast bleibt archiviert und GC-geschützt.
        ConflictQuarantineStore.ConflictBranch chosen = store.resolve(conflict.conflictId(), second.branchId());
        assertEquals(pcHead, chosen.variant().head());
        assertTrue(store.pending().isEmpty());
        assertEquals(2, store.all().get(0).branches().size());
        assertEquals(Set.of(handyHead, pcHead), store.pinnedNodes());
        TimelineGarbageCollector gc = new TimelineGarbageCollector();
        assertEquals(0, gc.collect(dag, store.pinnedNodes()).sweptNodes());
        assertEquals(handyState, dag.state(handyHead));
        assertEquals(pcState, dag.state(pcHead));
    }

    /** Ohne PROMPT_USER-Konflikt wird automatisch gemergt; Vorfahren werden vorgespult. */
    @Test
    void mergesAutomaticallyWithoutPromptConflicts() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        ContentHash base = dag.commitState(state("schnee", "K1", 10), List.of(),
                TimelineNode.ChoiceEdge.none("k1")).id();
        ContentHash a = dag.commitState(state("schnee", "K2", 30), List.of(base),
                TimelineNode.ChoiceEdge.none("a")).id();
        ContentHash b = dag.commitState(state("schnee", "K2", 20), List.of(base),
                TimelineNode.ChoiceEdge.none("b")).id();
        ConflictQuarantineStore store = new ConflictQuarantineStore(dag, registry());
        Instant t = Instant.parse("2026-12-01T10:00:00Z");
        ConflictQuarantineStore.Outcome outcome = store.mergeOrQuarantine(
                new ConflictQuarantineStore.SaveVariant("a", a, VectorClock.empty().increment("a"), t, "K2"),
                new ConflictQuarantineStore.SaveVariant("b", b, VectorClock.empty().increment("b"), t, "K2"));
        assertFalse(outcome.quarantined());
        assertEquals(30, dag.state(outcome.head().orElseThrow()).get("affinitaet_max"));
        assertTrue(store.pending().isEmpty());
        ConflictQuarantineStore.Outcome ff = store.mergeOrQuarantine(
                new ConflictQuarantineStore.SaveVariant("a", base, VectorClock.empty(), t, "K1"),
                new ConflictQuarantineStore.SaveVariant("b", b, VectorClock.empty(), t, "K2"));
        assertEquals(b, ff.head().orElseThrow());
    }
}
