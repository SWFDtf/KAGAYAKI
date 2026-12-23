package de.swfdtf.graphics;

/**
 * Alpha-Berechnung für den unsichtbaren Schatten-Catcher im Compositing (Kapitel 4, {@code #1798}).
 *
 * <p>Der Catcher schreibt nur Schatten und Ambient-Occlusion in den Alpha-Kanal. Er ist farblos
 * (Schwarz, Alpha = Schattenstärke), daher ist die Umrechnung von vormultipliziert nach gerade trivial.
 * Der AO-Radius ist endlich: Außerhalb des Radius ist der Beitrag exakt null.</p>
 */
public final class ShadowCatcherAlpha {

    private ShadowCatcherAlpha() {
    }

    /**
     * Schattenalpha aus Licht- und Okklusionsanteil.
     *
     * @param light     Licht am Punkt, 1 bedeutet voll beleuchtet, 0 bedeutet Schatten
     * @param occlusion Ambient-Occlusion am Punkt, 1 bedeutet frei, 0 bedeutet vollständig verdeckt
     * @param strength  Gesamtstärke des Catchers zwischen 0 und 1
     * @return Alpha zwischen 0 und 1
     */
    public static float shadowAlpha(float light, float occlusion, float strength) {
        float s = clamp01(strength);
        float shadow = (1.0f - clamp01(light)) * s;
        float ao = (1.0f - clamp01(occlusion)) * s;
        return Math.max(shadow, ao);
    }

    /**
     * Ambient-Occlusion mit endlichem Radius: {@code (1 - d / r)^2} innerhalb, exakt 0 ab {@code r}.
     *
     * @param distance Abstand zum verdeckenden Körper, nicht negativ
     * @param radius   Radius, positiv
     * @return Okklusion zwischen 0 und 1
     * @throws IllegalArgumentException wenn der Radius nicht positiv ist
     */
    public static float ambientOcclusion(double distance, double radius) {
        if (!(radius > 0.0)) {
            throw new IllegalArgumentException("AO-Radius muss positiv sein: " + radius);
        }
        if (distance >= radius) {
            return 0.0f;
        }
        double t = 1.0 - Math.max(0.0, distance) / radius;
        return (float) (t * t);
    }

    /**
     * Umrechnung eines vormultiplizierten Kanals in gerades Alpha für den PNG-Export.
     *
     * @param premultiplied vormultiplizierter Kanalwert
     * @param alpha         Alpha des Pixels
     * @return gerader Kanalwert, bei Alpha 0 ist das Ergebnis 0
     */
    public static float straightChannel(float premultiplied, float alpha) {
        return alpha <= 0.0f ? 0.0f : Math.min(1.0f, premultiplied / alpha);
    }

    private static float clamp01(float v) {
        return Math.max(0.0f, Math.min(1.0f, v));
    }
}
