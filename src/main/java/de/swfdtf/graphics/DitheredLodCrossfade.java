package de.swfdtf.graphics;

/**
 * Dithered Screen-Door LOD-Crossfade mit stochastischem Bayer-Discard ({@code #1641}).
 *
 * <p>Im Übergangsband um eine LOD-Grenze werden beide benachbarten LOD-Stufen gezeichnet; jedes Fragment gehört
 * <em>genau einer</em> Stufe: Die Stufe A (nah, wird ausgeblendet) behält ein Fragment, wenn der 4×4-Bayer-Schwellwert
 * des Pixels {@code ≥ t} ist, die Stufe B (fern, wird eingeblendet), wenn er {@code < t} ist. Die beiden Masken sind
 * komplementär, es entsteht weder Doppel- noch Lochabdeckung, und weil nichts alpha-geblendet wird, gibt es keine
 * Sortierfehler. Mit wachsendem {@code t} kippen die Pixel einzeln (nie alle gleichzeitig) von A auf B; die
 * Silhouette wandert damit in bis zu 16 Stufen fließend statt in einem Sprung.</p>
 *
 * <p>Der Übergangsparameter {@code t} folgt der Kameradistanz: {@link #select} bestimmt zu einer Distanz und den
 * LOD-Grenzen die beteiligten Stufen und {@code t} (lineare Rampe über das Band {@code ± bandHalfFraction} der
 * Grenze). {@link #FRAGMENT_GLSL} enthält denselben Test für den Fragment-Shader.</p>
 */
public final class DitheredLodCrossfade {

    /** Bayer-Rangfolge 4×4 (Werte {@code 0..15}), Zeile für Zeile. */
    private static final int[] BAYER_4X4 = {
        0, 8, 2, 10,
        12, 4, 14, 6,
        3, 11, 1, 9,
        15, 7, 13, 5
    };

    /** GLSL-Funktion {@code ditherKeep(fragCoord, t, isNear)}: {@code true}, wenn das Fragment bleiben soll. */
    public static final String FRAGMENT_GLSL = """
            const float BAYER4[16] = float[16](0.0, 8.0, 2.0, 10.0, 12.0, 4.0, 14.0, 6.0,
                    3.0, 11.0, 1.0, 9.0, 15.0, 7.0, 13.0, 5.0);
            bool ditherKeep(vec2 fragCoord, float t, bool isNear) {
                ivec2 p = ivec2(fragCoord) & 3;
                float thr = (BAYER4[p.y * 4 + p.x] + 0.5) / 16.0;
                return isNear ? thr >= t : thr < t;
            }
            """;

    private DitheredLodCrossfade() {
    }

    /**
     * Auswahl der zu zeichnenden Stufen.
     *
     * @param lodA nähere (höher aufgelöste) Stufe
     * @param lodB fernere Stufe ({@code = lodA}, wenn kein Übergang läuft)
     * @param t    Übergang {@code 0} (nur A) bis {@code 1} (nur B)
     */
    public record Selection(int lodA, int lodB, double t) {

        /**
         * Gibt an, ob gerade zwei Stufen überblendet werden.
         *
         * @return {@code true} im Übergangsband
         */
        public boolean blending() {
            return lodA != lodB;
        }
    }

    /**
     * Liefert den Bayer-Schwellwert eines Pixels.
     *
     * @param x Pixel-X
     * @param y Pixel-Y
     * @return Schwellwert in {@code (0, 1)}, gleichverteilt über die 16 Pixel einer 4×4-Kachel
     */
    public static double threshold(int x, int y) {
        return (BAYER_4X4[(y & 3) * 4 + (x & 3)] + 0.5) / 16.0;
    }

    /**
     * Entscheidet, ob ein Fragment der <em>nahen</em> Stufe bleibt.
     *
     * @param x Pixel-X
     * @param y Pixel-Y
     * @param t Übergang {@code 0..1}
     * @return {@code true}, wenn behalten
     */
    public static boolean keepNear(int x, int y, double t) {
        return threshold(x, y) >= t;
    }

    /**
     * Entscheidet, ob ein Fragment der <em>fernen</em> Stufe bleibt (komplementär zu {@link #keepNear}).
     *
     * @param x Pixel-X
     * @param y Pixel-Y
     * @param t Übergang {@code 0..1}
     * @return {@code true}, wenn behalten
     */
    public static boolean keepFar(int x, int y, double t) {
        return threshold(x, y) < t;
    }

    /**
     * Wählt zur Distanz die beteiligten LOD-Stufen. Stufe {@code i} gilt zwischen {@code boundaries[i−1]} und
     * {@code boundaries[i]}; um jede Grenze {@code b} läuft das Band {@code [b·(1−f), b·(1+f)]} mit
     * {@code f = bandHalfFraction}.
     *
     * @param distance         Kameradistanz
     * @param boundaries       aufsteigende LOD-Grenzen ({@code n} Grenzen ergeben {@code n+1} Stufen)
     * @param bandHalfFraction halbe Bandbreite relativ zur Grenze ({@code 0 < f < 1}; Bänder dürfen sich nicht
     *                         überlappen)
     * @return Auswahl
     */
    public static Selection select(double distance, double[] boundaries, double bandHalfFraction) {
        for (int i = 0; i < boundaries.length; i++) {
            double b = boundaries[i];
            double lo = b * (1.0 - bandHalfFraction);
            double hi = b * (1.0 + bandHalfFraction);
            if (distance < lo) {
                return new Selection(i, i, 0.0);
            }
            if (distance <= hi) {
                return new Selection(i, i + 1, (distance - lo) / (hi - lo));
            }
        }
        return new Selection(boundaries.length, boundaries.length, 0.0);
    }
}
