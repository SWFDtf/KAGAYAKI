package de.swfdtf.graphics;

/**
 * Histogramm, Falschfarben-Belichtung und Clipping-Erkennung für das Artist-Vorschaufenster (Kapitel 4, {@code #1778}).
 *
 * <p>Arbeitet auf linearen Luminanzwerten vor dem Tone-Mapping, etwa aus einem RGBA16F-Puffer. Ein Wert von
 * {@code 1.0} entspricht 100 % IRE und gilt noch nicht als Clipping. Erst strikt darüber ist ein Pixel
 * überbelichtet und wird leuchtend rot dargestellt.</p>
 */
public final class ExposureMonitor {

    /** Schwelle für Weiß-Clipping in linearer Luminanz (100 % IRE). */
    public static final float CLIP_LEVEL = 1.0f;

    /** Anzahl der IRE-Histogrammklassen von 0 bis 100 Prozent. */
    public static final int HISTOGRAM_BINS = 101;

    /** Leuchtendes Rot für Weiß-Clipping (ARGB). */
    public static final int CLIP_ARGB = 0xFFFF1F1F;

    private static final int BLACK_CLIP_ARGB = 0xFF4B1E8C;
    private static final int SHADOW_ARGB = 0xFF2F6BE0;
    private static final int MIDTONE_ARGB = 0xFF3FA65A;
    private static final int HIGHLIGHT_ARGB = 0xFFF2C94C;
    private static final int NAN_ARGB = 0xFF000000;

    private ExposureMonitor() {
    }

    /**
     * Falschfarbe für eine lineare Luminanz.
     *
     * <p>Zonen: unter 5 % Violett (Schwarz-Clipping), bis 40 % Blau, bis 60 % Grün (mittleres Grau),
     * bis 100 % Gelb (helle Lichter), darüber leuchtendes Rot.</p>
     *
     * @param linearLuminance lineare Luminanz, 1.0 entspricht 100 % IRE
     * @return ARGB-Farbe
     */
    public static int falseColor(float linearLuminance) {
        if (Float.isNaN(linearLuminance)) {
            return NAN_ARGB;
        }
        if (linearLuminance > CLIP_LEVEL) {
            return CLIP_ARGB;
        }
        float ire = linearLuminance * 100.0f;
        if (ire < 5.0f) {
            return BLACK_CLIP_ARGB;
        }
        if (ire < 40.0f) {
            return SHADOW_ARGB;
        }
        if (ire < 60.0f) {
            return MIDTONE_ARGB;
        }
        return HIGHLIGHT_ARGB;
    }

    /**
     * Histogramm in 101 IRE-Klassen. Werte über 100 % und NaN fallen nicht in die Klassen; Clipping zählt
     * {@link #clippedCount(float[])}.
     *
     * @param luminance lineare Luminanzwerte
     * @return Anzahl der Pixel je Klasse
     */
    public static int[] histogram(float[] luminance) {
        int[] bins = new int[HISTOGRAM_BINS];
        for (float v : luminance) {
            if (Float.isNaN(v) || v < 0.0f || v > CLIP_LEVEL) {
                continue;
            }
            bins[Math.round(v * 100.0f)]++;
        }
        return bins;
    }

    /**
     * Anzahl der Pixel strikt über {@link #CLIP_LEVEL}.
     *
     * @param luminance lineare Luminanzwerte
     * @return Clipping-Pixel
     */
    public static int clippedCount(float[] luminance) {
        int count = 0;
        for (float v : luminance) {
            if (v > CLIP_LEVEL) {
                count++;
            }
        }
        return count;
    }
}
