package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Schichtweise geraymarchter 2D-Nebel mit Perlin-artigem Scroll und lokaler Lichtfärbung ({@code #1547}).
 *
 * <p>Jede Schicht trägt eine Dichte aus fraktalem Wert-Rauschen ({@link VfxNoise#fbm}), die mit der Zeit
 * horizontal verschoben wird. Der Nebel wird von der nächsten zur fernsten Schicht durchlaufen: je Schicht wird
 * Streulicht {@code T · (1 − e^(−σ))} mit der Streufarbe dieser Schicht addiert und {@code T} mit {@code e^(−σ)}
 * multipliziert. Die Streufarbe mischt die Grundfarbe {@code (0.35, 0.5, 0.9)} mit jeder Punktlichtfarbe nach
 * {@code a = Σ Intensität / (1 + (Abstand / Radius)²)}, begrenzt auf {@code [0, 1]}. Der Abstand enthält den
 * Schichtabstand, fernere Schichten werden also schwächer gefärbt. {@link #render(float[])} ist die CPU-Referenz;
 * ein GPU-Pfad ist nicht Teil dieser Klasse.</p>
 */
public final class LayeredFogVolume {

    /** Schichtabstand in Pixeln für die Lichtdistanz. */
    public static final float LAYER_SPACING = 2f;

    private static final float[] BASE_FOG = {0.35f, 0.5f, 0.9f};
    private static final float NOISE_SCALE = 0.15f;
    private static final float SCROLL_SPEED = 0.2f;

    private final int width;
    private final int height;
    private final int layers;
    private final List<Light> lights = new ArrayList<>();
    private float time;

    /**
     * Ein Punktlicht in der Ebene der Schicht 0.
     *
     * @param x X-Position in Pixeln
     * @param y Y-Position in Pixeln
     * @param r Rotanteil der Lichtfarbe
     * @param g Grünanteil der Lichtfarbe
     * @param b Blauanteil der Lichtfarbe
     * @param radius Reichweite ({@code > 0})
     * @param intensity Stärke ({@code >= 0})
     */
    public record Light(float x, float y, float r, float g, float b, float radius, float intensity) {

        /**
         * Prüft die Wertebereiche.
         *
         * @throws IllegalArgumentException bei nicht endlichen Werten, {@code radius <= 0} oder {@code intensity < 0}
         */
        public Light {
            if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(r) || !Float.isFinite(g)
                    || !Float.isFinite(b) || !Float.isFinite(radius) || !Float.isFinite(intensity)) {
                throw new IllegalArgumentException("Licht-Werte müssen endlich sein");
            }
            if (!(radius > 0f) || intensity < 0f) {
                throw new IllegalArgumentException("radius > 0 und intensity >= 0 verlangt");
            }
        }
    }

    /**
     * Erstellt den Nebelkörper.
     *
     * @param width Breite in Pixeln ({@code >= 1})
     * @param height Höhe in Pixeln ({@code >= 1})
     * @param layers Anzahl der Schichten ({@code >= 1})
     * @throws IllegalArgumentException bei ungültigen Größen
     */
    public LayeredFogVolume(int width, int height, int layers) {
        if (width < 1 || height < 1 || layers < 1) {
            throw new IllegalArgumentException("Größen müssen >= 1 sein");
        }
        this.width = width;
        this.height = height;
        this.layers = layers;
    }

    /**
     * Fügt ein Punktlicht hinzu.
     *
     * @param light Licht
     * @throws NullPointerException bei {@code light == null}
     */
    public void addLight(Light light) {
        lights.add(Objects.requireNonNull(light, "light"));
    }

    /**
     * Setzt die Zeit für den Scroll des Rauschens.
     *
     * @param seconds Zeit in Sekunden ({@code >= 0})
     * @throws IllegalArgumentException bei negativer oder nicht endlicher Zeit
     */
    public void setTime(float seconds) {
        if (!(seconds >= 0f) || !Float.isFinite(seconds)) {
            throw new IllegalArgumentException("Zeit muss endlich und >= 0 sein");
        }
        this.time = seconds;
    }

    /**
     * Rendert den Nebel als lineare RGB-Werte.
     *
     * @param rgbOut Ziel mit mindestens {@code 3 · width · height} Werten, zeilenweise
     * @throws IllegalArgumentException bei zu kleinem Ziel
     */
    public void render(float[] rgbOut) {
        if (rgbOut.length < 3 * width * height) {
            throw new IllegalArgumentException("Ziel zu klein");
        }
        float[] color = new float[3];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float transmittance = 1f;
                float[] accumulated = new float[3];
                for (int layer = 0; layer < layers; layer++) {
                    float sigma = density(layer, x, y);
                    float absorb = (float) Math.exp(-sigma);
                    scatterColor(layer, x, y, color);
                    float scatter = transmittance * (1f - absorb);
                    for (int c = 0; c < 3; c++) {
                        accumulated[c] += scatter * color[c];
                    }
                    transmittance *= absorb;
                }
                int index = 3 * (y * width + x);
                System.arraycopy(accumulated, 0, rgbOut, index, 3);
            }
        }
    }

    private float density(int layer, int x, int y) {
        float sx = x * NOISE_SCALE + time * SCROLL_SPEED;
        float sy = y * NOISE_SCALE + layer * 0.7f;
        return 2f * Math.max(0f, VfxNoise.fbm(sx, sy, layer) - 0.4f);
    }

    private void scatterColor(int layer, int x, int y, float[] out) {
        float weight = 0f;
        float lr = 0f;
        float lg = 0f;
        float lb = 0f;
        float dz = layer * LAYER_SPACING;
        for (Light light : lights) {
            float dx = x - light.x();
            float dy = y - light.y();
            float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            float q = dist / light.radius();
            float a = light.intensity() / (1f + q * q);
            weight += a;
            lr += a * light.r();
            lg += a * light.g();
            lb += a * light.b();
        }
        float tint = Math.min(1f, weight);
        if (weight > 0f) {
            lr /= weight;
            lg /= weight;
            lb /= weight;
        }
        out[0] = BASE_FOG[0] * (1f - tint) + lr * tint;
        out[1] = BASE_FOG[1] * (1f - tint) + lg * tint;
        out[2] = BASE_FOG[2] * (1f - tint) + lb * tint;
    }
}
