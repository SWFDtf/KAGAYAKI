package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4026}: Zyklenerkennung beim Laden und drei Quest-Enden inklusive Save/Load der aktiven Phase. */
class QuestGraphTest {

    static final String RESCUE = """
            # Rettung der Prinzessin
            quest rescue
            start intro Die Prinzessin ist verschwunden
            objective find_map Karte finden
            objective ask_guard Wache befragen
            objective sneak_in Ins Schloss schleichen
            objective storm_gate Tor stürmen
            ending good Gerettet
            ending neutral Entkommen, aber allein
            ending bad Gefangen
            intro -> ask_guard when guard_trust >= 2
            intro -> find_map
            find_map -> sneak_in when has_map && !alarm
            find_map -> storm_gate
            ask_guard -> sneak_in
            sneak_in -> good when stealth >= 5
            sneak_in -> neutral
            storm_gate -> bad when army < 10
            storm_gate -> neutral
            """;

    private static byte[] save(StateStore store) {
        return new KStateV2Codec().encode(new TreeMap<>(store.snapshotMap()));
    }

    private static StateStore load(byte[] bytes) {
        RevertableStateStore restored = new RevertableStateStore();
        restored.restoreMap(new KStateV2Codec().decode(bytes).values());
        return restored;
    }

    @Test
    void validatorRejectsCyclesAtLoadTime() {
        String cyclic = """
                quest loop
                start a
                objective b
                objective c
                ending d
                a -> b
                b -> c when x
                c -> b
                c -> d
                """;
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> QuestGraph.parse(cyclic));
        assertTrue(ex.getMessage().contains("b -> c -> b"), ex.getMessage());

        assertThrows(IllegalStateException.class, () -> QuestGraph.builder("self")
                .node("s", QuestGraph.NodeKind.START, "")
                .node("o", QuestGraph.NodeKind.OBJECTIVE, "")
                .node("e", QuestGraph.NodeKind.ENDING, "")
                .edge("s", "o", null).edge("o", "o", null).edge("o", "e", null).build());
        assertThrows(IllegalArgumentException.class, () -> QuestGraph.parse("quest q\nstart a\na -> b\n"));
        assertThrows(IllegalArgumentException.class, () -> QuestGraph.parse(
                "quest q\nstart a\nobjective lost\nending e\na -> e\n"), "unerreichbarer Knoten");
        assertThrows(IllegalArgumentException.class, () -> QuestGraph.parse(
                "quest q\nstart a\nending e\na -> e when x >= abc\n"));
        assertEquals(8, QuestGraph.parse(RESCUE).nodes().size());
    }

    @Test
    void threeAlternativeEndingsWithSaveLoadRestoringTheActivePhase() {
        QuestGraph graph = QuestGraph.parse(RESCUE);

        // Ende 1 „good“: Wache vertraut → ask_guard → sneak_in → good (Save/Load mitten in ask_guard).
        StateStore store = new RevertableStateStore();
        store.set("guard_trust", 3);
        QuestTracker quest = new QuestTracker(graph, store);
        assertEquals(QuestTracker.Status.INACTIVE, quest.status());
        assertEquals("ask_guard", quest.start());
        store = load(save(store));
        quest = new QuestTracker(graph, store);
        assertEquals(QuestTracker.Status.ACTIVE, quest.status());
        assertEquals("ask_guard", quest.activePhase(), "aktive Phase nach Load wiederhergestellt");
        assertEquals("sneak_in", quest.completeObjective("ask_guard"));
        store.set("stealth", 7);
        assertEquals("good", quest.completeObjective("sneak_in"));
        assertEquals(QuestTracker.Status.COMPLETED, quest.status());
        assertEquals("good", quest.ending());
        assertEquals(List.of("intro", "ask_guard", "sneak_in", "good"), quest.path());

        // Ende 2 „neutral“: Karte, Alarm → storm_gate, große Armee → neutral (Save/Load in storm_gate).
        store = new RevertableStateStore();
        quest = new QuestTracker(graph, store);
        assertEquals("find_map", quest.start());
        store.set("has_map", true);
        store.set("alarm", true);
        assertEquals("storm_gate", quest.completeObjective("find_map"));
        store.set("army", 25);
        store = load(save(store));
        quest = new QuestTracker(graph, store);
        assertEquals("storm_gate", quest.activePhase());
        assertTrue(quest.isDone("find_map"));
        assertEquals("neutral", quest.completeObjective("storm_gate"));
        assertEquals(List.of("intro", "find_map", "storm_gate", "neutral"), quest.path());

        // Ende 3 „bad“: kleine Armee; Save vor dem Abschluss, Load in einen frischen Store.
        store = new RevertableStateStore();
        quest = new QuestTracker(graph, store);
        quest.start();
        quest.completeObjective("find_map");
        store.set("army", 4);
        byte[] saved = save(store);
        assertEquals("bad", quest.completeObjective("storm_gate"));
        StateStore reloaded = load(saved);
        QuestTracker again = new QuestTracker(graph, reloaded);
        assertEquals("storm_gate", again.activePhase(), "Spielstand vor dem Ende");
        assertNull(again.ending());
        assertEquals("bad", again.completeObjective("storm_gate"));
        assertEquals(QuestTracker.Status.COMPLETED, again.status());
    }

    @Test
    void questStateFollowsRollbackAndLegacySavesAreUnaffected() {
        QuestGraph graph = QuestGraph.parse(RESCUE);
        RevertableStateStore store = new RevertableStateStore();
        store.set("legacy_flag", true);
        QuestTracker quest = new QuestTracker(graph, store);
        assertEquals(QuestTracker.Status.INACTIVE, quest.status(), "Alt-Spielstand ohne quest.*-Schlüssel");
        quest.start();
        store.recordCheckpoint("vor Karte");
        quest.completeObjective("find_map");
        assertEquals("storm_gate", quest.activePhase());
        store.recordCheckpoint("nach Karte");
        assertTrue(store.rollback());
        assertEquals("find_map", quest.activePhase(), "Rollback setzt auch die Quest-Phase zurück");

        Map<String, Object> snapshot = store.snapshotMap();
        assertEquals(Boolean.TRUE, snapshot.get("legacy_flag"));
        assertEquals("find_map", snapshot.get("quest.rescue.phase"));
        store.set("quest.rescue.phase", "unknown_node");
        assertThrows(IllegalStateException.class, quest::activePhase);
    }
}
