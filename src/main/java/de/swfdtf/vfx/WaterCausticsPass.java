package de.swfdtf.vfx;

import java.nio.FloatBuffer;

/**
 * Interaktive 2D-Wasseroberfläche mit Kaustiken auf dem Beckenboden ({@code #1443}).
 *
 * <p>Die Höhe {@code h} folgt der gedämpften Wellengleichung mit isotropem 9-Punkte-Laplace-Operator und
 * reflektierenden Rändern. Licht wird an der Oberfläche um {@code strength · ∇h} versetzt auf den Boden
 * abgebildet; die Helligkeit dort ist {@code 1 / |det J|} dieser Abbildung
 * ({@code J = I + strength · Hesse(h)}), begrenzt auf {@value #MAX_GAIN}. Ruhiges Wasser ergibt exakt 1.
 * Die Auswertung erfolgt je Quellzelle (Näherung für kleine Versätze). {@link #caustics(float[])} ist die
 * CPU-Referenz; denselben Pass als OpenGL-3.3-Fragment-Shader zeichnet
 * {@code de.swfdtf.graphics.GlWaterCausticsRenderer}.</p>
 */
public final class WaterCausticsPass {

    /** Obergrenze der Kaustik-Helligkeit. */
    public static final float MAX_GAIN = 8f;

    private final int width;
    private final int height;
    private final float speedSquared;
    private final float damping;
    private final float strength;
    private float[] current;
    private float[] previous;

    /**
     * Erstellt die Wasseroberfläche (ohne GL-Aufrufe).
     *
     * @param width Zellen in X ({@code >= 3})
     * @param height Zellen in Y ({@code >= 3})
     * @param waveSpeed Wellengeschwindigkeit in Zellen je Schritt ({@code 0 < v <= 0.7}, Stabilität)
     * @param damping Anteil der Bewegung, der je Schritt erhalten bleibt ({@code 0 < d <= 1})
     * @param strength Brechungsstärke (Tiefe mal Brechungsfaktor)
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public WaterCausticsPass(int width, int height, float waveSpeed, float damping, float strength) {
        if (width < 3 || height < 3 || !(waveSpeed > 0f && waveSpeed <= 0.7f)
                || !(damping > 0f && damping <= 1f) || !Float.isFinite(strength)) {
            throw new IllegalArgumentException("Ungültige Wasser-Parameter");
        }
        this.width = width;
        this.height = height;
        this.speedSquared = waveSpeed * waveSpeed;
        this.damping = damping;
        this.strength = strength;
        current = new float[width * height];
        previous = new float[width * height];
    }

    /**
     * Setzt einen Tropfen als gaußförmige Delle.
     *
     * @param x Zentrum X in Zellen
     * @param y Zentrum Y in Zellen
     * @param radius Radius (Standardabweichung) in Zellen
     * @param depth Tiefe der Delle
     */
    public void drop(float x, float y, float radius, float depth) {
        for (int j = 0; j < height; j++) {
            for (int i = 0; i < width; i++) {
                float dx = i - x;
                float dy = j - y;
                float d = depth * (float) Math.exp(-(dx * dx + dy * dy) / (2f * radius * radius));
                current[j * width + i] -= d;
                previous[j * width + i] -= d;
            }
        }
    }

    /** Rechnet einen Wellenschritt. */
    public void step() {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float c = h(x, y);
                float laplace = (4f * (h(x - 1, y) + h(x + 1, y) + h(x, y - 1) + h(x, y + 1))
                        + h(x - 1, y - 1) + h(x + 1, y - 1) + h(x - 1, y + 1) + h(x + 1, y + 1) - 20f * c) / 6f;
                int i = y * width + x;
                previous[i] = c + damping * (c - previous[i]) + speedSquared * laplace;
            }
        }
        float[] swap = current;
        current = previous;
        previous = swap;
    }

    /**
     * Höhe an einer Zelle (außerhalb liegende Koordinaten werden an den Rand geklemmt).
     *
     * @param x Spalte
     * @param y Zeile
     * @return Höhe relativ zur Ruhelage
     */
    public float h(int x, int y) {
        return current[Math.max(0, Math.min(height - 1, y)) * width + Math.max(0, Math.min(width - 1, x))];
    }

    /**
     * Berechnet die Boden-Helligkeit je Zelle (CPU-Referenz).
     *
     * @param out Ziel mit {@code width · height} Werten
     */
    public void caustics(float[] out) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float c = h(x, y);
                float hxx = h(x + 1, y) - 2f * c + h(x - 1, y);
                float hyy = h(x, y + 1) - 2f * c + h(x, y - 1);
                float hxy = 0.25f * (h(x + 1, y + 1) - h(x - 1, y + 1) - h(x + 1, y - 1) + h(x - 1, y - 1));
                float det = (1f + strength * hxx) * (1f + strength * hyy) - strength * strength * hxy * hxy;
                out[y * width + x] = 1f / Math.max(Math.abs(det), 1f / MAX_GAIN);
            }
        }
    }

    /**
     * Gitterbreite.
     *
     * @return Zellen in X
     */
    public int width() {
        return width;
    }

    /**
     * Gitterhöhe.
     *
     * @return Zellen in Y
     */
    public int height() {
        return height;
    }

    /**
     * Brechungsstärke.
     *
     * @return Stärke
     */
    public float strength() {
        return strength;
    }

    /**
     * Kopiert das Höhenfeld zeilenweise (für den Textur-Upload).
     *
     * @param out Ziel mit {@code width · height} freien Werten
     */
    public void copyHeights(FloatBuffer out) {
        out.put(current);
    }
}
