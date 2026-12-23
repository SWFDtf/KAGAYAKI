package de.swfdtf.vfx;

/**
 * Screen-Space-2D-Brechung über eine Normal-Map ({@code #1472}).
 *
 * <p>Jeder Pixel liest den Hintergrund an einer Stelle, die aus dem Brechungsgesetz von Snell folgt: Ein Strahl
 * senkrecht zum Bild trifft auf die Normale {@code n = (nx, ny, nz)} und wird mit dem Verhältnis
 * {@code eta = 1 / ior} gebrochen. Die Normal-Map speichert {@code (nx, ny)} je Pixel, {@code nz} folgt daraus
 * mit {@code nz = sqrt(1 - nx² - ny²)}. Die seitliche Verschiebung der gebrochenen Richtung wird mit
 * {@code strength} (Pixel) skaliert. Für {@code ior == 1} oder {@code strength == 0} wird der Hintergrund
 * unverändert kopiert, das Ergebnis ist dann bit-identisch zur Eingabe. Der Hintergrund ist RGBA mit vier
 * Floats je Pixel. Das Abtasten erfolgt bilinear mit Randklemmung. Die Klasse ist zustandslos.</p>
 */
public final class RefractionDistortionPass {

    private RefractionDistortionPass() {
    }

    /**
     * Berechnet das gebrochene Hintergrundbild.
     *
     * @param background RGBA-Hintergrund, vier Floats je Pixel, Länge {@code width * height * 4}
     * @param normals Normal-Map als {@code (nx, ny)} je Pixel, Länge {@code width * height * 2}; Werte werden auf den
     *                Einheitskreis begrenzt
     * @param width Breite in Pixeln ({@code > 0})
     * @param height Höhe in Pixeln ({@code > 0})
     * @param ior Brechungsindex des Mediums ({@code > 0}); {@code 1} bedeutet keine Brechung
     * @param strength Skalierung des Versatzes in Pixeln ({@code >= 0})
     * @param out Zielpuffer derselben Länge wie {@code background}
     * @throws IllegalArgumentException bei ungültigen Längen oder Parametern
     */
    public static void apply(float[] background, float[] normals, int width, int height, float ior, float strength,
                             float[] out) {
        if (width <= 0 || height <= 0 || !(ior > 0f) || !Float.isFinite(ior) || !(strength >= 0f)) {
            throw new IllegalArgumentException("Ungültige Brechungsparameter");
        }
        int pixels = width * height;
        if (background.length != pixels * 4 || out.length != pixels * 4 || normals.length != pixels * 2) {
            throw new IllegalArgumentException("Puffergrößen passen nicht zur Bildgröße");
        }
        if (ior == 1f || strength == 0f) {
            System.arraycopy(background, 0, out, 0, background.length);
            return;
        }
        float eta = 1f / ior;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int p = y * width + x;
                float nx = normals[2 * p];
                float ny = normals[2 * p + 1];
                float r2 = nx * nx + ny * ny;
                if (r2 > 1f) {
                    float scale = (float) (1.0 / Math.sqrt(r2));
                    nx *= scale;
                    ny *= scale;
                    r2 = 1f;
                }
                float nz = (float) Math.sqrt(1f - r2);
                float k = 1f - eta * eta * (1f - nz * nz);
                float coef = k < 0f ? 0f : eta * nz - (float) Math.sqrt(k);
                float sx = x + strength * coef * nx;
                float sy = y + strength * coef * ny;
                sampleBilinear(background, width, height, sx, sy, out, p * 4);
            }
        }
    }

    private static void sampleBilinear(float[] src, int width, int height, float sx, float sy, float[] dst, int off) {
        float cx = Math.min(Math.max(sx, 0f), width - 1f);
        float cy = Math.min(Math.max(sy, 0f), height - 1f);
        int x0 = (int) Math.floor(cx);
        int y0 = (int) Math.floor(cy);
        int x1 = Math.min(x0 + 1, width - 1);
        int y1 = Math.min(y0 + 1, height - 1);
        float fx = cx - x0;
        float fy = cy - y0;
        for (int c = 0; c < 4; c++) {
            float top = src[(y0 * width + x0) * 4 + c] * (1f - fx) + src[(y0 * width + x1) * 4 + c] * fx;
            float bottom = src[(y1 * width + x0) * 4 + c] * (1f - fx) + src[(y1 * width + x1) * 4 + c] * fx;
            dst[off + c] = top * (1f - fy) + bottom * fy;
        }
    }
}
