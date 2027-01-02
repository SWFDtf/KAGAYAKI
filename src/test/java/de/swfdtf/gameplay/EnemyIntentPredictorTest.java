package de.swfdtf.gameplay;

import de.swfdtf.gameplay.CardCombatEngine.Apply;
import de.swfdtf.gameplay.CardCombatEngine.Card;
import de.swfdtf.gameplay.CardCombatEngine.Side;
import de.swfdtf.gameplay.CardCombatEngine.Status;
import de.swfdtf.tools.CardDeckbuilderStarter;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link EnemyIntentPredictor} ({@code #3069}, {@code CARD_DECKBUILDER}):
 * genaue Vorschau von Angriffsschaden, Block und Debuff je Gegner sowie Echtzeit-Berücksichtigung
 * aktiver {@link Status#WEAK}- und {@link Status#STRENGTH}-Modifikatoren.
 */
class EnemyIntentPredictorTest {

    @Test
    void reflectsWeakStrengthAndVulnerableModifiersInRealTimeAndMatchesActualCombatDamage() {
        EnemyIntentPredictor predictor = new EnemyIntentPredictor();
        predictor.registerEnemy("golem", "Karten-Golem", List.of(
                EnemyIntentPredictor.PlannedIntent.attack(12),
                EnemyIntentPredictor.PlannedIntent.attackAndBlock(10, 6),
                EnemyIntentPredictor.PlannedIntent.debuff(Status.VULNERABLE, 2)));

        Card weakenCard = new Card("weaken", 1, false, List.of(new Apply(Side.ENEMY, Status.WEAK, 2)));
        CardCombatEngine engine = new CardCombatEngine(
                List.of(weakenCard, weakenCard, weakenCard, weakenCard, weakenCard), 50, 40, 1L, e -> { });

        // 1. Basis-Intent ohne Modifikatoren: 12 Schaden
        EnemyIntentPredictor.PredictedIntent base = predictor.predict("golem", engine);
        assertEquals(12, base.effectiveDamagePerHit());
        assertEquals(12, base.totalEffectiveDamage());
        assertFalse(base.weakActive());
        assertEquals(0, base.strengthStacks());
        assertEquals("Angriff: 12", base.displayText());

        // 2. Stärke (+4) in Echtzeit: 12 + 4 = 16 Schaden
        engine.applyStatus(Side.ENEMY, Status.STRENGTH, 4);
        EnemyIntentPredictor.PredictedIntent buffed = predictor.predict("golem", engine);
        assertEquals(16, buffed.effectiveDamagePerHit());
        assertEquals(4, buffed.strengthStacks());
        assertEquals("Angriff: 16", buffed.displayText());

        // 3. Spieler spielt Weaken-Karte in Echtzeit -> Gegner wird WEAK: (12 + 4) * 3 / 4 = 12 Schaden
        assertTrue(engine.play(0));
        EnemyIntentPredictor.PredictedIntent weakened = predictor.predict("golem", engine);
        assertTrue(weakened.weakActive());
        assertEquals(12, weakened.effectiveDamagePerHit());
        assertEquals("Angriff: 12", weakened.displayText());

        // 4. Tatsächlicher Gegnerangriff in CardCombatEngine entspricht exakt der Vorschau
        int hpBefore = engine.hp(Side.PLAYER);
        engine.endTurn(12, null);
        assertEquals(weakened.totalEffectiveDamage(), hpBefore - engine.hp(Side.PLAYER),
                "Angezeigte Vorschau muss exakt dem realen Kampfschaden entsprechen");

        // 5. Nächster Zug: Angriff + Block mit verbleibendem Weak (1) und Strength (4): (10 + 4) * 3 / 4 = 10
        predictor.advanceTurn("golem");
        EnemyIntentPredictor.PredictedIntent turn2 = predictor.predict("golem", engine);
        assertEquals(EnemyIntentPredictor.IntentType.ATTACK_AND_BLOCK, turn2.type());
        assertEquals(10, turn2.effectiveDamagePerHit());
        assertEquals(6, turn2.blockAmount());
        assertEquals("Angriff: 10 + Block: 6", turn2.displayText());

        // 6. Zug 3: Reiner Debuff-Intent
        predictor.advanceTurn("golem");
        EnemyIntentPredictor.PredictedIntent turn3 = predictor.predict("golem", engine);
        assertEquals(EnemyIntentPredictor.IntentType.DEBUFF, turn3.type());
        assertEquals(0, turn3.totalEffectiveDamage());
        assertEquals(Status.VULNERABLE, turn3.debuffStatus());
        assertEquals(2, turn3.debuffStacks());
        assertEquals("Debuff: VULNERABLE (2)", turn3.displayText());
    }

    @Test
    void multiAttackReflectsStrengthAndWeakPerHitAndIntegratesWithDeckbuilderStarter() {
        EnemyIntentPredictor predictor = new EnemyIntentPredictor();
        predictor.registerEnemy("assassin", "Klingenläufer", List.of(
                EnemyIntentPredictor.PlannedIntent.multiAttack(5, 3)));

        // (5 + 3) * 3 / 4 = 6 pro Treffer -> 18 Gesamtschaden
        EnemyIntentPredictor.PredictedIntent predicted = predictor.predict("assassin", 1, 3, 0);
        assertEquals(6, predicted.effectiveDamagePerHit());
        assertEquals(3, predicted.hits());
        assertEquals(18, predicted.totalEffectiveDamage());
        assertEquals("Angriff: 6x3", predicted.displayText());

        // Integration in CardDeckbuilderStarter
        CardDeckbuilderStarter.RunSession session = new CardDeckbuilderStarter.RunSession(3069L);
        assertNotNull(session.previewNextEnemyIntent());
        assertTrue(session.previewNextEnemyIntent().totalEffectiveDamage() > 0);
        session.fightCurrentEncounter("BALANCED");
        assertNotNull(session.lastPredictedIntent());
        assertFalse(session.lastPredictedIntent().displayText().isBlank());
    }
}
