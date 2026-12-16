package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #3039}: {@code draw + hand + discard + exhaust == deckSize} nach jedem Karteneffekt. */
@Timeout(30)
class CardCombatEngineTest {

    private static final CardCombatEngine.Side PLAYER = CardCombatEngine.Side.PLAYER;
    private static final CardCombatEngine.Side ENEMY = CardCombatEngine.Side.ENEMY;

    private CardCombatEngine engine;
    private int effects;

    @Test
    void cardCountIsConservedAfterEveryEffect() {
        CardCombatEngine.Card wound = card("wound", 0, true);
        List<CardCombatEngine.Card> pool = List.of(
                card("strike", 1, false, new CardCombatEngine.Damage(6)),
                card("defend", 1, false, new CardCombatEngine.Apply(PLAYER, CardCombatEngine.Status.BLOCK, 5)),
                card("cycle", 0, false, new CardCombatEngine.Draw(3), new CardCombatEngine.Discard(1)),
                card("burn", 0, true, new CardCombatEngine.Exhaust(2), new CardCombatEngine.Draw(12)),
                card("curse", 0, false, new CardCombatEngine.Create(wound), new CardCombatEngine.Draw(1),
                        new CardCombatEngine.Discard(9)),
                card("toxin", 1, false, new CardCombatEngine.Apply(ENEMY, CardCombatEngine.Status.POISON, 2)));
        for (int seed = 0; seed < 100; seed++) {
            Random random = new Random(seed);
            List<CardCombatEngine.Card> deck = new ArrayList<>();
            for (int i = 1 + random.nextInt(20); i > 0; i--) {
                deck.add(pool.get(random.nextInt(pool.size())));
            }
            engine = new CardCombatEngine(deck, 100_000, 100_000, seed, effect -> {
                effects++;
                assertConserved();
            });
            assertConserved();
            for (int turn = 0; turn < 30 && engine.outcome() == CardCombatEngine.Outcome.ONGOING; turn++) {
                for (int plays = 0; plays < 8 && engine.count(CardCombatEngine.Pile.HAND) > 0; plays++) {
                    engine.play(random.nextInt(engine.count(CardCombatEngine.Pile.HAND)));
                    assertConserved();
                }
                engine.endTurn(5, null);
                assertConserved();
            }
        }
        assertTrue(effects > 5000, "Effekte geprüft: " + effects);
    }

    @Test
    void statusEffectsApplyInOrderAndEnergyRefills() {
        CardCombatEngine.Card strike = card("strike", 1, false, new CardCombatEngine.Damage(10));
        CardCombatEngine.Card expose = card("expose", 1, false,
                new CardCombatEngine.Apply(ENEMY, CardCombatEngine.Status.VULNERABLE, 1),
                new CardCombatEngine.Apply(ENEMY, CardCombatEngine.Status.WEAK, 1),
                new CardCombatEngine.Apply(ENEMY, CardCombatEngine.Status.POISON, 3),
                new CardCombatEngine.Apply(ENEMY, CardCombatEngine.Status.BLOCK, 4),
                new CardCombatEngine.Damage(10));
        engine = new CardCombatEngine(List.of(expose), 50, 100, 1, e -> { });
        assertTrue(engine.play(0));
        assertEquals(89, engine.hp(ENEMY), "10*3/2=15, 4 geblockt");
        assertEquals(2, engine.energy());
        engine.endTurn(10, new CardCombatEngine.Apply(PLAYER, CardCombatEngine.Status.VULNERABLE, 1));
        assertEquals(86, engine.hp(ENEMY), "Gift am Block vorbei");
        assertEquals(43, engine.hp(PLAYER), "Weak: 10*3/4=7");
        assertEquals(2, engine.stacks(ENEMY, CardCombatEngine.Status.POISON));
        assertEquals(0, engine.stacks(ENEMY, CardCombatEngine.Status.WEAK));
        assertEquals(1, engine.stacks(PLAYER, CardCombatEngine.Status.VULNERABLE));
        assertEquals(3, engine.energy());
        engine.endTurn(10, null);
        assertEquals(28, engine.hp(PLAYER), "Vulnerable: 15");
        assertEquals(0, engine.stacks(PLAYER, CardCombatEngine.Status.VULNERABLE));

        engine = new CardCombatEngine(List.of(strike, strike, strike, strike, strike), 50, 25, 1, e -> { });
        assertTrue(engine.play(0));
        assertTrue(engine.play(0));
        assertTrue(engine.play(0));
        assertEquals(CardCombatEngine.Outcome.WON, engine.outcome());
        assertFalse(engine.play(0));
    }

    private void assertConserved() {
        if (engine == null) {
            return;
        }
        int sum = 0;
        for (CardCombatEngine.Pile pile : CardCombatEngine.Pile.values()) {
            sum += engine.count(pile);
        }
        assertEquals(engine.deckSize(), sum);
    }

    private static CardCombatEngine.Card card(String id, int cost, boolean exhausts,
            CardCombatEngine.Effect... effects) {
        return new CardCombatEngine.Card(id, cost, exhausts, List.of(effects));
    }
}
