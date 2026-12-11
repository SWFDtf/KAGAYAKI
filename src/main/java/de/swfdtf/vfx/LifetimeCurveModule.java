package de.swfdtf.vfx;

import java.util.Objects;

/**
 * Partikelattribute über die Lebenszeit ({@code #4845}): Farbe als Gradient, Größe, Rotation und Geschwindigkeit
 * als Bezier-Kurven. Jedes Attribut hat einen Zufallsbereich aus zwei Kurven; jedes Partikel zieht beim Entstehen
 * einen festen Mischwert {@code 0..1} zwischen {@code min} und {@code max}.
 *
 * @param color Farbe (ersetzt Start-/Endfarbe des Emitters)
 * @param size Faktor auf die Startgröße
 * @param rotation Drehwinkel in Radiant
 * @param speed Faktor auf die Geschwindigkeit bei der Positionsintegration
 */
public record LifetimeCurveModule(ColorRange color, Range size, Range rotation, Range speed) {

    /**
     * Zufallsbereich zweier Kurven.
     *
     * @param min Kurve bei Mischwert 0
     * @param max Kurve bei Mischwert 1
     */
    public record Range(BezierCurve min, BezierCurve max) {
        /**
         * Prüft die Kurven.
         *
         * @param min untere Kurve
         * @param max obere Kurve
         */
        public Range {
            Objects.requireNonNull(min, "min");
            Objects.requireNonNull(max, "max");
        }

        /**
         * Bereich ohne Streuung.
         *
         * @param curve Kurve
         * @return Bereich
         */
        public static Range of(BezierCurve curve) {
            return new Range(curve, curve);
        }

        /**
         * Wertet den Bereich aus.
         *
         * @param t normierte Lebenszeit
         * @param blend Mischwert des Partikels
         * @return Wert
         */
        public float evaluate(float t, float blend) {
            float a = min.evaluate(t);
            return a + (max.evaluate(t) - a) * blend;
        }
    }

    /**
     * Zufallsbereich zweier Gradienten.
     *
     * @param min Gradient bei Mischwert 0
     * @param max Gradient bei Mischwert 1
     */
    public record ColorRange(ColorGradient min, ColorGradient max) {
        /**
         * Prüft die Gradienten.
         *
         * @param min unterer Gradient
         * @param max oberer Gradient
         */
        public ColorRange {
            Objects.requireNonNull(min, "min");
            Objects.requireNonNull(max, "max");
        }

        /**
         * Bereich ohne Streuung.
         *
         * @param gradient Gradient
         * @return Bereich
         */
        public static ColorRange of(ColorGradient gradient) {
            return new ColorRange(gradient, gradient);
        }
    }

    /**
     * Prüft die Bestandteile.
     *
     * @param color Farbe
     * @param size Größe
     * @param rotation Rotation
     * @param speed Geschwindigkeit
     */
    public LifetimeCurveModule {
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(size, "size");
        Objects.requireNonNull(rotation, "rotation");
        Objects.requireNonNull(speed, "speed");
    }

    /**
     * Wertet die Farbe eines Partikels aus.
     *
     * @param t normierte Lebenszeit
     * @param blend Mischwert des Partikels
     * @param out Ziel für {@code r g b a}
     * @param offset Startindex
     * @param scratch Hilfspuffer der Länge 4
     */
    public void color(float t, float blend, float[] out, int offset, float[] scratch) {
        color.min().evaluate(t, out, offset);
        if (color.max() != color.min()) {
            color.max().evaluate(t, scratch, 0);
            for (int k = 0; k < 4; k++) {
                out[offset + k] += (scratch[k] - out[offset + k]) * blend;
            }
        }
    }
}
