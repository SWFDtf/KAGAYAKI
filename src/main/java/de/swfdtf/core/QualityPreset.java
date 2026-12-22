package de.swfdtf.core;

/**
 * Automatische Qualitätsvoreinstellung ({@code #5541}): Auflösung, Partikeldichte und Nachbearbeitung als Startwerte je
 * {@link DeviceTierClassifier.Tier}. Der Spieler kann jeden Wert mit {@link #withOverrides(Double, Integer, Boolean)}
 * überschreiben; nicht gesetzte Werte bleiben erhalten.
 *
 * @param resolutionScale      Anteil der Fensterauflösung für die Szenen-Pässe, {@code 0.25..1.0}
 * @param particleDensityPercent Anteil der maximalen Partikelzahl in Prozent, {@code 0..100}
 * @param postProcessing       {@code true}, wenn die Nachbearbeitung läuft
 */
public record QualityPreset(double resolutionScale, int particleDensityPercent, boolean postProcessing) {

    /** Vorgabe für schwache Geräte: Auflösung 75 %, Partikel 25 %, keine Nachbearbeitung. */
    private static final QualityPreset LOW = new QualityPreset(0.75, 25, false);

    /** Vorgabe für mittlere Geräte: volle Auflösung, Partikel 60 %, Nachbearbeitung an. */
    private static final QualityPreset MID = new QualityPreset(1.0, 60, true);

    /** Vorgabe für starke Geräte: volle Auflösung, Partikel 100 %, Nachbearbeitung an. */
    private static final QualityPreset HIGH = new QualityPreset(1.0, 100, true);

    /**
     * Prüft die Wertebereiche.
     *
     * @throws IllegalArgumentException bei Auflösung außerhalb von {@code 0.25..1.0} oder Dichte außerhalb von
     *                                  {@code 0..100}
     */
    public QualityPreset {
        if (!(resolutionScale >= 0.25 && resolutionScale <= 1.0)) {
            throw new IllegalArgumentException("resolutionScale muss in 0.25..1.0 liegen: " + resolutionScale);
        }
        if (particleDensityPercent < 0 || particleDensityPercent > 100) {
            throw new IllegalArgumentException("particleDensityPercent muss in 0..100 liegen: "
                    + particleDensityPercent);
        }
    }

    /**
     * Liefert die Startwerte einer Geräteklasse.
     *
     * @param tier Leistungsklasse
     * @return Voreinstellung
     */
    public static QualityPreset forTier(DeviceTierClassifier.Tier tier) {
        return switch (tier) {
            case LOW -> LOW;
            case MID -> MID;
            case HIGH -> HIGH;
        };
    }

    /**
     * Liefert die Partikelobergrenze, die diese Voreinstellung bei gegebenem Maximum zulässt.
     *
     * @param maxParticles Partikelzahl bei 100 % Dichte
     * @return gerundete Partikelzahl, mindestens {@code 0}
     */
    public int particleCount(int maxParticles) {
        return (int) Math.round(maxParticles * (particleDensityPercent / 100.0));
    }

    /**
     * Liefert eine Kopie mit den gesetzten Überschreibungen; {@code null} lässt den Startwert stehen.
     *
     * @param scale       neue Auflösung oder {@code null}
     * @param densityPct  neue Partikeldichte in Prozent oder {@code null}
     * @param postProcess neue Nachbearbeitung oder {@code null}
     * @return überschriebene Voreinstellung
     * @throws IllegalArgumentException bei ungültigen Werten (siehe Konstruktor)
     */
    public QualityPreset withOverrides(Double scale, Integer densityPct, Boolean postProcess) {
        return new QualityPreset(
                scale != null ? scale : resolutionScale,
                densityPct != null ? densityPct : particleDensityPercent,
                postProcess != null ? postProcess : postProcessing);
    }
}
