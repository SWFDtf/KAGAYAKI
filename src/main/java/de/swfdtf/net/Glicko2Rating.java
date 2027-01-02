package de.swfdtf.net;

import java.util.List;
import java.util.Objects;

/**
 * Glicko-2-Bewertungssystem nach Mark E. Glickman ({@code #5066}): verwaltet Rating ({@code r}),
 * Rating-Deviation ({@code RD}) und Volatilität ({@code σ}) mit exakten Perioden-Updates inklusive
 * Illinois-Verfahren zur Volatilitäts-Konvergenz sowie RD-Zuwachs bei inaktiven Perioden.
 *
 * @param rating          Rating auf der Glicko-Skala (Startwert {@code 1500.0})
 * @param ratingDeviation Unsicherheit RD auf der Glicko-Skala (Startwert {@code 350.0}, positiv)
 * @param volatility      Volatilität {@code σ} (Startwert {@code 0.06}, positiv)
 */
public record Glicko2Rating(double rating, double ratingDeviation, double volatility) {

    /** Skalierungsfaktor zwischen Glicko-1- und Glicko-2-Skala ({@code 400 / ln(10) ≈ 173.7178}). */
    public static final double SCALE = 173.7178;

    /** Standard-Ausgangsrating für neue Spieler. */
    public static final double DEFAULT_RATING = 1500.0;

    /** Standard-Rating-Deviation für neue Spieler. */
    public static final double DEFAULT_RD = 350.0;

    /** Standard-Volatilität für neue Spieler. */
    public static final double DEFAULT_VOLATILITY = 0.06;

    /** Standard-Systemkonstante {@code τ} (typisches Intervall {@code [0.3, 1.2]}). */
    public static final double DEFAULT_TAU = 0.5;

    /** Konvergenztoleranz {@code ε} für das Illinois-Verfahren. */
    public static final double CONVERGENCE_TOLERANCE = 1.0e-6;

    private static final double PI_SQUARED = Math.PI * Math.PI;
    private static final int MAX_ITERATIONS = 100;

    /**
     * Ergebnis einer einzelnen Partie innerhalb einer Bewertungsperiode.
     *
     * @param opponentRating Rating des Gegners
     * @param opponentRd     Rating-Deviation des Gegners ({@code > 0})
     * @param score          Ergebnis aus Sicht des Spielers ({@code 1.0} = Sieg, {@code 0.5} = Remis,
     *                       {@code 0.0} = Niederlage)
     */
    public record MatchResult(double opponentRating, double opponentRd, double score) {

        /**
         * Validiert die Partie-Daten.
         *
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public MatchResult {
            if (!Double.isFinite(opponentRating)) {
                throw new IllegalArgumentException("opponentRating muss endlich sein");
            }
            if (!Double.isFinite(opponentRd) || !(opponentRd > 0.0)) {
                throw new IllegalArgumentException("opponentRd muss positiv und endlich sein");
            }
            if (!Double.isFinite(score) || score < 0.0 || score > 1.0) {
                throw new IllegalArgumentException("score muss in [0.0, 1.0] liegen");
            }
        }

        /**
         * Erzeugt ein Partie-Ergebnis direkt aus dem Gegner-Rating.
         *
         * @param opponent Gegner-Bewertung
         * @param score    Ergebnis {@code [0.0, 1.0]}
         * @return {@link MatchResult}
         */
        public static MatchResult of(Glicko2Rating opponent, double score) {
            Objects.requireNonNull(opponent, "opponent");
            return new MatchResult(opponent.rating(), opponent.ratingDeviation(), score);
        }
    }

    /**
     * Validiert die Rating-Komponenten.
     *
     * @throws IllegalArgumentException bei nicht endlichen oder nicht positiven Werten
     */
    public Glicko2Rating {
        if (!Double.isFinite(rating)) {
            throw new IllegalArgumentException("rating muss endlich sein");
        }
        if (!Double.isFinite(ratingDeviation) || !(ratingDeviation > 0.0)) {
            throw new IllegalArgumentException("ratingDeviation muss positiv und endlich sein");
        }
        if (!Double.isFinite(volatility) || !(volatility > 0.0)) {
            throw new IllegalArgumentException("volatility muss positiv und endlich sein");
        }
    }

    /**
     * Standard-Anfangsbewertung eines neuen Spielers ({@code 1500, 350, 0.06}).
     *
     * @return Anfangsbewertung
     */
    public static Glicko2Rating initial() {
        return new Glicko2Rating(DEFAULT_RATING, DEFAULT_RD, DEFAULT_VOLATILITY);
    }

    /**
     * Erwartete Gewinnwahrscheinlichkeit gegen einen Gegner nach Glicko-2.
     *
     * @param opponent Gegner-Bewertung
     * @return erwarteter Score in {@code (0, 1)}
     */
    public double expectedScoreAgainst(Glicko2Rating opponent) {
        Objects.requireNonNull(opponent, "opponent");
        double mu = (rating - DEFAULT_RATING) / SCALE;
        double muOpp = (opponent.rating() - DEFAULT_RATING) / SCALE;
        double phiOpp = opponent.ratingDeviation() / SCALE;
        return expectedScore(mu, muOpp, phiOpp);
    }

