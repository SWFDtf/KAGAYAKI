package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code TURN_TACTICS} ({@code #3030}): ein automatisierter Bot gewinnt die Tutorial-Schlacht in
 * unter 12 Runden ohne Deadlock in der Zugreihenfolge.
 */
class TurnTacticsStarterTest {

    @Test
    void spielfeldUndHeldenklassenSindWieSpezifiziert() {
        assertEquals(12, TurnTacticsStarter.SIZE);
        assertEquals(3, TurnTacticsStarter.HeroClass.values().length);
        assertEquals(2, TurnTacticsStarter.height(TurnTacticsStarter.SIZE - 1));
    }

    @Test
    void botGewinntTutorialSchlachtInUnter12RundenOhneDeadlock() {
        TurnTacticsStarter.Battle battle = new TurnTacticsStarter().playTutorial();

        assertFalse(battle.deadlock(), "Runde ohne verbrauchte Aktionspunkte (Verklemmung)");
        assertEquals(TurnTacticsStarter.Side.HERO, battle.winner(), "Helden müssen gewinnen");
        assertTrue(battle.rounds() < 12, "Sieg erst nach " + battle.rounds() + " Runden");
        assertTrue(battle.heroesAlive() > 0, "kein Held überlebt");
        assertEquals(0, battle.enemiesAlive(), "Gegner überleben");
    }
}
