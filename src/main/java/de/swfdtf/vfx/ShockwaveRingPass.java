package de.swfdtf.vfx;

/**
 * Hit-Stop- und Radial-Schockwellen-Ring mit Brechung und chromatischer Aberration ({@code #1479}).
 *
 * <p>Der Ring startet im Zentrum und wächst mit einer Ease-Out-Kurve bis {@code maxRadius} am Ende der
 * Effektdauer. Die Intensität fällt quadratisch auf 0 ab und ist am Ende der Dauer exakt {@code 0.0f}. Jeder
 * Pixel im Ringband wird entlang der Radialrichtung verschoben. Die Farbkanäle R, G und B verschieben sich dabei
 * unterschiedlich stark, das ergibt die chromatische Aberration. Der Hintergrund ist RGBA mit vier Floats je
 * Pixel. Das Abtasten erfolgt nächstgelegen mit Randklemmung. Die Klasse ist zustandslos.</p>
 */
public final class ShockwaveRingPass {

    /** Verschiebung in Pixeln bei voller Intensität im Ringzentrum. */
    private static final float DISPLACEMENT = 6f;
    /** Zusätzlicher Verschiebungsanteil für Rot und Blau, relativ zu Grün. */
    private static final float ABERRATION = 0.15f;

    private final float duration;
    private final float maxRadius;
    private final float ringWidth;
    private final float strength;

    /**
     * Erstellt den Ring.
     *
     * @param duration Effektdauer in Sekunden ({@code > 0})
     * @param maxRadius Endradius in Pixeln ({@code > 0})
     * @param ringWidth Halbe Breite des Ringbandes in Pixeln ({@code > 0})
     * @param strength Intensität im Start ({@code 0..1})
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public ShockwaveRingPass(float duration, float maxRadius, float ringWidth, float strength) {
        if (!(duration > 0f) || !(maxRadius > 0f) || !(ringWidth > 0f) || !(strength >= 0f && strength <= 1f)) {
            throw new IllegalArgumentException("Ungültige Schockwellen-Parameter");
        }
        this.duration = duration;
        this.maxRadius = maxRadius;
        this.ringWidth = ringWidth;
        this.strength = strength;
    }

    /**
     * Liefert den Ringradius zum Zeitpunkt.
     *
     * @param t Zeit seit Start in Sekunden
     * @return Radius in Pixeln; am Ende {@code maxRadius}
     */
    public float radiusAt(float t) {
        float u = clamp01(t / duration);
        return maxRadius * (1f - (1f - u) * (1f - u));
    }

    /**
     * Liefert die Intensität zum Zeitpunkt.
     *
     * @param t Zeit seit Start in Sekunden
     * @return Intensität; exakt {@code 0.0f} ab Ende der Dauer
     */
    public float intensityAt(float t) {
        if (t >= duration) {
            return 0f;
        }
        float u = clamp01(t / duration);
        return strength * (1f - u) * (1f - u);
    }

    /**
     * Wendet den Ring auf ein Bild an.
     *
     * @param src RGBA-Eingabe, vier Floats je Pixel, Länge {@code width * height * 4}
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param cx Zentrum X in Pixeln
     * @param cy Zentrum Y in Pixeln
     * @param t Zeit seit Start in Sekunden
     * @param out Ziel derselben Länge wie {@code src}
     * @throws IllegalArgumentException bei falschen Längen
     */
    public void apply(float[] src, int width, int height, float cx, float cy, float t, float[] out) {
        if (width <= 0 || height <= 0 || src.length != width * height * 4 || out.length != src.length) {
            throw new IllegalArgumentException("Puffergrößen passen nicht zur Bildgröße");
        }
        float intensity = intensityAt(t);
        if (intensity == 0f) {
            System.arraycopy(src, 0, out, 0, src.length);
            return;
        }
        float r = radiusAt(t);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float dx = x + 0.5f - cx;
                float dy = y + 0.5f - cy;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                float q = (d - r) / ringWidth;
                float band = (float) Math.exp(-q * q) * intensity;
                float ux = d > 0f ? dx / d : 0f;
                float uy = d > 0f ? dy / d : 0f;
                int p = (y * width + x) * 4;
                for (int c = 0; c < 3; c++) {
                    float scale = c == 0 ? 1f + ABERRATION : c == 2 ? 1f - ABERRATION : 1f;
                    float off = DISPLACEMENT * band * scale;
                    int sx = clampIndex(Math.round(x + ux * off), width);
                    int sy = clampIndex(Math.round(y + uy * off), height);
                    out[p + c] = src[(sy * width + sx) * 4 + c];
                }
                out[p + 3] = src[p + 3];
            }
        }
    }

    private static float clamp01(float v) {
        return Math.min(1f, Math.max(0f, v));
    }

    private static int clampIndex(int v, int size) {
        return Math.min(size - 1, Math.max(0, v));
    }
}
