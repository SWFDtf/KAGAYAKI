package de.swfdtf.graphics;

/**
 * Dynamischer Manga-Speedline-Generator (#1573), CPU-Referenz.
 *
 * <p>Die Linien entstehen aus Polarkoordinaten-Noise um einen Fokuspunkt. Der Winkel wird in {@code lineCount}
 * Sektoren geteilt, und jeder Sektor erhält pro radialem Band einen deterministischen Hash-Wert. Linien bleiben im
 * Zentrum frei und blenden nach außen weich ein. Der Fokuspunkt folgt einem Ziel exponentiell geglättet.</p>
 */
public final class SpeedLinesOverlay {

    /** Breite eines radialen Bandes, in dem eine Linie konstant bleibt. */
    private static final double BAND_PIXELS = 16.0;

    /** Schwelle auf den Hash-Wert, ab der eine Linie sichtbar wird. */
    private static final double DENSITY = 0.35;

    private final int width;
    private final int height;
    private final int lineCount;
    private final double innerRadius;
    private final double outerRadius;
    private final long seed;
    private double focusX;
    private double focusY;

    /**
     * Erzeugt den Generator.
     *
     * @param width       Bildbreite
     * @param height      Bildhöhe
     * @param lineCount   Anzahl der Winkelsektoren für Linien (mindestens 8)
     * @param innerRadius Radius, innerhalb dessen keine Linien gezeichnet werden
     * @param outerRadius Radius, ab dem Linien voll sichtbar sind; größer als {@code innerRadius}
     * @param seed        Seed für das Linienmuster
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public SpeedLinesOverlay(int width, int height, int lineCount, double innerRadius, double outerRadius,
            long seed) {
        if (width < 1 || height < 1 || lineCount < 8 || innerRadius < 0 || outerRadius <= innerRadius) {
            throw new IllegalArgumentException("Ungültige Speedline-Parameter");
        }
        this.width = width;
        this.height = height;
        this.lineCount = lineCount;
        this.innerRadius = innerRadius;
        this.outerRadius = outerRadius;
        this.seed = seed;
        this.focusX = width / 2.0;
        this.focusY = height / 2.0;
    }

    /**
     * Bewegt den Fokus um einen Bruchteil der Strecke zum Ziel.
     *
     * @param targetX   Zielposition x in Pixeln
     * @param targetY   Zielposition y in Pixeln
     * @param smoothing Anteil der Strecke pro Schritt im Bereich (0, 1]
     * @throws IllegalArgumentException bei nicht-endlichen Werten oder ungültigem Glättungsfaktor
     */
    public void follow(double targetX, double targetY, double smoothing) {
        if (!Double.isFinite(targetX) || !Double.isFinite(targetY) || !(smoothing > 0 && smoothing <= 1)) {
            throw new IllegalArgumentException("Ungültiges Ziel oder Glättungsfaktor");
        }
        focusX += (targetX - focusX) * smoothing;
        focusY += (targetY - focusY) * smoothing;
    }

    /**
     * Aktueller Fokus in x.
     *
     * @return x-Koordinate in Pixeln
     */
    public double focusX() {
        return focusX;
    }

    /**
     * Aktueller Fokus in y.
     *
     * @return y-Koordinate in Pixeln
     */
    public double focusY() {
        return focusY;
    }

    /**
     * Rendert das Overlay für einen Animationsschritt. Weiße Linien mit Alpha, sonst transparent.
     *
     * @param frame Animationsschritt; verschiebt die Linien radial
     * @return ARGB-Overlay gleicher Größe
     */
    public int[] render(int frame) {
        int[] out = new int[width * height];
        double sector = 2 * Math.PI / lineCount;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double dx = x + 0.5 - focusX;
                double dy = y + 0.5 - focusY;
                double r = Math.hypot(dx, dy);
                if (r < innerRadius) {
                    continue;
                }
                double theta = Math.atan2(dy, dx);
                if (theta < 0) {
                    theta += 2 * Math.PI;
                }
                int line = (int) (theta / sector);
                int band = (int) Math.floor((r + frame * 4.0) / BAND_PIXELS);
                double value = (hash(line, band, seed) & 0xFFFF) / 65536.0;
                if (value >= DENSITY) {
                    continue;
                }
                double fade = smoothstep(innerRadius, outerRadius, r);
                int alpha = (int) Math.round(255 * fade * (1.0 - value / DENSITY));
                out[y * width + x] = (alpha << 24) | 0xFFFFFF;
            }
        }
        return out;
    }

    /**
     * Glatte Hermite-Interpolation zwischen zwei Kanten.
     *
     * @param edge0 untere Kante
     * @param edge1 obere Kante
     * @param x     Eingabewert
     * @return Wert 0 bis 1
     */
    static double smoothstep(double edge0, double edge1, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - edge0) / (edge1 - edge0)));
        return t * t * (3 - 2 * t);
    }

    /**
     * Deterministischer Hash für Sektor und Band, 64 Bit gemischt.
     *
     * @param a    Sektorindex
     * @param b    Bandindex
     * @param salt Seed
     * @return gemischter 64-Bit-Wert
     */
    static long hash(int a, int b, long salt) {
        long h = salt * 0x9E3779B97F4A7C15L + a * 0xC2B2AE3D27D4EB4FL + b * 0x165667B19E3779F9L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return h;
    }
}
