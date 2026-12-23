package de.swfdtf.graphics;

/**
 * Prozedurale Blendenflecken ohne Sprite-Platzierung ({@code #1766}, CPU-Modell): Die Sichtbarkeit der Flares
 * ist proportional zum Anteil unverdeckter Licht-Pixel im Tiefenpuffer; Geisterpositionen liegen auf der
 * Achse Lichtquelle–Bildmitte.
 */
public final class LensFlareVisibility {

    private LensFlareVisibility() {
    }

    /**
     * Berechnet den Anteil der Licht-Pixel, die nicht vom Szenen-Tiefenpuffer verdeckt werden.
     * Ein Licht-Pixel ist unverdeckt, wenn seine Tiefe kleiner oder gleich der Szenentiefe ist (näher oder gleich).
     *
     * @param lightMask   {@code true} für Pixel, die eine Lichtquelle zeigen
     * @param lightDepth  Tiefe der Lichtquelle je Pixel (gleiche Länge wie {@code lightMask})
     * @param sceneDepth  Tiefe der Szene je Pixel (gleiche Länge wie {@code lightMask})
     * @return Anteil unverdeckter Licht-Pixel in {@code [0, 1]}; {@code 0} wenn keine Lichtquelle sichtbar ist
     * @throws IllegalArgumentException wenn die Arrays unterschiedlich lang sind
     */
    public static double unoccludedFraction(boolean[] lightMask, float[] lightDepth, float[] sceneDepth) {
        if (lightMask.length != lightDepth.length || lightMask.length != sceneDepth.length) {
            throw new IllegalArgumentException("Arrays müssen gleich lang sein");
        }
        int lightPixels = 0;
        int unoccluded = 0;
        for (int i = 0; i < lightMask.length; i++) {
            if (!lightMask[i]) {
                continue;
            }
            lightPixels++;
            if (lightDepth[i] <= sceneDepth[i]) {
                unoccluded++;
            }
        }
        return lightPixels == 0 ? 0.0 : unoccluded / (double) lightPixels;
    }

    /**
     * Skaliert die Flare-Deckkraft proportional zur unverdeckten Fläche.
     *
     * @param unoccludedFraction Anteil aus {@link #unoccludedFraction(boolean[], float[], float[])}
     * @param maxAlpha           Deckkraft bei voll sichtbarer Lichtquelle in {@code [0, 1]}
     * @return Flare-Deckkraft in {@code [0, maxAlpha]}
     */
    public static double flareAlpha(double unoccludedFraction, double maxAlpha) {
        return Math.clamp(unoccludedFraction, 0.0, 1.0) * Math.clamp(maxAlpha, 0.0, 1.0);
    }

    /**
     * Berechnet Geisterpositionen entlang der Achse Lichtquelle–Bildmitte, ohne manuelle Platzierung.
     * Geist {@code k} (ab 0) liegt bei {@code center + (center - light) * factor(k)},
     * mit {@code factor(k) = 0.5 + 0.35 k}.
     *
     * @param lightX  Lichtquelle X in Pixeln
     * @param lightY  Lichtquelle Y in Pixeln
     * @param centerX Bildmitte X in Pixeln
     * @param centerY Bildmitte Y in Pixeln
     * @param count   Anzahl der Geister ({@code >= 0})
     * @return Array aus {@code [x, y]}-Paaren
     * @throws IllegalArgumentException wenn {@code count} negativ ist
     */
    public static double[][] ghostPositions(double lightX, double lightY, double centerX, double centerY, int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count must be >= 0, was: " + count);
        }
        double[][] out = new double[count][2];
        double dx = centerX - lightX;
        double dy = centerY - lightY;
        for (int k = 0; k < count; k++) {
            double factor = 0.5 + 0.35 * k;
            out[k][0] = centerX + dx * factor;
            out[k][1] = centerY + dy * factor;
        }
        return out;
    }
}
