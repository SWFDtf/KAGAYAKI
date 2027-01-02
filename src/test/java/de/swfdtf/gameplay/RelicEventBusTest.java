package de.swfdtf.gameplay;

import de.swfdtf.gameplay.CardCombatEngine.Apply;
import de.swfdtf.gameplay.CardCombatEngine.Card;
import de.swfdtf.gameplay.CardCombatEngine.Damage;
import de.swfdtf.gameplay.CardCombatEngine.Side;
import de.swfdtf.gameplay.CardCombatEngine.Status;
import de.swfdtf.tools.CardDeckbuilderStarter;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link RelicEventBus} ({@code #3068}, {@code CARD_DECKBUILDER}):
 * deterministische Relikt-Ausführung an {@code onCombatStart}, {@code onCardPlay}, {@code onTurnEnd} und
 * {@code onShuffle} sowie Karten-Upgrades mit exakten Werterhöhungen und dynamischer Tooltip-Aktualisierung.
 */
class RelicEventBusTest {

    @Test
    void executesPassiveRelicsDeterministicallyAcrossAllFourLifecycleHooks() {
        RelicEventBus bus = new RelicEventBus();
        List<String> order = new ArrayList<>();

        bus.register(new RelicEventBus.Relic("late", "Spät", "", 20, Map.of(
                RelicEventBus.Hook.ON_COMBAT_START, ctx -> {
                    order.add("start:late");
                    ctx.addBlock(2);
                },
                RelicEventBus.Hook.ON_TURN_END, ctx -> {
                    order.add("end:late");
                    ctx.addBlock(4);
                })));
        bus.register(new RelicEventBus.Relic("early_a", "Früh A", "", 5, Map.of(
                RelicEventBus.Hook.ON_COMBAT_START, ctx -> {
                    order.add("start:early_a");
                    ctx.addBlock(3);
                },
                RelicEventBus.Hook.ON_CARD_PLAY, ctx -> {
                    order.add("play:early_a:" + ctx.playedCard().id());
                    ctx.addBonusDamage(2);
                },
                RelicEventBus.Hook.ON_SHUFFLE, ctx -> {
                    order.add("shuffle:early_a");
                    ctx.addStrength(1);
                })));
        bus.register(new RelicEventBus.Relic("early_b", "Früh B", "", 5, Map.of(
                RelicEventBus.Hook.ON_COMBAT_START, ctx -> order.add("start:early_b"),
                RelicEventBus.Hook.ON_SHUFFLE, ctx -> order.add("shuffle:early_b"))));

        Card strike = new Card("strike", 1, false, List.of(new Damage(6)));
        CardCombatEngine engine = new CardCombatEngine(
                List.of(strike, strike, strike, strike, strike, strike), 30, 40, 1L, e -> { });
        engine.setOnShuffle(() -> bus.onShuffle(1, engine));

        // 1. onCombatStart: Priorität 5 (early_a, dann early_b), dann Priorität 20 (late)
        RelicEventBus.RelicContext startCtx = bus.onCombatStart(engine);
        assertEquals(List.of("early_a", "early_b", "late"), startCtx.triggeredRelicIds());
        assertEquals(5, startCtx.bonusBlock());
        assertEquals(5, engine.stacks(Side.PLAYER, Status.BLOCK));

        // 2. onCardPlay
        RelicEventBus.RelicContext playCtx = bus.onCardPlay(1, strike, engine);
        assertEquals(List.of("early_a"), playCtx.triggeredRelicIds());
        assertEquals(2, playCtx.bonusDamage());

        // 3. onTurnEnd
        RelicEventBus.RelicContext endCtx = bus.onTurnEnd(1, engine);
        assertEquals(List.of("late"), endCtx.triggeredRelicIds());
        assertEquals(9, engine.stacks(Side.PLAYER, Status.BLOCK));

        // 4. onShuffle ausgelöst durch CardCombatEngine beim Nachziehen über leeren Nachziehstapel
        engine.endTurn(0, null);
        assertTrue(order.contains("shuffle:early_a"), "ON_SHUFFLE muss beim Neumischen feuern");
        assertTrue(order.contains("shuffle:early_b"));
        assertTrue(order.indexOf("shuffle:early_a") < order.indexOf("shuffle:early_b"));
        assertEquals(1, engine.stacks(Side.PLAYER, Status.STRENGTH));
    }

    @Test
    void upgradingCardsIncreasesDefinedValuesAndUpdatesTooltipsDynamically() {
        RelicEventBus bus = new RelicEventBus();

        // Strike: Schaden 6 -> 9, Tooltip aktualisiert sich dynamisch
        Card strike = new Card("strike", 1, false, List.of(new Damage(6)));
        RelicEventBus.UpgradedCardView beforeStrike = bus.inspectCard(strike);
        assertEquals("Strike", beforeStrike.displayName());
        assertEquals(0, beforeStrike.upgradeLevel());
        assertEquals("Fügt 6 Schaden zu (Kosten: 1).", beforeStrike.tooltip());

        RelicEventBus.UpgradedCardView afterStrike = bus.upgradeCard(strike);
        assertEquals("strike+", afterStrike.card().id());
        assertEquals("Strike+", afterStrike.displayName());
        assertEquals(1, afterStrike.upgradeLevel());
        assertEquals(new Damage(9), afterStrike.card().effects().get(0));
        assertEquals("Fügt 9 Schaden zu (Kosten: 1).", afterStrike.tooltip());

        // Defend: Block 5 -> 8
        Card defend = new Card("defend", 1, false, List.of(new Apply(Side.PLAYER, Status.BLOCK, 5)));
        RelicEventBus.UpgradedCardView afterDefend = bus.upgradeCard(defend);
        assertEquals(new Apply(Side.PLAYER, Status.BLOCK, 8), afterDefend.card().effects().get(0));
        assertEquals("Erhalte 8 Block (Kosten: 1).", afterDefend.tooltip());

        // Heavy Strike: Schaden 9 -> 13 und Exhaust true -> false
        Card heavy = new Card("heavy_strike", 2, true, List.of(new Damage(9)));
        RelicEventBus.UpgradedCardView afterHeavy = bus.upgradeCard(heavy);
        assertFalse(afterHeavy.card().exhausts());
        assertEquals(new Damage(13), afterHeavy.card().effects().get(0));
        assertEquals("Fügt 13 Schaden zu (Kosten: 2).", afterHeavy.tooltip());

        // Eigene Upgrade-Regel mit Kostenreduktion (-1)
        bus.registerUpgradeSpec("meteor", new RelicEventBus.CardUpgradeSpec(
                "Meteor", -1, 5, 0, 0, 0, null, "Meteor: {damage} Schaden für {cost} Energie."));
        Card meteor = new Card("meteor", 3, false, List.of(new Damage(15)));
        RelicEventBus.UpgradedCardView upgradedMeteor = bus.upgradeCard(meteor);
        assertEquals(2, upgradedMeteor.card().cost());
        assertEquals(new Damage(20), upgradedMeteor.card().effects().get(0));
        assertEquals("Meteor: 20 Schaden für 2 Energie.", upgradedMeteor.tooltip());
    }

    @Test
    void integratesIntoCardDeckbuilderStarterRunSession() {
        CardDeckbuilderStarter.RunSession session = new CardDeckbuilderStarter.RunSession(3068L);
        session.fightCurrentEncounter("AGGRESSIVE");
        assertTrue(session.relicTriggersCount() > 0, "Starter-Relikte müssen im Kampf auslösen");

        // Lagerfeuer-Rast wertet eine Strike-Karte auf
        session.restAtCamp(5);
        assertEquals(1, session.upgradedCardsCount());
        assertTrue(session.deck().stream().anyMatch(c -> "strike+".equals(c.id())));

        RelicEventBus.UpgradedCardView manual = session.upgradeCardInDeck("defend");
        assertNotNull(manual);
        assertEquals("Defend+", manual.displayName());
        assertTrue(manual.tooltip().contains("8 Block"));
    }
}
