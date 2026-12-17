package de.swfdtf.xr;

/**
 * Komforteinstellungen für XR ({@code #6031}).
 *
 * @param vignette Bewegungsvignette aktiv
 * @param vignetteHalfAngleDegrees sichtbarer halber Öffnungswinkel während Kamerabewegung, {@code [10, 60]}
 * @param snapTurn Ruckdrehung statt fließender Drehung
 * @param snapAngleDegrees Schrittweite der Ruckdrehung, {@code [5, 90]}
 * @param motionReduction unterdrückt Kamerawackeln und Kopfwippen der künstlichen Kamera
 * @param horizonLock künstliche Kamera kippt und rollt nicht, zusätzlich wird eine feste Horizontlinie gezeigt
 */
public record XrComfortSettings(boolean vignette, float vignetteHalfAngleDegrees, boolean snapTurn,
        float snapAngleDegrees, boolean motionReduction, boolean horizonLock) {

    /** Alle Hilfen aus, Standardwerte 30° Vignette und 30° Drehschritt. */
    public static final XrComfortSettings OFF = new XrComfortSettings(false, 30, false, 30, false, false);

    /**
     * Prüft die Winkel.
     *
     * @param vignette Vignette
     * @param vignetteHalfAngleDegrees Öffnungswinkel
     * @param snapTurn Ruckdrehung
     * @param snapAngleDegrees Drehschritt
     * @param motionReduction Bewegungsreduktion
     * @param horizonLock Horizont
     */
    public XrComfortSettings {
        if (!(vignetteHalfAngleDegrees >= 10 && vignetteHalfAngleDegrees <= 60)
                || !(snapAngleDegrees >= 5 && snapAngleDegrees <= 90)) {
            throw new IllegalArgumentException("Komfortwinkel außerhalb des Bereichs");
        }
    }
}
