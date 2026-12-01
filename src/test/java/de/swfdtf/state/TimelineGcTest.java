package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #2233}: {@link TimelineGarbageCollector} entfernt verworfene Auto-Abzweige und bewahrt alle
 * gepinnten Merkle-Subtrees.
 */
class TimelineGcTest {

    private static final TimelineNode.ChoiceEdge AUTO = TimelineNode.ChoiceEdge.none("auto");

    private static Map<String, Object> state(String route, int step) {
        Map<String, Object> s = new TreeMap<>();
        s.put("route", route);
        s.put("step", step);
        return s;
    }

    /**
     * {@code TimelineGcTest} entfernt 1.000 verworfene Auto-Abzweige und bewahrt 100 % der gepinnten
     * Merkle-Subtrees (Knoten, Payload-Bytes und dekodierte Zustände).
     */
    @Test
    void sweepsThousandDiscardedAutoBranchesAndKeepsAllPinnedSubtrees() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        TimelineGarbageCollector gc = new TimelineGarbageCollector();
        List<ContentHash> main = new ArrayList<>();
        TimelineNode root = dag.commitState(state("main", 0), List.of(), TimelineNode.ChoiceEdge.none("prolog"));
        main.add(root.id());
        for (int i = 1; i < 60; i++) {
            main.add(dag.commitState(state("main", i), List.of(main.get(i - 1)), AUTO).id());
        }
        gc.pin(main.get(0), TimelineGarbageCollector.PinKind.STORY_ANCHOR, "kapitel-1");
        gc.pin(main.get(30), TimelineGarbageCollector.PinKind.STORY_ANCHOR, "kapitel-2");
        gc.pin(main.get(59), TimelineGarbageCollector.PinKind.HEAD, "aktiv");
        // Drei Enden mit je 15 Knoten langen eigenen Ästen.
        for (int e = 0; e < 3; e++) {
            ContentHash prev = main.get(10 + e * 15);
            for (int k = 0; k < 15; k++) {
                prev = dag.commitState(state("ending-" + e, k), List.of(prev),
                        new TimelineNode.ChoiceEdge("route", e, "ende-" + e)).id();
            }
            gc.pin(prev, TimelineGarbageCollector.PinKind.ENDING, "ende-" + e);
        }
        // Benannte Saves und Bookmarks auf Seitenästen.
        for (int s = 0; s < 5; s++) {
            ContentHash prev = main.get(5 + s * 9);
            for (int k = 0; k < 4; k++) {
                prev = dag.commitState(state("save-" + s, k), List.of(prev), AUTO).id();
            }
            gc.pin(prev, s % 2 == 0 ? TimelineGarbageCollector.PinKind.NAMED_SAVE
                    : TimelineGarbageCollector.PinKind.BOOKMARK, "slot-" + s);
        }
        int pinnedNodeCount = dag.nodeCount();

        Map<ContentHash, byte[]> pinnedPayloads = new HashMap<>();
        Map<ContentHash, Map<String, Object>> pinnedStates = new HashMap<>();
        Set<ContentHash> pinnedSubtrees = new HashSet<>();
        for (TimelineGarbageCollector.Pin pin : gc.pins()) {
            pinnedSubtrees.addAll(dag.ancestors(pin.node()));
        }
        for (ContentHash id : pinnedSubtrees) {
            TimelineNode node = dag.node(id).orElseThrow();
            pinnedPayloads.put(id, dag.payload(node.payloadHash()).orElseThrow());
            pinnedStates.put(id, dag.state(id));
        }
        assertEquals(pinnedNodeCount, pinnedSubtrees.size());

        // 1.000 verworfene Auto-Abzweige: 200 Äste à 5 Knoten; jeder fünfte Knoten teilt seinen Payload mit
        // einem gepinnten Knoten (Deduplizierung darf beim Sweep nichts Gepinntes löschen).
        Set<ContentHash> discarded = new HashSet<>();
        for (int b = 0; b < 200; b++) {
            ContentHash prev = main.get(b % main.size());
            for (int k = 0; k < 5; k++) {
                Map<String, Object> s = k == 4 ? state("main", (b + 7) % 60) : state("auto-" + b, k);
                prev = dag.commitState(s, List.of(prev), new TimelineNode.ChoiceEdge("auto", k, "a" + b)).id();
                discarded.add(prev);
            }
        }
        assertEquals(1_000, discarded.size());
        assertEquals(pinnedNodeCount + 1_000, dag.nodeCount());

        TimelineGarbageCollector.GcReport report = gc.collect(dag);

        assertEquals(1_000, report.sweptNodes());
        assertEquals(discarded, report.swept());
        assertEquals(800, report.sweptPayloads());
        assertEquals(pinnedNodeCount, dag.nodeCount());
        for (ContentHash id : discarded) {
            assertTrue(dag.node(id).isEmpty());
        }
        int preserved = 0;
        for (ContentHash id : pinnedSubtrees) {
            TimelineNode node = dag.node(id).orElseThrow();
            byte[] payload = dag.payload(node.payloadHash()).orElseThrow();
            assertArrayEquals(pinnedPayloads.get(id), payload);
            assertEquals(node.payloadHash(), ContentHash.of(payload));
            assertEquals(pinnedStates.get(id), dag.state(id));
            preserved++;
        }
        assertEquals(pinnedSubtrees.size(), preserved, "100 % der gepinnten Subtrees erhalten");
        assertTrue(dag.verify());
        for (TimelineGarbageCollector.Pin pin : gc.pins()) {
            assertEquals(dag.ancestors(pin.node()).size(), dag.ancestors(pin.node()).stream()
                    .filter(pinnedSubtrees::contains).count());
        }
    }

    /** Unpin gibt einen Ast frei; Zusatzwurzeln schützen; ein Pin auf einen fehlenden Knoten bricht ab. */
    @Test
    void unpinExtraRootsAndUnknownPins() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        TimelineGarbageCollector gc = new TimelineGarbageCollector();
        ContentHash root = dag.commitState(state("r", 0), List.of(), AUTO).id();
        ContentHash a = dag.commitState(state("a", 1), List.of(root), AUTO).id();
        ContentHash b = dag.commitState(state("b", 1), List.of(root), AUTO).id();
        gc.pin(a, TimelineGarbageCollector.PinKind.BOOKMARK, "x");
        assertEquals(0, gc.collect(dag, List.of(b)).sweptNodes());
        assertTrue(gc.unpin(TimelineGarbageCollector.PinKind.BOOKMARK, "x"));
        gc.pin(b, TimelineGarbageCollector.PinKind.HEAD, "aktiv");
        TimelineGarbageCollector.GcReport report = gc.collect(dag);
        assertEquals(Set.of(a), report.swept());
        assertFalse(dag.node(a).isPresent());
        gc.pin(a, TimelineGarbageCollector.PinKind.BOOKMARK, "weg");
        assertThrows(IllegalStateException.class, () -> gc.collect(dag));
    }
}
