package de.swfdtf.xr;

/**
 * Lesbarkeitsregeln der weltverankerten Textbox ({@code #6030}).
 *
 * @param minAngleDegrees Mindestwinkelgröße der Versalhöhe in Grad, gesehen von jedem Auge, {@code (0, 2]}
 * @param minDistance Mindest-Leseabstand in Metern (&gt; 0,2)
 * @param maxDistance Höchst-Leseabstand in Metern (≥ {@code minDistance})
 */
public record XrReadingRules(float minAngleDegrees, float minDistance, float maxDistance) {

    /** Voreinstellung: 1° Versalhöhe bei 0,75–3 m. */
    public static final XrReadingRules DEFAULT = new XrReadingRules(1.0f, 0.75f, 3.0f);

    /**
     * Prüft die Grenzen.
     *
     * @param minAngleDegrees Mindestwinkel
     * @param minDistance Mindestabstand
     * @param maxDistance Höchstabstand
     */
    public XrReadingRules {
        if (!(minAngleDegrees > 0 && minAngleDegrees <= 2) || !(minDistance > 0.2f) || !(maxDistance >= minDistance)) {
            throw new IllegalArgumentException("Ungültige Leseregeln");
        }
    }
}