    /**
     * Führt ein Perioden-Update mit der Standard-Systemkonstante {@link #DEFAULT_TAU} aus.
     *
     * @param results Liste der Ergebnisse dieser Bewertungsperiode (darf leer sein)
     * @return aktualisierte Bewertung
     */
    public Glicko2Rating updatePeriod(List<MatchResult> results) {
        return updatePeriod(results, DEFAULT_TAU);
    }

    /**
     * Führt ein vollständiges Glicko-2-Perioden-Update gemäß Glickmans Algorithmus (Schritte 2–8) aus.
     *
     * @param results Liste der Ergebnisse dieser Bewertungsperiode (leer = inaktive Periode)
     * @param tau     Systemkonstante {@code τ > 0}
     * @return aktualisierte Bewertung
     * @throws IllegalArgumentException bei nicht positivem {@code tau}
     */
    public Glicko2Rating updatePeriod(List<MatchResult> results, double tau) {
        Objects.requireNonNull(results, "results");
        if (!Double.isFinite(tau) || !(tau > 0.0)) {
            throw new IllegalArgumentException("tau muss positiv und endlich sein");
        }

        // Schritt 2: Umrechnung auf die interne Glicko-2-Skala.
        double mu = (rating - DEFAULT_RATING) / SCALE;
        double phi = ratingDeviation / SCALE;

        // Sonderfall: keine Partien in dieser Periode (nur Schritt 6: RD wächst an).
        if (results.isEmpty()) {
            double phiPrime = Math.sqrt(phi * phi + volatility * volatility);
            return new Glicko2Rating(rating, phiPrime * SCALE, volatility);
        }

        // Schritte 3 & 4: Varianz v und geschätzte Verbesserung delta berechnen.
        double invV = 0.0;
        double scoreDiffSum = 0.0;
        for (MatchResult match : results) {
            Objects.requireNonNull(match, "match");
            double muJ = (match.opponentRating() - DEFAULT_RATING) / SCALE;
            double phiJ = match.opponentRd() / SCALE;
            double gJ = g(phiJ);
            double eJ = expectedScore(mu, muJ, phiJ);
            invV += gJ * gJ * eJ * (1.0 - eJ);
            scoreDiffSum += gJ * (match.score() - eJ);
        }
        double v = 1.0 / invV;
        double delta = v * scoreDiffSum;

        // Schritt 5: Neue Volatilität sigma' mittels Illinois-Algorithmus bestimmen.
        double sigmaPrime = computeNewVolatility(phi, volatility, delta, v, tau);

        // Schritt 6: Vorperioden-RD phi*.
        double phiStar = Math.sqrt(phi * phi + sigmaPrime * sigmaPrime);

        // Schritt 7: Neues phi' und mu'.
        double phiPrime = 1.0 / Math.sqrt(1.0 / (phiStar * phiStar) + invV);
        double muPrime = mu + phiPrime * phiPrime * scoreDiffSum;

        // Schritt 8: Rückrechnung auf die Glicko-Skala.
        double newRating = SCALE * muPrime + DEFAULT_RATING;
        double newRd = SCALE * phiPrime;
        return new Glicko2Rating(newRating, newRd, sigmaPrime);
    }

    private static double g(double phi) {
        return 1.0 / Math.sqrt(1.0 + 3.0 * phi * phi / PI_SQUARED);
    }

    private static double expectedScore(double mu, double muJ, double phiJ) {
        return 1.0 / (1.0 + Math.exp(-g(phiJ) * (mu - muJ)));
    }

    private static double computeNewVolatility(double phi, double sigma, double delta, double v, double tau) {
        double a = Math.log(sigma * sigma);
        double phiSq = phi * phi;
        double deltaSq = delta * delta;
        double tauSq = tau * tau;

        double upper;
        if (deltaSq > phiSq + v) {
            upper = Math.log(deltaSq - phiSq - v);
        } else {
            int k = 1;
            while (volatilityObjective(a - k * tau, deltaSq, phiSq, v, a, tauSq) < 0.0) {
                k++;
            }
            upper = a - k * tau;
        }

        double lower = a;
        double fLower = volatilityObjective(lower, deltaSq, phiSq, v, a, tauSq);
        double fUpper = volatilityObjective(upper, deltaSq, phiSq, v, a, tauSq);

        for (int iter = 0; iter < MAX_ITERATIONS && Math.abs(upper - lower) > CONVERGENCE_TOLERANCE; iter++) {
            double mid = lower + (lower - upper) * fLower / (fUpper - fLower);
            double fMid = volatilityObjective(mid, deltaSq, phiSq, v, a, tauSq);
            if (fMid * fUpper <= 0.0) {
                lower = upper;
                fLower = fUpper;
            } else {
                fLower *= 0.5;
            }
            upper = mid;
            fUpper = fMid;
        }
        return Math.exp(lower * 0.5);
    }

    private static double volatilityObjective(double x, double deltaSq, double phiSq, double v,
            double a, double tauSq) {
        double ex = Math.exp(x);
        double denom = phiSq + v + ex;
        return (ex * (deltaSq - phiSq - v - ex)) / (2.0 * denom * denom) - (x - a) / tauSq;
    }
}
