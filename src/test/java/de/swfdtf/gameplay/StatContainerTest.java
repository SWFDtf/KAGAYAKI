package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4022}: Auswertungsreihenfolge, Cache-Invalidierung, Zyklenerkennung. */
class StatContainerTest {

    @Test
    void layersAreEvaluatedInFixedOrderIndependentOfInsertionOrder() {
        StatContainer a = new StatContainer();
        a.defineBase("str", 10);
        a.addModifier("str", new StatModifier("ring", ModifierLayer.MULTIPLICATIVE_PERCENT, 0.5));
        a.addModifier("str", new StatModifier("buff", ModifierLayer.ADDITIVE_PERCENT, 0.2));
        a.addModifier("str", new StatModifier("sword", ModifierLayer.FLAT, 5));
        a.addModifier("str", new StatModifier("aura", ModifierLayer.ADDITIVE_PERCENT, 0.3));
        a.addModifier("str", new StatModifier("amulet", ModifierLayer.MULTIPLICATIVE_PERCENT, 1.0));
        // (10 + 5) · (1 + 0,2 + 0,3) · 1,5 · 2,0 = 67,5
        assertEquals(67.5, a.get("str"), 1e-12);

        StatContainer b = new StatContainer();
        b.defineBase("str", 10);
        b.addModifier("str", new StatModifier("sword", ModifierLayer.FLAT, 5));
        b.addModifier("str", new StatModifier("amulet", ModifierLayer.MULTIPLICATIVE_PERCENT, 1.0));
        b.addModifier("str", new StatModifier("aura", ModifierLayer.ADDITIVE_PERCENT, 0.3));
        b.addModifier("str", new StatModifier("ring", ModifierLayer.MULTIPLICATIVE_PERCENT, 0.5));
        b.addModifier("str", new StatModifier("buff", ModifierLayer.ADDITIVE_PERCENT, 0.2));
        assertEquals(a.get("str"), b.get("str"), 1e-12);

        StatModifier override = new StatModifier("curse", ModifierLayer.OVERRIDE, 1);
        a.addModifier("str", override);
        assertEquals(1.0, a.get("str"));
        a.addModifier("str", new StatModifier("blessing", ModifierLayer.OVERRIDE, 99));
        assertEquals(99.0, a.get("str"), "zuletzt hinzugefügter Override gewinnt");
        a.removeModifiersFrom("blessing");
        a.removeModifier("str", override);
        assertEquals(67.5, a.get("str"), 1e-12);
    }

    @Test
    void derivedStatsAreCachedAndInvalidatedTransitivelyOnAddAndRemove() {
        StatContainer stats = new StatContainer();
        stats.defineBase("str", 10);
        stats.defineBase("level", 3);
        stats.defineDerived("attack", List.of("str", "level"), in -> in[0] * 2 + in[1]);
        stats.defineDerived("dps", List.of("attack"), in -> in[0] * 1.5);
        stats.defineBase("luck", 7);

        assertEquals(34.5, stats.get("dps"), 1e-12);
        long evals = stats.evaluationCount();
        assertEquals(34.5, stats.get("dps"), 1e-12);
        assertEquals(23.0, stats.get("attack"), 1e-12);
        assertEquals(evals, stats.evaluationCount(), "Cache-Treffer dürfen nicht neu berechnen");

        StatModifier potion = new StatModifier("potion", ModifierLayer.FLAT, 5);
        stats.addModifier("str", potion);
        assertTrue(stats.isDirty("str"));
        assertTrue(stats.isDirty("attack"));
        assertTrue(stats.isDirty("dps"));
        assertFalse(stats.isDirty("level"), "nicht abhängige Stats bleiben gültig");
        assertEquals(49.5, stats.get("dps"), 1e-12);
        assertEquals(evals + 3, stats.evaluationCount(), "genau str, attack, dps neu berechnet");

        stats.get("luck");
        long afterLuck = stats.evaluationCount();
        assertTrue(stats.removeModifier("str", potion));
        assertFalse(stats.isDirty("luck"));
        assertEquals(34.5, stats.get("dps"), 1e-12);
        assertEquals(afterLuck + 3, stats.evaluationCount());

        stats.addModifier("attack", new StatModifier("rage", ModifierLayer.ADDITIVE_PERCENT, 1.0));
        assertFalse(stats.isDirty("str"));
        assertTrue(stats.isDirty("dps"));
        assertEquals(69.0, stats.get("dps"), 1e-12);
    }

    @Test
    void circularDependenciesThrowIllegalStateException() {
        StatContainer stats = new StatContainer();
        stats.defineBase("a", 1);
        stats.defineDerived("b", List.of("a"), in -> in[0] + 1);
        stats.defineDerived("c", List.of("b"), in -> in[0] + 1);
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> stats.defineDerived("a", List.of("c"), in -> in[0]));
        assertTrue(ex.getMessage().contains("a -> c -> b -> a"), ex.getMessage());
        assertEquals(3.0, stats.get("c"), 1e-12, "abgelehnte Definition lässt den Container unverändert");

        assertThrows(IllegalStateException.class,
                () -> stats.defineDerived("self", List.of("self"), in -> in[0]));

        StatContainer forward = new StatContainer();
        forward.defineDerived("x", List.of("y"), in -> in[0] * 2);
        assertEquals(0.0, forward.get("x"), "Vorwärtsreferenz gilt bis zur Definition als 0");
        forward.defineBase("y", 4);
        assertEquals(8.0, forward.get("x"));
        assertThrows(IllegalStateException.class,
                () -> forward.defineDerived("y", List.of("x"), in -> in[0]));
    }
}
