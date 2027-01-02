package de.swfdtf.gameplay;

import de.swfdtf.state.SimpleStateStore;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link RpgTurnBattleSystem} ({@code #3052}): Rundenkampf mit Angriff, Magie,
 * Gegenständen und Fluchtchance sowie Elementar-Multiplikatoren (1,5× / 0,5×) für alle {@link DamageType}-Arten.
 */
class RpgTurnBattleSystemTest {

    @Test
    void elementalMultipliersCoverEveryDamageType() {
        for (DamageType type : DamageType.values()) {
            DamageTypeMatrix matrix = new DamageTypeMatrix();
            RpgTurnBattleSystem.Fighter hero = new RpgTurnBattleSystem.Fighter(
                    "hero", "Mira", 40, 30, 20, 4, 10, 10, type);
            RpgTurnBattleSystem.Fighter foe = new RpgTurnBattleSystem.Fighter(
                    "foe", "Golem", 100, 0, 8, 0, 0, 6);
            RpgTurnBattleSystem battle = new RpgTurnBattleSystem(hero, List.of(foe), matrix, 42L);

            if (type == DamageType.TRUE) {
                RpgTurnBattleSystem.DamagePreview truePreview = battle.previewDamage(20, "foe", DamageType.TRUE);
                assertEquals(1.0, truePreview.multiplier(), 0.0, "TRUE bleibt stets neutral (1.0x)");
                assertEquals(20, truePreview.finalDamage());
                continue;
            }

            matrix.setAffinity("foe", type, DamageTypeMatrix.Affinity.WEAKNESS);
            RpgTurnBattleSystem.DamagePreview weak = battle.previewDamage(20, "foe", type);
            assertEquals(1.5, weak.multiplier(), 0.0, type + " Schwäche = 1.5x");
            assertEquals(30, weak.finalDamage(), type + " Schwäche-Schaden");

            matrix.setAffinity("foe", type, DamageTypeMatrix.Affinity.RESISTANCE);
            RpgTurnBattleSystem.DamagePreview resist = battle.previewDamage(20, "foe", type);
            assertEquals(0.5, resist.multiplier(), 0.0, type + " Resistenz = 0.5x");
            assertEquals(10, resist.finalDamage(), type + " Resistenz-Schaden");

            matrix.setAffinity("foe", type, DamageTypeMatrix.Affinity.NEUTRAL);
            RpgTurnBattleSystem.DamagePreview neutral = battle.previewDamage(20, "foe", type);
            assertEquals(1.0, neutral.multiplier(), 0.0, type + " Neutral = 1.0x");
            assertEquals(20, neutral.finalDamage());

            matrix.setAffinity("foe", type, DamageTypeMatrix.Affinity.IMMUNITY);
            RpgTurnBattleSystem.DamagePreview immune = battle.previewDamage(20, "foe", type);
            assertEquals(0.0, immune.multiplier(), 0.0, type + " Immunität = 0.0x");
            assertEquals(0, immune.finalDamage());

            matrix.setAffinity("foe", type, DamageTypeMatrix.Affinity.ABSORPTION);
            RpgTurnBattleSystem.DamagePreview absorb = battle.previewDamage(20, "foe", type);
            assertEquals(-1.0, absorb.multiplier(), 0.0, type + " Absorption = -1.0x");
            assertEquals(-20, absorb.finalDamage());
        }
    }

    @Test
    void attackMagicAndItemsExecuteAndApplyElementalWeaknessAndResistance() {
        DamageTypeMatrix matrix = new DamageTypeMatrix();
        matrix.setAffinity("slime", DamageType.FIRE, DamageTypeMatrix.Affinity.WEAKNESS);
        matrix.setAffinity("slime", DamageType.ICE, DamageTypeMatrix.Affinity.RESISTANCE);

        RpgTurnBattleSystem.Fighter hero = new RpgTurnBattleSystem.Fighter("hero", "Mira", 40, 20, 12, 4, 8, 10);
        RpgTurnBattleSystem.Fighter slime = new RpgTurnBattleSystem.Fighter(
                "slime", "Eis-Schleim", 60, 0, 10, 4, 0, 6);
        RpgTurnBattleSystem battle = new RpgTurnBattleSystem(hero, List.of(slime), matrix, 100L);
        battle.registerSpell(new RpgTurnBattleSystem.Spell("fire", "Feuer", DamageType.FIRE, 5, 14));
        battle.registerSpell(new RpgTurnBattleSystem.Spell("ice", "Eis", DamageType.ICE, 5, 14));
        battle.addItem(new RpgTurnBattleSystem.Item("potion", "Heiltrank", 15, 4), 1);

        // Feuer-Schwäche: raw = 14 + 8 - 2 = 20 -> 1.5x = 30
        RpgTurnBattleSystem.TurnResult fireCast = battle.playerCastMagic("fire", "slime");
        assertTrue(fireCast.succeeded());
        assertEquals(1.5, fireCast.multiplier(), 0.0);
        assertEquals(30, fireCast.amount());
        assertEquals(30, slime.hp());
        assertEquals(15, hero.mp());

        // Eis-Resistenz: raw = 14 + 8 - 2 = 20 -> 0.5x = 10
        RpgTurnBattleSystem.TurnResult iceCast = battle.playerCastMagic("ice", "slime");
        assertTrue(iceCast.succeeded());
        assertEquals(0.5, iceCast.multiplier(), 0.0);
        assertEquals(10, iceCast.amount());
        assertEquals(20, slime.hp());
        assertEquals(10, hero.mp());

        // Gegner-Gegenschlag und Item-Heilung
        List<RpgTurnBattleSystem.TurnResult> counter = battle.enemyTurn();
        assertEquals(1, counter.size());
        assertEquals(32, hero.hp());

        RpgTurnBattleSystem.TurnResult potion = battle.playerUseItem("potion");
        assertTrue(potion.succeeded());
        assertEquals(40, hero.hp(), "Heilung auf maxHp begrenzt");
        assertEquals(14, hero.mp());
        assertEquals(0, battle.itemCount("potion"));
        assertFalse(battle.playerUseItem("potion").succeeded(), "leerer Vorrat wird abgelehnt");

        // Physische Angriffe beenden den Kampf mit Sieg
        battle.playerAttack("slime");
        assertEquals(10, slime.hp());
        RpgTurnBattleSystem.TurnResult finisher = battle.playerAttack("slime");
        assertEquals(RpgTurnBattleSystem.BattleOutcome.VICTORY, finisher.outcome());
        assertEquals(RpgTurnBattleSystem.BattleOutcome.VICTORY, battle.outcome());
    }

    @Test
    void fleeChanceIsDeterministicAndScalesWithSpeed() {
        RpgTurnBattleSystem.Fighter fastHero = new RpgTurnBattleSystem.Fighter("h", "Mira", 30, 10, 8, 2, 4, 20);
        RpgTurnBattleSystem.Fighter slowHero = new RpgTurnBattleSystem.Fighter("h", "Mira", 30, 10, 8, 2, 4, 2);
        RpgTurnBattleSystem.Fighter enemy = new RpgTurnBattleSystem.Fighter("e", "Wächter", 30, 0, 8, 2, 0, 10);

        RpgTurnBattleSystem fastBattle = new RpgTurnBattleSystem(fastHero, List.of(enemy), new DamageTypeMatrix(), 7L);
        RpgTurnBattleSystem slowBattle = new RpgTurnBattleSystem(slowHero, List.of(enemy), new DamageTypeMatrix(), 7L);
        assertTrue(fastBattle.fleeChancePercent() > slowBattle.fleeChancePercent());
        assertEquals(95, fastBattle.fleeChancePercent());
        assertEquals(15, slowBattle.fleeChancePercent());

        // Gleicher Seed liefert identisches Fluchtergebnis
        int fledCount = 0;
        for (long seed = 1; seed <= 40; seed++) {
            RpgTurnBattleSystem a = new RpgTurnBattleSystem(
                    new RpgTurnBattleSystem.Fighter("h", "Mira", 30, 10, 8, 2, 4, 12),
                    List.of(new RpgTurnBattleSystem.Fighter("e", "G", 30, 0, 8, 2, 0, 10)),
                    new DamageTypeMatrix(), seed);
            RpgTurnBattleSystem b = new RpgTurnBattleSystem(
                    new RpgTurnBattleSystem.Fighter("h", "Mira", 30, 10, 8, 2, 4, 12),
                    List.of(new RpgTurnBattleSystem.Fighter("e", "G", 30, 0, 8, 2, 0, 10)),
                    new DamageTypeMatrix(), seed);
            RpgTurnBattleSystem.TurnResult ra = a.playerFlee();
            RpgTurnBattleSystem.TurnResult rb = b.playerFlee();
            assertEquals(ra.succeeded(), rb.succeeded());
            assertEquals(ra.outcome(), rb.outcome());
            if (ra.succeeded()) {
                fledCount++;
            }
        }
        assertTrue(fledCount > 0 && fledCount < 40, "Flucht muss sowohl gelingen als auch fehlschlagen können");

        SimpleStateStore state = new SimpleStateStore();
        fastBattle.syncToState(state, "b_");
        assertEquals(30, state.getInt("b_hero_hp", 0));
        assertEquals("ONGOING", state.getString("b_outcome", ""));
    }
}
