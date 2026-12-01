package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link DesyncInspector} ({@code #5044}).
 */
class DesyncInspectorTest {

    /** Mutable Test-Entität. */
    static final class Entity {
        int id;
        float x;
        float y;
        int health = 100;

        Entity(int id) {
            this.id = id;
        }
    }

    /** Mutable Test-Welt. */
    static final class World {
        long tick;
        final List<Entity> entities = new ArrayList<>();
        final Map<String, Integer> score = new TreeMap<>();

        World() {
            for (int i = 0; i < 5; i++) {
                entities.add(new Entity(i));
            }
            score.put("alice", 0);
            score.put("bob", 0);
        }
    }

    /** Bewegt alle Entitäten. */
    static final class MovementSystem {
        static void update(World w, DesyncInspector.WriteLog log) {
            for (int i = 0; i < w.entities.size(); i++) {
                w.entities.get(i).x += 1.5f;
                log.record("MovementSystem", "entities[" + i + "].x", w.tick);
            }
        }
    }

    /** Verteilt Schaden an Entität 2. */
    static final class DamageSystem {
        static void update(World w, DesyncInspector.WriteLog log, int damage) {
            w.entities.get(2).health -= damage;
            log.record("DamageSystem", "entities[2].health", w.tick);
        }
    }

    /** Vergibt Punkte. */
    static final class ScoreSystem {
        static void update(World w, DesyncInspector.WriteLog log) {
            w.score.merge("alice", 1, Integer::sum);
            log.record("ScoreSystem", "score", w.tick);
        }
    }

    private static void simulate(World w, DesyncInspector.WriteLog log, int ticks, int damageAtTick7) {
        for (int t = 0; t < ticks; t++) {
            w.tick = t;
            MovementSystem.update(w, log);
            DamageSystem.update(w, log, t == 7 ? damageAtTick7 : 1);
            ScoreSystem.update(w, log);
        }
    }

    /**
     * Akzeptanz: Ein Test-Desync (Schaden in Tick 7 auf einem Peer abweichend) zeigt exakt das abweichende Feld
     * {@code entities[2].health} und den verantwortlichen Systemnamen {@code DamageSystem} samt Callstack.
     */
    @Test
    void testDesyncShowsExactFieldAndResponsibleSystem() {
        World local = new World();
        World remote = new World();
        DesyncInspector.WriteLog localLog = new DesyncInspector.WriteLog(true);
        DesyncInspector.WriteLog remoteLog = new DesyncInspector.WriteLog(true);
        simulate(local, localLog, 10, 1);
        simulate(remote, remoteLog, 10, 3);

        Optional<DesyncInspector.DesyncReport> report =
                DesyncInspector.inspect(local, localLog, remote, remoteLog);

        assertTrue(report.isPresent());
        DesyncInspector.DesyncReport r = report.get();
        assertEquals("entities[2].health", r.diff().path());
        assertEquals(90, r.diff().localValue());
        assertEquals(88, r.diff().remoteValue());
        assertEquals("DamageSystem", r.systemName());
        assertEquals("DamageSystem", r.remoteWriter().systemName());
        StackTraceElement writer = r.localWriter().callstack().get(0);
        assertEquals(DamageSystem.class.getName(), writer.getClassName());
        assertEquals("update", writer.getMethodName());
        assertEquals(9L, r.localWriter().tick());
        assertTrue(r.format().contains("DESYNC bei 'entities[2].health'"), r.format());
        assertTrue(r.format().contains("System=DamageSystem"));
    }

    @Test
    void identicalStatesHaveNoDiffAndPrefixWritesCoverChildren() {
        World a = new World();
        World b = new World();
        DesyncInspector.WriteLog la = new DesyncInspector.WriteLog(false);
        simulate(a, la, 5, 1);
        simulate(b, new DesyncInspector.WriteLog(false), 5, 1);
        assertFalse(DesyncInspector.inspect(a, la, b, null).isPresent());

        b.score.put("alice", 99);
        DesyncInspector.DesyncReport r = DesyncInspector.inspect(a, la, b, null).orElseThrow();
        assertEquals("score[alice]", r.diff().path());
        assertEquals("ScoreSystem", r.systemName());
        assertTrue(r.localWriter().callstack().isEmpty());
    }

    /** Record-Zustand für Pfad- und Gleitkommaregeln. */
    record Snapshot(String name, double[] values, List<Integer> ids) {
    }

    @Test
    void recordsArraysListsAndBitExactFloats() {
        Snapshot a = new Snapshot("s", new double[] {1.0, 0.0}, List.of(1, 2));
        assertFalse(DesyncInspector.firstDifference(a, new Snapshot("s", new double[] {1.0, 0.0}, List.of(1, 2)))
                .isPresent());
        DesyncInspector.FieldDiff neg = DesyncInspector.firstDifference(a,
                new Snapshot("s", new double[] {1.0, -0.0}, List.of(1, 2))).orElseThrow();
        assertEquals("values[1]", neg.path());
        assertEquals("ids.size", DesyncInspector.firstDifference(a,
                new Snapshot("s", new double[] {1.0, 0.0}, List.of(1))).orElseThrow().path());
        assertEquals("values.length", DesyncInspector.firstDifference(a,
                new Snapshot("s", new double[] {1.0}, List.of(1, 2))).orElseThrow().path());
        DesyncInspector.DesyncReport unknown = DesyncInspector.inspect(a, null,
                new Snapshot("t", new double[0], List.of()), null).orElseThrow();
        assertEquals("name", unknown.diff().path());
        assertEquals("<unbekannt>", unknown.systemName());
        assertNotNull(unknown.format());
    }
}
