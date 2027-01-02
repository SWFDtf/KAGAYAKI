package de.swfdtf.ai;

/**
 * Vordefinierte Eingangs-Normalisierer der Utility-AI ({@code #4457}). Das Ergebnis liegt immer in
 * {@code [0, 1]}; {@code NaN} wird zu {@code 0}.
 *
 * @param maximum    Wert, ab dem der Normalisierer gesättigt ist ({@code > 0}, endlich)
 * @param decreasing {@code true}, wenn größere Eingaben kleinere Werte liefern
 */
public record UtilityNormalizer(double maximum, boolean decreasing) {

    /**
     * Prüft das Maximum.
     */
    public UtilityNormalizer {
        if (!(maximum > 0) || maximum == Double.POSITIVE_INFINITY) {
            throw new IllegalArgumentException("maximum must be positive and finite");
        }
    }

    /**
     * {@code DistanceDecay}: {@code 1} bei Abstand null, {@code 0} ab der Höchstentfernung.
     *
     * @param maxDistance Höchstentfernung
     * @return Normalisierer
     */
    public static UtilityNormalizer distanceDecay(double maxDistance) {
        return new UtilityNormalizer(maxDistance, true);
    }

    /**
     * {@code HealthRatio}: Lebenspunkte als Anteil am Maximum.
     *
     * @param maxHealth volle Lebenspunkte
     * @return Normalisierer
     */
    public static UtilityNormalizer healthRatio(double maxHealth) {
        return new UtilityNormalizer(maxHealth, false);
    }

    /**
     * {@code AmmoCount}: Munition als Anteil am Magazin.
     *
     * @param magazine Magazingröße
     * @return Normalisierer
     */
    public static UtilityNormalizer ammoCount(double magazine) {
        return new UtilityNormalizer(magazine, false);
    }

    /**
     * {@code ThreatLevel}: Bedrohung als Anteil an der höchsten Stufe.
     *
     * @param maxThreat höchste Stufe
     * @return Normalisierer
     */
    public static UtilityNormalizer threatLevel(double maxThreat) {
        return new UtilityNormalizer(maxThreat, false);
    }

    /**
     * Normalisiert einen Messwert.
     *
     * @param value Messwert, beliebig
     * @return Wert in {@code [0, 1]}
     */
    public double apply(double value) {
        if (Double.isNaN(value)) {
            return 0;
        }
        double ratio = Math.clamp(value / maximum, 0.0, 1.0);
        return decreasing ? 1.0 - ratio : ratio;
    }
}
