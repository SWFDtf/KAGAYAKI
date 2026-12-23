package de.swfdtf.graphics;

import java.util.Locale;
import java.util.Objects;

/**
 * Analysen auf top-down RGBA8-Puffern eines Framebuffers: Luminanz-Histogramm, RGB-Parade
 * und Pipetten-Abtastung ({@code #1381}, {@code #1399}).
 *
 * <p>Die Luminanz nutzt ganzzahlige Gewichte {@code 54 / 183 / 19}, die sich exakt zu {@code 256} summieren. Ein
 * vollweißer Pixel ergibt daher exakt den Wert {@code 255}, also Luminanz {@code 1.0} im rechten
 * Randbereich des Histogramms.</p>
 */
public final class FramebufferProbe {

    /** Anzahl der Histogramm-Bins pro Kanal. */
    public static final int BINS = 256;

    private static final int WEIGHT_R = 54;
    private static final int WEIGHT_G = 183;
    private static final int WEIGHT_B = 19;

    private FramebufferProbe() {
    }

    /**
     * Berechnet das Luminanz-Histogramm über alle Pixel.
     *
     * @param rgba top-down RGBA8-Bytes, Länge {@code width * height * 4}
     * @return 256 Bins, Index ist die Luminanz {@code 0..255}
     */
    public static int[] lumaHistogram(byte[] rgba) {
        Objects.requireNonNull(rgba, "rgba");
        int[] bins = new int[BINS];
        for (int i = 0; i + 3 < rgba.length; i += 4) {
            bins[luma(rgba[i] & 0xFF, rgba[i + 1] & 0xFF, rgba[i + 2] & 0xFF)]++;
        }
        return bins;
    }

    /**
     * Berechnet die RGB-Parade: je ein Histogramm für Rot, Grün und Blau.
     *
     * @param rgba top-down RGBA8-Bytes
     * @return Array {@code [rot, grün, blau]} mit je 256 Bins
     */
    public static int[][] rgbParade(byte[] rgba) {
        Objects.requireNonNull(rgba, "rgba");
        int[][] parade = new int[3][BINS];
        for (int i = 0; i + 3 < rgba.length; i += 4) {
            parade[0][rgba[i] & 0xFF]++;
            parade[1][rgba[i + 1] & 0xFF]++;
            parade[2][rgba[i + 2] & 0xFF]++;
        }
        return parade;
    }

    /**
     * Liefert die Luminanz eines Pixels mit ganzzahligen Gewichten.
     *
     * @param r Rotkanal {@code 0..255}
     * @param g Grünkanal {@code 0..255}
     * @param b Blaukanal {@code 0..255}
     * @return Luminanz {@code 0..255}
     */
    public static int luma(int r, int g, int b) {
        return (WEIGHT_R * r + WEIGHT_G * g + WEIGHT_B * b) >> 8;
    }

    /**
     * Tastet die Farbe an einer logischen Fensterposition ab, z. B. nach einem Mausklick.
     *
     * <p>Die Position liegt im Ursprung oben links, wie GLFW sie liefert. Sie wird mit dem Skalierungsfaktor
     * (Retina) in Framebuffer-Pixel umgerechnet. Der Framebuffer-Puffer ist bereits top-down, eine weitere
     * Spiegelung entfällt.</p>
     *
     * @param topDownRgba top-down RGBA8-Bytes des Framebuffers
     * @param width       Framebuffer-Breite in Pixeln
     * @param height      Framebuffer-Höhe in Pixeln
     * @param logicalX    logische X-Koordinate im Fenster
     * @param logicalY    logische Y-Koordinate im Fenster, Ursprung oben
     * @param scale       Framebuffer-Pixel je logischer Einheit, z. B. {@code 2.0} auf Retina
     * @return Farbe als {@code {r, g, b}}
     * @throws IllegalArgumentException wenn die Position außerhalb des Puffers liegt
     */
    public static int[] sampleRgb(byte[] topDownRgba, int width, int height, float logicalX, float logicalY,
            float scale) {
        Objects.requireNonNull(topDownRgba, "topDownRgba");
        int px = (int) Math.floor(logicalX * scale);
        int py = (int) Math.floor(logicalY * scale);
        if (px < 0 || py < 0 || px >= width || py >= height) {
            throw new IllegalArgumentException("Position außerhalb des Framebuffers: " + px + "," + py);
        }
        int index = (py * width + px) * 4;
        return new int[] {topDownRgba[index] & 0xFF, topDownRgba[index + 1] & 0xFF, topDownRgba[index + 2] & 0xFF};
    }

    /**
     * Formatiert eine RGB-Farbe als Hex-Wert in Kleinbuchstaben.
     *
     * @param rgb Farbe als {@code {r, g, b}}
     * @return z. B. {@code "#1a2b3c"}
     */
    public static String toHex(int[] rgb) {
        return String.format(Locale.ROOT, "#%02x%02x%02x", rgb[0], rgb[1], rgb[2]);
    }
}
