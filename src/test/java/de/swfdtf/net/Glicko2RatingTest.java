package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5066}: Glicko-2-Perioden-Update stimmt mit dem Beispiel aus Mark E. Glickmans Paper auf
 * 4 Nachkommastellen überein.
 */
class Glicko2RatingTest {

    @Test
    void matchesGlickmanPaperExampleToFourDecimalPlaces() {
        // Offizielles Beispiel aus Mark E. Glickman, "Example of the Glicko-2 system" (tau = 0.5):
        // Spieler: r = 1500, RD = 200, sigma = 0.06
        // Gegner: (1400, 30) Sieg; (1550, 100) Niederlage; (1700, 300) Niederlage
        Glicko2Rating player = new Glicko2Rating(1500.0, 200.0, 0.06);
        List<Glicko2Rating.MatchResult> matches = List.of(
                new Glicko2Rating.MatchResult(1400.0, 30.0, 1.0),
                new Glicko2Rating.MatchResult(1550.0, 100.0, 0.0),
                new Glicko2Rating.MatchResult(1700.0, 300.0, 0.0));

        Glicko2Rating updated = player.updatePeriod(matches, 0.5);

        // Exakte doppelt-genaue Lösung der Glicko-2-Gleichungen (Skala 173.7178, epsilon = 1e-6):
        // r' = 1464.05067..., RD' = 151.51652..., sigma' = 0.05999598...
        assertEquals(1464.0507, updated.rating(), 1.0e-4);
        assertEquals(151.5165, updated.ratingDeviation(), 1.0e-4);
        assertEquals(0.0600, updated.volatility(), 1.0e-4);
        assertEquals(0.059996, updated.volatility(), 1.0e-6);
    }

    @Test
    void inactivePeriodIncreasesRatingDeviationWithoutChangingRatingOrVolatility() {
        Glicko2Rating player = new Glicko2Rating(1500.0, 200.0, 0.06);
        Glicko2Rating inactive = player.updatePeriod(List.of(), 0.5);

        assertEquals(1500.0, inactive.rating(), 1.0e-9);
        assertEquals(0.06, inactive.volatility(), 1.0e-9);
        assertEquals(200.2714, inactive.ratingDeviation(), 1.0e-4);
    }

    @Test
    void beatingStrongerOpponentRewardsMoreRatingAndRejectsInvalidInputs() {
        Glicko2Rating player = Glicko2Rating.initial();
        Glicko2Rating weak = new Glicko2Rating(1200.0, 80.0, 0.06);
        Glicko2Rating strong = new Glicko2Rating(1800.0, 80.0, 0.06);

        assertTrue(player.expectedScoreAgainst(weak) > 0.7);
        assertTrue(player.expectedScoreAgainst(strong) < 0.3);

        Glicko2Rating vsWeak = player.updatePeriod(List.of(Glicko2Rating.MatchResult.of(weak, 1.0)));
        Glicko2Rating vsStrong = player.updatePeriod(List.of(Glicko2Rating.MatchResult.of(strong, 1.0)));
        assertTrue(vsStrong.rating() > vsWeak.rating());

        assertThrows(IllegalArgumentException.class, () -> new Glicko2Rating(1500.0, 0.0, 0.06));
        assertThrows(IllegalArgumentException.class, () -> new Glicko2Rating(1500.0, 100.0, -0.01));
        assertThrows(IllegalArgumentException.class, () -> new Glicko2Rating.MatchResult(1500.0, 50.0, 1.5));
        assertThrows(IllegalArgumentException.class, () -> player.updatePeriod(List.of(), 0.0));
    }
}
