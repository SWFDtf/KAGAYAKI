package de.swfdtf.vfx;

/**
 * Vereisungs-Vignette, die von den Bildschirmrändern zur Mitte wächst ({@code #1577}).
 *
 * <p>Jeder Pixel erhält eine Schwelle {@code t = 0,8 · r + 0,2 · n}: {@code r} ist der normierte Abstand zum
 * nächsten Rand (0 am Rand, 1 in der Mitte), {@code n} ein fraktales Rauschen als Maske. Die Eisdeckung ist
 * {@code clamp((p − t + w) / w, 0, 1)} mit Fortschritt {@code p} in {@code [0, 1]} und weicher Kante {@code w}.
 * Bei {@code p = 0} ist die Mitte frei, bei {@code p = 1} vollständig bedeckt; die gedeckten Mengen wachsen mit
 * {@code p} monoton. Dies ist die CPU-Referenz; der Shader-Pass ist nicht enthalten.</p>
 */
public final class FrostCreepPass {

    /** Weite der weichen Kante in Schwellenwerten. */
    public static final float EDGE = 0.05f;

    private final int width;
    private final int height;
    private final float[] threshold;
    private float progress;

    /**
     * Erstellt den Pass und berechnet die Schwellenmaske.
     *
     * @param width Breite in Pixeln ({@code >= 1})
     * @param height Höhe in Pixeln ({@code >= 1})
     * @param seed Seed des Rauschens
     * @throws IllegalArgumentException bei ungültigen Größen
     */
    public FrostCreepPass(int width, int height, int seed) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Größen müssen >= 1 sein");
        }
        this.width = width;
        this.height = height;
        threshold = new float[width * height];
        float halfW = width / 2f;
        float halfH = height / 2f;
        float maxDist = Math.max(1f, Math.min(halfW, halfH));
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float edge = Math.min(Math.min(x + 0.5f, width - x - 0.5f), Math.min(y + 0.5f, height - y - 0.5f));
                float ring = Math.min(1f, edge / maxDist);
                float noise = VfxNoise.fbm(x * 0.08f, y * 0.08f, seed);
                threshold[y * width + x] = 0.8f * ring + 0.2f * noise;
            }
        }
    }

    /**
     * Setzt den Fortschritt der Vereisung.
     *
     * @param value Fortschritt in {@code [0, 1]}
     * @throws IllegalArgumentException außerhalb von {@code [0, 1]}
     */
    public void setProgress(float value) {
        if (!(value >= 0f && value <= 1f)) {
            throw new IllegalArgumentException("Fortschritt muss in [0, 1] liegen");
        }
        progress = value;
    }

    /**
     * Eisdeckung eines Pixels.
     *
     * @param x Spalte
     * @param y Zeile
     * @return Deckung in {@code [0, 1]}
     * @throws IndexOutOfBoundsException bei Koordinaten außerhalb des Bildes
     */
    public float coverage(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            throw new IndexOutOfBoundsException("Pixel außerhalb des Bildes");
        }
        float t = threshold[y * width + x];
        return Math.max(0f, Math.min(1f, (progress - t + EDGE) / EDGE));
    }
}
