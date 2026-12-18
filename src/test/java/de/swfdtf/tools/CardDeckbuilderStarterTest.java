package de.swfdtf.tools;

import de.swfdtf.gameplay.CardCombatEngine.Outcome;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code CARD_DECKBUILDER} ({@code #3038}): eine komplette Run-Schleife endet mit Sieg oder
 * Niederlage, ohne Laufzeitfehler und ohne hängenden Zug.
 */
class CardDeckbuilderStarterTest {

    private static final int SEED_COUNT = 30;

    @Test
    void startdeckHat18Karten() {
        assertEquals(18, new CardDeckbuilderStarter().starterDeck().size());
    }

    @Test
    void kompletteRunSchleifeEndetMitSiegOderNiederlageOhneFehler() {
        CardDeckbuilderStarter starter = new CardDeckbuilderStarter();
        int wins = 0;
        for (long seed = 1; seed <= SEED_COUNT; seed++) {
            CardDeckbuilderStarter.RunResult result = starter.playRun(seed);

            assertTrue(result.outcome() == Outcome.WON || result.outcome() == Outcome.LOST,
                    "Seed " + seed + " endete ohne Sieg oder Niederlage: " + result.outcome());
            assertTrue(result.combatsWon() <= 4, "zu viele Kämpfe gewonnen: " + result.combatsWon());
            assertTrue(result.turns() <= 4 * CardDeckbuilderStarter.MAX_TURNS_PER_COMBAT,
                    "Zugobergrenze über alle Kämpfe überschritten");
            if (result.outcome() == Outcome.WON) {
                wins++;
                assertEquals(4, result.combatsWon(), "Sieg erfordert alle drei Begegnungen und den Boss");
            }
        }
        assertTrue(wins > 0, "mindestens ein Seed muss die Run-Schleife gewinnen");
    }
}
