package de.swfdtf.vfx;

import java.util.Random;

/**
 * Prozeduraler Blitz zwischen zwei Ankerpunkten mit Midpoint-Displacement und HDR-Halo ({@code #1477}).
 *
 * <p>Die Mittellinie entsteht rekursiv: Jeder Teilabschnitt erhält seinen Mittelpunkt, der senkrecht zur Strecke
 * um eine Zufallsgröße verschoben wird. Die Amplitude halbiert sich je Stufe. Anfangs- und Endpunkt bleiben exakt
 * erhalten, und alle Punkte liegen höchstens {@code 2 · amplitude} neben der Verbindungsstrecke, sodass kein
 * Überhang entsteht. {@link #rasterizeHdr} zeichnet einen harten Kern (Helligkeit {@code 1 + haloGain}) und einen
 * weichen Halo (Gauß-Abfall, Helligkeit bis {@code haloGain}) als HDR-Intensität. Die Klasse ist zustandslos.</p>
 */
public final class LightningArcVfx {

    private LightningArcVfx() {
    }

    /**
     * Erzeugt die Blitz-Mittellinie.
     *
     * @param x0 Startpunkt X
     * @param y0 Startpunkt Y
     * @param x1 Endpunkt X
     * @param y1 Endpunkt Y
     * @param amplitude Versatz der ersten Stufe ({@code >= 0})
     * @param depth Rekursionstiefe ({@code 0..16}); ergibt {@code 2^depth} Teilstrecken
     * @param seed Seed für die Verschiebungen
     * @return Paare {@code (x, y)} vom Start zum Ende, Länge {@code 2 * (2^depth + 1)}
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public static float[] generate(float x0, float y0, float x1, float y1, float amplitude, int depth, long seed) {
        if (depth < 0 || depth > 16 || !(amplitude >= 0f) || !Float.isFinite(amplitude)) {
            throw new IllegalArgumentException("Ungültige Blitz-Parameter");
        }
        int segments = 1 << depth;
        float[] pts = new float[2 * (segments + 1)];
        pts[0] = x0;
        pts[1] = y0;
        pts[2 * segments] = x1;
        pts[2 * segments + 1] = y1;
        Random random = new Random(seed);
        for (int level = 0; level < depth; level++) {
            int step = segments >> level;
            int half = step / 2;
            float amp = amplitude / (1 << level);
            for (int i = 0; i < segments; i += step) {
                int a = i;
                int b = i + step;
                int m = i + half;
                float ax = pts[2 * a];
                float ay = pts[2 * a + 1];
                float bx = pts[2 * b];
                float by = pts[2 * b + 1];
                float dx = bx - ax;
                float dy = by - ay;
                float len = (float) Math.hypot(dx, dy);
                float nx = len == 0f ? 0f : -dy / len;
                float ny = len == 0f ? 0f : dx / len;
                float off = (2f * random.nextFloat() - 1f) * amp;
                pts[2 * m] = 0.5f * (ax + bx) + nx * off;
                pts[2 * m + 1] = 0.5f * (ay + by) + ny * off;
            }
        }
        return pts;
    }

    /**
     * Zeichnet Kern und Halo des Blitzes als HDR-Intensität in einen Puffer.
     *
     * @param polyline Mittellinie aus {@link #generate}, mindestens zwei Punkte
     * @param coreRadius Radius des harten Kerns in Pixeln ({@code >= 0})
     * @param haloRadius Halbwertsradius des Halos in Pixeln ({@code > 0})
     * @param haloGain Helligkeit des Halos im Zentrum ({@code >= 0})
     * @param width Breite des Puffers
     * @param height Höhe des Puffers
     * @param out Intensitäten, Länge {@code width * height}; wird vorher auf 0 gesetzt
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public static void rasterizeHdr(float[] polyline, float coreRadius, float haloRadius, float haloGain,
                                    int width, int height, float[] out) {
        if (polyline.length < 4 || polyline.length % 2 != 0 || !(coreRadius >= 0f) || !(haloRadius > 0f)
                || !(haloGain >= 0f) || out.length != width * height) {
            throw new IllegalArgumentException("Ungültige Raster-Parameter");
        }
        java.util.Arrays.fill(out, 0f);
        float reach = coreRadius + 3f * haloRadius;
        for (int s = 0; s + 3 < polyline.length; s += 2) {
            float ax = polyline[s];
            float ay = polyline[s + 1];
            float bx = polyline[s + 2];
            float by = polyline[s + 3];
            int steps = Math.max(1, (int) Math.ceil(Math.hypot(bx - ax, by - ay) * 2));
            for (int k = 0; k <= steps; k++) {
                float t = k / (float) steps;
                float cx = ax + (bx - ax) * t;
                float cy = ay + (by - ay) * t;
                int minX = Math.max(0, (int) Math.floor(cx - reach));
                int maxX = Math.min(width - 1, (int) Math.ceil(cx + reach));
                int minY = Math.max(0, (int) Math.floor(cy - reach));
                int maxY = Math.min(height - 1, (int) Math.ceil(cy + reach));
                for (int y = minY; y <= maxY; y++) {
                    for (int x = minX; x <= maxX; x++) {
                        float d = (float) Math.hypot(x + 0.5f - cx, y + 0.5f - cy);
                        float value = 0f;
                        if (d <= coreRadius) {
                            value = 1f + haloGain;
                        } else {
                            float q = (d - coreRadius) / haloRadius;
                            value = haloGain * (float) Math.exp(-q * q);
                        }
                        int p = y * width + x;
                        out[p] = Math.max(out[p], value);
                    }
                }
            }
        }
    }
}
