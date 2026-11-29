package de.swfdtf.narrative;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4223}: Rollback des Beziehungsgraphen auf beliebige Save-Ticks ohne Rundungs- oder
 * Drift-Fehler.
 */
class RelationshipGraphTest {

    private static final CharacterId[] CAST = {
        CharacterId.of("schneewittchen"), CharacterId.of("koenigin"), CharacterId.of("jaeger"),
        CharacterId.of("zwerg_1"), CharacterId.of("zwerg_2"), CharacterId.of("prinz"),
    };
    private static final double[] AWKWARD = {0.1, 0.2, 1.0 / 3.0, -0.7, 2.675, 1e-7, -33.3333333, 0.30000000000000004};

    @Test
    void rollbackToAnySaveTickRestoresStateBitExactly() {
        RelationshipGraph graph = new RelationshipGraph();
        Random rnd = new Random(2026_11_29L);
        Map<Long, RelationshipGraph.Snapshot> saves = new HashMap<>();
        List<List<RelationDelta>> history = new ArrayList<>();
        List<Long> historyTicks = new ArrayList<>();

        for (long tick = 1; tick <= 20_000; tick++) {
            if (rnd.nextInt(3) != 0) {
                List<RelationDelta> batch = randomBatch(rnd);
                graph.apply(tick, batch);
                history.add(batch);
                historyTicks.add(tick);
            }
            if (rnd.nextInt(50) == 0) {
                graph.markSaveTick(tick);
                saves.put(tick, graph.snapshot());
            }
        }
        assertTrue(saves.size() > 300, "zu wenige Saves: " + saves.size());
        RelationshipGraph.Snapshot finalState = graph.snapshot();

        // Rückwärts auf zufällige Save-Ticks, dann wieder vorwärts: immer bitgenau identisch.
        List<Long> saveTicks = new ArrayList<>(graph.saveTicks());
        for (int round = 0; round < 40; round++) {
            long target = saveTicks.get(rnd.nextInt(saveTicks.size()));
            graph.rollbackToSave(target);
            assertEquals(saves.get(target), graph.snapshot(), "Save-Tick " + target);
            replay(graph, history, historyTicks, target, saves);
            assertEquals(finalState, graph.snapshot(), "Wiederholung nach Save-Tick " + target);
        }

        // Kompletter Rollback auf den ersten Save und auf vor allen Batches.
        long first = saveTicks.get(0);
        graph.rollbackToSave(first);
        assertEquals(saves.get(first), graph.snapshot());
        graph.rollbackTo(0);
        assertTrue(graph.snapshot().weights().isEmpty(), "Ausgangszustand muss exakt leer sein");
    }

    @Test
    void repeatedFractionalDeltasDoNotDrift() {
        RelationshipGraph graph = new RelationshipGraph();
        CharacterId a = CAST[0];
        CharacterId b = CAST[1];
        graph.markSaveTick(0);
        for (int i = 1; i <= 100_000; i++) {
            graph.apply(i, List.of(RelationDelta.ofPoints(a, b, RelationAxis.TRUST, 0.1),
                    RelationDelta.ofPoints(a, b, RelationAxis.TRUST, -0.1)));
        }
        assertEquals(0L, graph.value(a, b, RelationAxis.TRUST));
        for (int i = 100_001; i <= 100_010; i++) {
            graph.apply(i, List.of(RelationDelta.ofPoints(a, b, RelationAxis.AFFECTION, 0.1)));
        }
        assertEquals(1.0, graph.points(a, b, RelationAxis.AFFECTION));
        graph.rollbackToSave(0);
        assertTrue(graph.snapshot().weights().isEmpty());
    }

    @Test
    void transactionsAreAtomicAndClampedDeltasRollBackExactly() {
        RelationshipGraph graph = new RelationshipGraph();
        CharacterId a = CAST[0];
        CharacterId b = CAST[2];
        graph.apply(1, List.of(RelationDelta.ofPoints(a, b, RelationAxis.FEAR, 95)));
        graph.markSaveTick(1);
        RelationshipGraph.Snapshot saved = graph.snapshot();

        List<RelationDelta> broken = Arrays.asList(RelationDelta.ofPoints(a, b, RelationAxis.FEAR, 1), null);
        assertThrows(IllegalArgumentException.class, () -> graph.apply(2, broken));
        assertEquals(saved, graph.snapshot(), "fehlgeschlagene Transaktion darf nichts ändern");
        assertThrows(IllegalArgumentException.class,
                () -> graph.apply(0, List.of(RelationDelta.ofPoints(a, b, RelationAxis.FEAR, 1))));

        RelationshipGraph.Batch batch = graph.apply(2, List.of(RelationDelta.ofPoints(a, b, RelationAxis.FEAR, 50)));
        assertEquals(5 * RelationshipGraph.UNITS_PER_POINT, batch.applied().get(0).amount(), "begrenzt auf +100");
        assertEquals(RelationshipGraph.DEFAULT_MAX_UNITS, graph.value(a, b, RelationAxis.FEAR));
        graph.rollbackToSave(1);
        assertEquals(saved, graph.snapshot());
        assertEquals(95.0, graph.points(a, b, RelationAxis.FEAR));
        assertEquals(1, graph.outgoing(a).size());
    }

    /** Spielt alle Batches nach {@code from} erneut ab und markiert die späteren Save-Ticks wie im Original. */
    private static void replay(RelationshipGraph graph, List<List<RelationDelta>> history, List<Long> ticks,
                               long from, Map<Long, RelationshipGraph.Snapshot> saves) {
        rebuildSaves(graph, history, ticks, from, saves.keySet().stream().filter(s -> s > from).sorted().toList());
    }

    private static void rebuildSaves(RelationshipGraph graph, List<List<RelationDelta>> history, List<Long> ticks,
                                     long from, List<Long> missing) {
        graph.rollbackTo(from);
        int save = 0;
        for (int i = 0; i < history.size(); i++) {
            long tick = ticks.get(i);
            if (tick <= from) {
                continue;
            }
            while (save < missing.size() && missing.get(save) < tick) {
                graph.markSaveTick(missing.get(save++));
            }
            graph.apply(tick, history.get(i));
        }
        while (save < missing.size()) {
            graph.markSaveTick(missing.get(save++));
        }
    }

    private static List<RelationDelta> randomBatch(Random rnd) {
        int n = 1 + rnd.nextInt(5);
        List<RelationDelta> batch = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            CharacterId from = CAST[rnd.nextInt(CAST.length)];
            CharacterId to;
            do {
                to = CAST[rnd.nextInt(CAST.length)];
            } while (to.equals(from));
            RelationAxis axis = RelationAxis.values()[rnd.nextInt(4)];
            double points = rnd.nextBoolean() ? AWKWARD[rnd.nextInt(AWKWARD.length)] * (rnd.nextInt(9) - 4)
                    : rnd.nextGaussian() * 12.5;
            batch.add(RelationDelta.ofPoints(from, to, axis, points));
        }
        return batch;
    }
}
