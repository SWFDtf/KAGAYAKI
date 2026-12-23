package de.swfdtf.graphics;

/**
 * CPU-Maske für Rubbel- und Wegwisch-Minispiele ({@code #1587}).
 *
 * <p>Die Maske hält je Pixel einen Freilegungswert: {@code 0} ist verdeckt, {@code 255} freigelegt. Ein Pinselstrich
 * legt alle Pixel innerhalb eines Kreises frei. Die Flächenabdeckung wird exakt als Anteil der freigelegten Pixel
 * gezählt, ohne Rundung.
 *
 * <p>Die Variante mit persistentem FBO und Compute-Reduktion braucht Compute-Shader (GL 4.3) und ist auf dem
 * vorhandenen GL-4.1-Kontext nicht lauffähig; diese Klasse ist die CPU-Referenz.
 */
public final class EraseRevealCanvas {

    private static final int REVEALED = 255;
    private static final int THRESHOLD = 128;

    private final int width;
    private final int height;
    private final int[] mask;

    /**
     * Erzeugt eine vollständig verdeckte Maske.
     *
     * @param width Breite in Pixeln, positiv
     * @param height Höhe in Pixeln, positiv
     */
    public EraseRevealCanvas(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Größe muss positiv sein");
        }
        this.width = width;
        this.height = height;
        this.mask = new int[width * height];
    }

    /**
     * Legt alle Pixel innerhalb eines Kreises frei.
     *
     * @param cx Mittelpunkt X in Pixeln
     * @param cy Mittelpunkt Y in Pixeln
     * @param radius Radius in Pixeln, nicht negativ
     */
    public void brush(double cx, double cy, double radius) {
        if (radius < 0.0) {
            throw new IllegalArgumentException("Radius darf nicht negativ sein");
        }
        int x0 = Math.max(0, (int) Math.floor(cx - radius));
        int x1 = Math.min(width - 1, (int) Math.ceil(cx + radius));
        int y0 = Math.max(0, (int) Math.floor(cy - radius));
        int y1 = Math.min(height - 1, (int) Math.ceil(cy + radius));
        double r2 = radius * radius;
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                double dx = x + 0.5 - cx;
                double dy = y + 0.5 - cy;
                if (dx * dx + dy * dy <= r2) {
                    mask[y * width + x] = REVEALED;
                }
            }
        }
    }

    /**
     * Exakter Anteil der freigelegten Fläche.
     *
     * @return Prozentwert {@code 0.0..100.0}, ohne Rundung
     */
    public double revealedPercent() {
        long revealed = 0;
        for (int v : mask) {
            if (v >= THRESHOLD) {
                revealed++;
            }
        }
        return 100.0 * revealed / mask.length;
    }

    /**
     * Freilegungswert eines Pixels.
     *
     * @param x X-Koordinate
     * @param y Y-Koordinate
     * @return {@code 0} verdeckt bis {@code 255} freigelegt
     */
    public int valueAt(int x, int y) {
        return mask[y * width + x];
    }
}
