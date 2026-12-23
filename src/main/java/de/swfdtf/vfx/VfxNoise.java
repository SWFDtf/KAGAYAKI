package de.swfdtf.vfx;

/**
 * Deterministisches Wert-Rauschen und Fraktal-Rauschen (fBm) für die prozeduralen Effekte des Pakets.
 *
 * <p>Alle Funktionen sind zustandslos und liefern für dieselbe Eingabe immer denselben Wert; die Gitterwerte
 * stammen aus einem ganzzahligen Hash. Ergebnisse liegen in {@code [0, 1]}.</p>
 */
final class VfxNoise {

    private VfxNoise() {
    }

    /**
     * Ganzzahliger Hash eines Gitterpunkts auf einen Wert in {@code [0, 1)}.
     *
     * @param ix Gitterkoordinate X
     * @param iy Gitterkoordinate Y
     * @param seed Zusatzwert zur Trennung von Rauschfeldern
     * @return Hashwert in {@code [0, 1)}
     */
    static float hash(int ix, int iy, int seed) {
        int h = ix * 374761393 + iy * 668265263 + seed * 982451653;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0x7fffffff) / 2147483648f;
    }

    /**
     * Wert-Rauschen an einer Stelle mit kubischer Interpolation.
     *
     * @param x X-Koordinate
     * @param y Y-Koordinate
     * @param seed Feld-Seed
     * @return Rauschwert in {@code [0, 1]}
     */
    static float value(float x, float y, int seed) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        float fx = smooth(x - x0);
        float fy = smooth(y - y0);
        float top = lerp(hash(x0, y0, seed), hash(x0 + 1, y0, seed), fx);
        float bottom = lerp(hash(x0, y0 + 1, seed), hash(x0 + 1, y0 + 1, seed), fx);
        return lerp(top, bottom, fy);
    }

    /**
     * Fraktales Rauschen aus vier Oktaven.
     *
     * @param x X-Koordinate
     * @param y Y-Koordinate
     * @param seed Feld-Seed
     * @return Wert in {@code [0, 1]}
     */
    static float fbm(float x, float y, int seed) {
        float sum = 0f;
        float amp = 0.5f;
        float norm = 0f;
        float fx = x;
        float fy = y;
        for (int octave = 0; octave < 4; octave++) {
            sum += amp * value(fx, fy, seed + octave);
            norm += amp;
            amp *= 0.5f;
            fx *= 2f;
            fy *= 2f;
        }
        return sum / norm;
    }

    private static float smooth(float t) {
        return t * t * (3f - 2f * t);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
