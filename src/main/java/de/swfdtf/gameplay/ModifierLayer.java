package de.swfdtf.gameplay;

/**
 * Modifier-Schichten der Stat-Pipeline ({@code #4022}) in fester Auswertungsreihenfolge.
 *
 * <p>Endwert = {@code (basis + Σ FLAT) · (1 + Σ ADDITIVE_PERCENT) · Π (1 + MULTIPLICATIVE_PERCENT)}; ein
 * {@code OVERRIDE}-Modifier ersetzt das Ergebnis vollständig (der zuletzt hinzugefügte gewinnt).</p>
 */
public enum ModifierLayer {
    /** Absoluter Zuschlag auf den Basiswert. */
    FLAT,
    /** Additive Prozentwerte, untereinander summiert ({@code 0.1} = +10 %). */
    ADDITIVE_PERCENT,
    /** Multiplikative Prozentwerte, untereinander multipliziert ({@code 0.1} = ×1,1). */
    MULTIPLICATIVE_PERCENT,
    /** Ersetzt den berechneten Wert vollständig. */
    OVERRIDE
}
