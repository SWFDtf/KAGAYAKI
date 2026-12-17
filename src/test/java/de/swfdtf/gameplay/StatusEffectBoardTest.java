package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4037}: Stun überspringt die nächste Aktion, Treffer beendet Schlaf sofort. */
class StatusEffectBoardTest {

    private static Combatant ogre() {
        return new Combatant("ogre", 1, 100, 10, 5, 10);
    }

    @Test
    void stunSkipsExactlyTheNextActionOfTheTarget() {
        StatusEffectBoard board = new StatusEffectBoard();
        Combatant ogre = ogre();
        board.apply(ogre, StatusKind.STUN, 1, 0);

        assertFalse(board.onTurnStart(ogre).actionAllowed(), "nächste Aktion übersprungen");
        assertFalse(board.has(ogre, StatusKind.STUN), "Stun ist nach dem übersprungenen Zug verbraucht");
        assertTrue(board.onTurnStart(ogre).actionAllowed(), "übernächste Aktion ist wieder erlaubt");
    }

    @Test
    void damageWakesSleepingTargetImmediately() {
        StatusEffectBoard board = new StatusEffectBoard();
        Combatant ogre = ogre();
        board.apply(ogre, StatusKind.SLEEP, 3, 0);

        assertFalse(board.onTurnStart(ogre).actionAllowed(), "Schläfer handelt nicht");
        assertTrue(board.has(ogre, StatusKind.SLEEP));

        assertTrue(board.onDamageTaken(ogre, 4), "Treffer beendet Schlaf");
        assertFalse(board.has(ogre, StatusKind.SLEEP), "Zustand sofort beendet");
        assertTrue(board.onTurnStart(ogre).actionAllowed(), "nächster Zug ist frei");
    }

    @Test
    void zeroDamageDoesNotWakeSleepingTarget() {
        StatusEffectBoard board = new StatusEffectBoard();
        Combatant ogre = ogre();
        board.apply(ogre, StatusKind.SLEEP, 2, 0);

        assertFalse(board.onDamageTaken(ogre, 0));
        assertTrue(board.has(ogre, StatusKind.SLEEP));
    }

    @Test
    void burnAndBleedDealDamageOverTimeAndExpire() {
        StatusEffectBoard board = new StatusEffectBoard();
        Combatant ogre = ogre();
        board.apply(ogre, StatusKind.BURN, 2, 6);
        board.apply(ogre, StatusKind.BLEED, 1, 4);

        StatusEffectBoard.TurnStart first = board.onTurnStart(ogre);
        assertEquals(10, first.dotDamage());
        assertEquals(90, ogre.hp());
        assertTrue(first.actionAllowed(), "Brennen und Bluten sperren keine Aktion");

        StatusEffectBoard.TurnStart second = board.onTurnStart(ogre);
        assertEquals(6, second.dotDamage(), "Bluten ist nach einem Zug abgelaufen");
        assertEquals(84, ogre.hp());
        assertFalse(board.has(ogre, StatusKind.BURN));
        assertFalse(board.has(ogre, StatusKind.BLEED));
    }

    @Test
    void silenceBlocksSkillsButNotBasicActions() {
        StatusEffectBoard board = new StatusEffectBoard();
        Combatant ogre = ogre();
        board.apply(ogre, StatusKind.SILENCE, 1, 0);

        assertFalse(board.canUseSkills(ogre));
        assertTrue(board.onTurnStart(ogre).actionAllowed());
        assertTrue(board.canUseSkills(ogre), "Schweigen ist nach einem Zug abgelaufen");
    }
}
