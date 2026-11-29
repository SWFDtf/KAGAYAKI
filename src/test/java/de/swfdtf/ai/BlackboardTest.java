package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Typisierte Blackboard-Registry ({@code #4423}).
 */
class BlackboardTest {

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void roundTripVerifiesTypeSafetyAndScopeInheritance() {
        BlackboardRegistry registry = new BlackboardRegistry();
        BlackboardKey<Integer> health = registry.define("health", Integer.class, BlackboardScope.ENTITY, 100);
        BlackboardKey<String> order = registry.define("order", String.class, BlackboardScope.SQUAD);
        BlackboardKey<Double> morale = registry.define("morale", Double.class, BlackboardScope.FACTION, 0.5);
        BlackboardKey<Long> time = registry.define("time", Long.class, BlackboardScope.GLOBAL);

        Blackboard global = new Blackboard(registry, BlackboardScope.GLOBAL, null);
        Blackboard faction = new Blackboard(registry, BlackboardScope.FACTION, global);
        Blackboard squadA = new Blackboard(registry, BlackboardScope.SQUAD, faction);
        Blackboard squadB = new Blackboard(registry, BlackboardScope.SQUAD, faction);
        Blackboard e1 = new Blackboard(registry, BlackboardScope.ENTITY, squadA);
        Blackboard e2 = new Blackboard(registry, BlackboardScope.ENTITY, squadA);
        Blackboard e3 = new Blackboard(registry, BlackboardScope.ENTITY, squadB);

        assertEquals(100, e1.get(health), "Vorgabewert");
        e1.set(health, 42);
        assertEquals(42, e1.get(health));
        assertEquals(100, e2.get(health), "Entity-Werte sind getrennt");

        e1.set(order, "flank");
        assertEquals("flank", e2.get(order), "Trupp-Wert für alle Mitglieder sichtbar");
        assertEquals("flank", squadA.get(order));
        assertNull(e3.get(order), "anderer Trupp unberührt");

        e3.set(morale, 0.9);
        assertEquals(0.9, e1.get(morale), "Fraktionswert über beide Trupps vererbt");
        global.set(time, 1234L);
        assertEquals(1234L, e3.get(time));
        assertTrue(e2.contains(time));

        assertThrows(IllegalStateException.class, () -> squadA.get(health), "Entity-Key im Trupp-Scope fehlt");
        BlackboardKey raw = health;
        assertThrows(ClassCastException.class, () -> e1.set(raw, "kein int"), "Typschutz gegen Raw-Types");
        assertEquals(42, e1.get(health), "Wert nach abgewiesenem Schreiben unverändert");
        assertThrows(IllegalStateException.class,
                () -> registry.define("late", Integer.class, BlackboardScope.ENTITY), "Registry versiegelt");
        assertThrows(IllegalArgumentException.class,
                () -> new Blackboard(registry, BlackboardScope.FACTION, squadA), "Eltern-Scope muss allgemeiner sein");
        assertSame(health, registry.find("health"));
        e1.remove(health);
        assertEquals(100, e1.get(health));
    }

    @Test
    void changeListenersFireOnlyForMaskedKeysAndDirtyBitsAreConsumable() {
        BlackboardRegistry registry = new BlackboardRegistry();
        List<BlackboardKey<Integer>> keys = new ArrayList<>();
        for (int i = 0; i < 130; i++) {
            keys.add(registry.define("k" + i, Integer.class, BlackboardScope.SQUAD));
        }
        Blackboard squad = new Blackboard(registry, BlackboardScope.SQUAD, null);
        Blackboard entity = new Blackboard(registry, BlackboardScope.ENTITY, squad);
        List<String> events = new ArrayList<>();
        squad.addListener((b, k) -> events.add(k.name()), keys.get(3), keys.get(70), keys.get(129));
        entity.set(keys.get(3), 1);
        entity.set(keys.get(4), 1);
        entity.set(keys.get(70), 7);
        entity.set(keys.get(70), 7);
        entity.set(keys.get(129), 9);
        assertEquals(List.of("k3", "k70", "k129"), events, "nur maskierte Keys, keine Meldung ohne Änderung");
        assertTrue(entity.consumeChanged(keys.get(4)));
        assertFalse(entity.consumeChanged(keys.get(4)));
        assertFalse(entity.consumeChanged(keys.get(5)));
        long[] mask = squad.dirtyMask();
        assertEquals(3, mask.length);
        assertEquals(1L << 3, mask[0]);
    }

    @Test
    void readsAndWritesAreConstantTimeBelowFifteenNanoseconds() {
        double small = Double.MAX_VALUE;
        double large = Double.MAX_VALUE;
        for (int attempt = 0; attempt < 5 && (small >= 15.0 || large >= 15.0); attempt++) {
            small = Math.min(small, measure(8));
            large = Math.min(large, measure(4_096));
        }
        System.out.println("Blackboard: " + small + " ns (8 Keys), " + large + " ns (4096 Keys) pro Read/Write");
        assertTrue(small < 15.0, "8 Keys: " + small + " ns");
        assertTrue(large < 15.0, "4096 Keys: " + large + " ns");
    }

    private static double measure(int keyCount) {
        BlackboardRegistry registry = new BlackboardRegistry();
        List<BlackboardKey<Integer>> keys = new ArrayList<>();
        BlackboardScope[] scopes = BlackboardScope.values();
        for (int i = 0; i < keyCount; i++) {
            keys.add(registry.define("k" + i, Integer.class, scopes[i % scopes.length]));
        }
        Blackboard global = new Blackboard(registry, BlackboardScope.GLOBAL, null);
        Blackboard faction = new Blackboard(registry, BlackboardScope.FACTION, global);
        Blackboard squad = new Blackboard(registry, BlackboardScope.SQUAD, faction);
        Blackboard entity = new Blackboard(registry, BlackboardScope.ENTITY, squad);
        @SuppressWarnings("unchecked")
        BlackboardKey<Integer>[] used = new BlackboardKey[64];
        for (int i = 0; i < used.length; i++) {
            used[i] = keys.get((i * 2_654_435) % keyCount);
            entity.set(used[i], i);
        }
        Integer[] values = new Integer[64];
        for (int i = 0; i < values.length; i++) {
            values[i] = i;
        }
        int ops = 2_000_000;
        long best = Long.MAX_VALUE;
        long sink = 0;
        for (int round = 0; round < 15; round++) {
            long t0 = System.nanoTime();
            for (int i = 0; i < ops / 2; i++) {
                BlackboardKey<Integer> k = used[i & 63];
                sink += entity.get(k);
                entity.set(k, values[(i + round) & 63]);
            }
            best = Math.min(best, System.nanoTime() - t0);
        }
        assertTrue(sink != Long.MIN_VALUE);
        return (double) best / ops;
    }
}
