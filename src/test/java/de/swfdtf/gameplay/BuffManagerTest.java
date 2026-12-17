package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4033}: rückstandsloser Ablauf und tag-genaues Dispel. */
class BuffManagerTest {

    private static StatContainer attackStats() {
        StatContainer stats = new StatContainer();
        stats.defineBase("attack", 10);
        return stats;
    }

    private static StatusModifier buff(String id, double value, double duration, DurationUnit unit,
                                       Set<DispelCategory> tags, StackPolicy policy) {
        return new StatusModifier(id, "attack", ModifierLayer.FLAT, value, duration, unit, tags, policy);
    }

    @Test
    void expiredSecondsBuffRemovesItsStatEntriesWithoutResidue() {
        StatContainer stats = attackStats();
        BuffManager manager = new BuffManager(stats);
        manager.apply(buff("rage", 5, 2, DurationUnit.SECONDS, Set.of(DispelCategory.MAGIC), StackPolicy.REFRESH));
        assertEquals(15.0, stats.get("attack"), 0.0);

        manager.tick(1.0);
        assertEquals(15.0, stats.get("attack"), 0.0, "Buff läuft noch");
        assertEquals(1, stats.modifiers("attack").size());

        manager.tick(1.0);
        assertEquals(10.0, stats.get("attack"), 0.0, "nach Ablauf exakt der Basiswert");
        assertTrue(stats.modifiers("attack").isEmpty(), "keine Modifier-Reste nach Ablauf");
        assertEquals(0, manager.activeCount());
    }

    @Test
    void expiredRoundsBuffRemovesItsStatEntriesWithoutResidue() {
        StatContainer stats = attackStats();
        BuffManager manager = new BuffManager(stats);
        manager.apply(buff("focus", 3, 1, DurationUnit.ROUNDS, Set.of(), StackPolicy.REFRESH));
        assertEquals(13.0, stats.get("attack"), 0.0);

        manager.endRound();
        assertEquals(10.0, stats.get("attack"), 0.0);
        assertTrue(stats.modifiers("attack").isEmpty());
    }

    @Test
    void dispelPoisonRemovesOnlyEffectsCarryingPoisonTag() {
        StatContainer stats = attackStats();
        BuffManager manager = new BuffManager(stats);
        manager.apply(buff("venom", -4, 10, DurationUnit.SECONDS, Set.of(DispelCategory.POISON),
                StackPolicy.INDEPENDENT));
        manager.apply(buff("haste", 2, 10, DurationUnit.SECONDS, Set.of(DispelCategory.MAGIC),
                StackPolicy.INDEPENDENT));
        manager.apply(buff("curse", -1, 10, DurationUnit.SECONDS, Set.of(DispelCategory.CURSE),
                StackPolicy.INDEPENDENT));
        assertEquals(7.0, stats.get("attack"), 0.0);

        int removed = manager.dispel(DispelCategory.POISON);

        assertEquals(1, removed);
        assertEquals(0, manager.count("venom"));
        assertEquals(1, manager.count("haste"));
        assertEquals(1, manager.count("curse"));
        assertEquals(11.0, stats.get("attack"), 0.0, "nur der Gift-Effekt (-4) ist entfernt: 10 + 2 - 1");
    }

    @Test
    void refreshRestartsTimerWithoutStacking() {
        StatContainer stats = attackStats();
        BuffManager manager = new BuffManager(stats);
        StatusModifier shield = buff("guard", 2, 2, DurationUnit.SECONDS, Set.of(), StackPolicy.REFRESH);
        manager.apply(shield);
        manager.tick(1.5);
        manager.apply(shield);
        manager.tick(1.5);

        assertEquals(12.0, stats.get("attack"), 0.0, "Refresh startet die Laufzeit neu, ohne Stapel");
        assertEquals(1, stats.modifiers("attack").size());
    }

    @Test
    void stackIntensityMultipliesValueAndRemovesAllStacksOnExpiry() {
        StatContainer stats = attackStats();
        BuffManager manager = new BuffManager(stats);
        StatusModifier rage = buff("rage", 2, 3, DurationUnit.SECONDS, Set.of(), StackPolicy.STACK_INTENSITY);
        manager.apply(rage);
        manager.apply(rage);
        manager.apply(rage);
        assertEquals(16.0, stats.get("attack"), 0.0, "drei Stapel à 2 Punkte");

        manager.tick(3.0);
        assertEquals(10.0, stats.get("attack"), 0.0);
        assertTrue(stats.modifiers("attack").isEmpty());
    }

    @Test
    void independentApplicationsExpireSeparately() {
        StatContainer stats = attackStats();
        BuffManager manager = new BuffManager(stats);
        StatusModifier song = buff("song", 1, 1, DurationUnit.SECONDS, Set.of(), StackPolicy.INDEPENDENT);
        manager.apply(song);
        manager.tick(0.5);
        manager.apply(song);

        assertEquals(12.0, stats.get("attack"), 0.0);
        manager.tick(0.5);
        assertEquals(11.0, stats.get("attack"), 0.0, "zweite Instanz läuft noch");
        manager.tick(0.5);
        assertEquals(10.0, stats.get("attack"), 0.0);
        assertTrue(stats.modifiers("attack").isEmpty());
    }
}
