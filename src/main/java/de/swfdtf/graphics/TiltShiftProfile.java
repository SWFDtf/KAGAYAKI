package de.swfdtf.graphics;

/**
 * Stufenlos einstellbares Tilt-Shift-Profil ({@code #1764}): Fokusband-Winkel, Bandbreite und Sättigungs-Boost.
 * Alle Werte sind kontinuierlich; {@link #lerp(TiltShiftProfile, double)} interpoliert zwischen zwei Profilen.
 *
 * @param angleRadians  Winkel der Fokuslinie im Bildschirmraum (Bogenmaß, beliebig, wird nicht geklemmt)
 * @param bandHalfWidth halbe Breite des scharfen Bandes in Pixeln, geklemmt auf {@code [MIN_BAND, MAX_BAND]}
 * @param saturation    Sättigungsfaktor, geklemmt auf {@code [MIN_SATURATION, MAX_SATURATION]}
 */
public record TiltShiftProfile(double angleRadians, double bandHalfWidth, double saturation) {

    /** Kleinste zulässige halbe Bandbreite in Pixeln. */
    public static final double MIN_BAND = 0.5;

    /** Größte zulässige halbe Bandbreite in Pixeln. */
    public static final double MAX_BAND = 512.0;

    /** Kleinster zulässiger Sättigungsfaktor (0 = Graustufen). */
    public static final double MIN_SATURATION = 0.0;

    /** Größter zulässiger Sättigungsfaktor. */
    public static final double MAX_SATURATION = 3.0;

    /**
     * Erzeugt ein Profil und klemmt Bandbreite und Sättigung auf ihre Grenzen.
     *
     * @throws IllegalArgumentException wenn ein Wert nicht endlich ist
     */
    public TiltShiftProfile {
        requireFinite(angleRadians, "angleRadians");
        requireFinite(bandHalfWidth, "bandHalfWidth");
        requireFinite(saturation, "saturation");
        bandHalfWidth = Math.clamp(bandHalfWidth, MIN_BAND, MAX_BAND);
        saturation = Math.clamp(saturation, MIN_SATURATION, MAX_SATURATION);
    }

    /**
     * Interpoliert linear zwischen zwei Profilen; {@code t} wird auf {@code [0, 1]} geklemmt.
     *
     * @param other Zielprofil für {@code t = 1}
     * @param t     Interpolationsfaktor
     * @return interpoliertes Profil
     * @throws IllegalArgumentException wenn {@code t} nicht endlich ist
     */
    public TiltShiftProfile lerp(TiltShiftProfile other, double t) {
        requireFinite(t, "t");
        double k = Math.clamp(t, 0.0, 1.0);
        return new TiltShiftProfile(
                angleRadians + (other.angleRadians - angleRadians) * k,
                bandHalfWidth + (other.bandHalfWidth - bandHalfWidth) * k,
                saturation + (other.saturation - saturation) * k);
    }

    /**
     * Schreibt dieses Profil in einen Tilt-Shift-Pass.
     *
     * @param pass    Ziel-Pass
     * @param centerX Fokuszentrum X in Pixeln
     * @param centerY Fokuszentrum Y in Pixeln
     */
    public void applyTo(TiltShiftDofPass pass, double centerX, double centerY) {
        pass.setFocus(centerX, centerY, angleRadians, bandHalfWidth);
        pass.setSaturation(saturation);
    }

    private static void requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite, was: " + value);
        }
    }
}
