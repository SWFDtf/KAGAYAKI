package de.swfdtf.graphics;

/**
 * Photometrische Lichtwerte (Lux, Lumen) als lineare HDR-RGB-Intensitäten ({@code #1739}).
 *
 * <p>Die Farbe kommt aus dem Planck-Strahler {@link PlanckBlackbodyColor} für Temperaturen von 1.800 K bis 12.000 K.
 * Die Helligkeit wird über die Lichtausbeute {@value #LUMENS_PER_WATT} lm/W in einen relativen Leuchtdichtewert
 * umgerechnet und per Skalierung exakt auf die gewünschte Luminanz gesetzt. Die Luminanz wird mit den Gewichten
 * von linearem sRGB (D65) gemessen. Die Ergebnisse sind nicht auf 1 normiert, damit Werte wie die Sonne mit
 * 100.000 lx oder eine Kerze mit 12 lm im HDR-Puffer erhalten bleiben.
 */
public final class PhotometricUnits {

    /** Lichtausbeute für monochromatisches Licht bei 555 nm, in lm/W. */
    public static final double LUMENS_PER_WATT = 683.0;

    private static final double LUMA_R = 0.2126;
    private static final double LUMA_G = 0.7152;
    private static final double LUMA_B = 0.0722;

    private PhotometricUnits() {
    }

    /**
     * Lineare RGB-Intensität einer Beleuchtungsstärke auf einer Fläche.
     *
     * @param kelvin Farbtemperatur in Kelvin, {@code 1800..12000}
     * @param lux    Beleuchtungsstärke in lx, größer oder gleich 0
     * @return lineares RGB mit Luminanz {@code lux / 683}
     */
    public static double[] rgbFromLux(double kelvin, double lux) {
        return rgbWithLuminance(kelvin, requireNonNegative(lux, "lux") / LUMENS_PER_WATT);
    }

    /**
     * Lineare RGB-Intensität eines Lichtstroms.
     *
     * @param kelvin Farbtemperatur in Kelvin, {@code 1800..12000}
     * @param lumen  Lichtstrom in lm, größer oder gleich 0
     * @return lineares RGB mit Luminanz {@code lumen / 683}
     */
    public static double[] rgbFromLumen(double kelvin, double lumen) {
        return rgbWithLuminance(kelvin, requireNonNegative(lumen, "lumen") / LUMENS_PER_WATT);
    }

    /**
     * Luminanz einer linearen RGB-Farbe mit den sRGB-Gewichten.
     *
     * @param rgb lineares RGB, Länge 3
     * @return Luminanz
     */
    public static double luminance(double[] rgb) {
        return LUMA_R * rgb[0] + LUMA_G * rgb[1] + LUMA_B * rgb[2];
    }

    private static double[] rgbWithLuminance(double kelvin, double targetLuminance) {
        double[] normalized = PlanckBlackbodyColor.linearRgb(kelvin);
        double scale = targetLuminance / luminance(normalized);
        return new double[] {normalized[0] * scale, normalized[1] * scale, normalized[2] * scale};
    }

    private static double requireNonNegative(double value, String name) {
        if (value < 0.0 || Double.isNaN(value)) {
            throw new IllegalArgumentException(name + " muss >= 0 sein: " + value);
        }
        return value;
    }
}
