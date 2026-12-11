package de.swfdtf.vfx;

import java.util.List;

/**
 * Stückweise linearer Farbverlauf über die normierte Lebenszeit ({@code #4845}).
 *
 * @param stops Stützstellen mit streng aufsteigender Zeit (mindestens eine)
 */
public record ColorGradient(List<Stop> stops) {

    /**
     * Stützstelle.
     *
     * @param time normierte Lebenszeit {@code 0..1}
     * @param r Rot
     * @param g Grün
     * @param b Blau
     * @param a Deckkraft
     */
    public record Stop(float time, float r, float g, float b, float a) {
    }

    /**
     * Prüft die Stützstellen.
     *
     * @param stops Stützstellen
     */
    public ColorGradient {
        stops = List.copyOf(stops);
        if (stops.isEmpty()) {
            throw new IllegalArgumentException("Gradient ohne Stützstellen");
        }
        float previous = -1f;
        for (Stop s : stops) {
            if (!(s.time() > previous) || s.time() > 1f) {
                throw new IllegalArgumentException("Zeiten müssen in 0..1 streng aufsteigen");
            }
            previous = s.time();
        }
    }

    /**
     * Wertet den Verlauf aus (außerhalb der Stützstellen gilt die erste bzw. letzte Farbe).
     *
     * @param t normierte Lebenszeit
     * @param out Ziel
     * @param offset Startindex für {@code r g b a}
     */
    public void evaluate(float t, float[] out, int offset) {
        Stop lower = stops.get(0);
        Stop upper = lower;
        for (int i = 1; i < stops.size() && t > upper.time(); i++) {
            lower = upper;
            upper = stops.get(i);
        }
        float span = upper.time() - lower.time();
        float f = span > 0f ? Math.max(0f, Math.min(1f, (t - lower.time()) / span)) : 0f;
        out[offset] = lower.r() + (upper.r() - lower.r()) * f;
        out[offset + 1] = lower.g() + (upper.g() - lower.g()) * f;
        out[offset + 2] = lower.b() + (upper.b() - lower.b()) * f;
        out[offset + 3] = lower.a() + (upper.a() - lower.a()) * f;
    }
}
