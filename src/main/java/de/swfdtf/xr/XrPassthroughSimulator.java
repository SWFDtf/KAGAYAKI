package de.swfdtf.xr;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Software-Passthrough-Simulator ({@code #6034}): blendet Figuren und Textbox als ARGB-Ebenen über ein
 * simuliertes Kamerabild der realen Umgebung ein. Die Überlagerung ist dort transparent (Alpha {@code 0}), wo keine
 * Ebene zeichnet; Ebenen werden per Porter-Duff-„over“ nicht vormultipliziert zusammengesetzt.
 *
 * <p>Simuliert nur das Compositing einer Software-Ebene, keine Kamera, keine OpenXR-Umgebungsmischung
 * ({@code XR_ENVIRONMENT_BLEND_MODE_ALPHA_BLEND}) und keine Hardware. Nicht thread-sicher.</p>
 */
public final class XrPassthroughSimulator {

    /** Obergrenze der Bildfläche je Achse, damit Speicherbedarf begrenzt bleibt. */
    public static final int MAX_SIDE = 8192;

    private final int width;
    private final int height;
    private final List<XrPassthroughLayer> layers = new ArrayList<>();

    /**
     * Legt eine Bildfläche mit der Größe der simulierten Kamera fest.
     *
     * @param width Breite in Pixeln, zwischen 1 und {@link #MAX_SIDE}
     * @param height Höhe in Pixeln, zwischen 1 und {@link #MAX_SIDE}
     * @throws IllegalArgumentException bei Maßen außerhalb des Bereichs
     */
    public XrPassthroughSimulator(int width, int height) {
        if (width < 1 || height < 1 || width > MAX_SIDE || height > MAX_SIDE) {
            throw new IllegalArgumentException("Bildflächenmaße außerhalb des Bereichs: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
    }

    /**
     * Fügt eine Figur- oder Textbox-Ebene oben auf den Stapel hinzu.
     *
     * @param layer die Ebene, nicht {@code null}
     */
    public void addLayer(XrPassthroughLayer layer) {
        layers.add(Objects.requireNonNull(layer, "layer"));
    }

    /**
     * Liefert die Ebenen in Zeichenreihenfolge.
     *
     * @return unveränderliche Kopie der Ebenen
     */
    public List<XrPassthroughLayer> layers() {
        return List.copyOf(layers);
    }

    /**
     * Erzeugt nur die Überlagerung: Pixel ohne Ebene bleiben mit Alpha {@code 0} transparent.
     *
     * @return ARGB-Pixel der Bildfläche, zeilenweise
     */
    public int[] renderOverlay() {
        int[] out = new int[width * height];
        for (XrPassthroughLayer layer : layers) {
            drawLayer(layer, out);
        }
        return out;
    }

    /**
     * Setzt die Überlagerung über ein Kamerabild der realen Umgebung.
     *
     * @param environment ARGB-Pixel des Kamerabilds, Länge {@code width * height}; wird nicht verändert
     * @return zusammengesetzte ARGB-Pixel, Umgebung dort, wo die Überlagerung transparent ist
     * @throws IllegalArgumentException bei falscher Pixelanzahl
     */
    public int[] composite(int[] environment) {
        Objects.requireNonNull(environment, "environment");
        if (environment.length != width * height) {
            throw new IllegalArgumentException("Kamerabild passt nicht zu " + width + "x" + height);
        }
        int[] overlay = renderOverlay();
        int[] out = new int[overlay.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = overAlpha(overlay[i], environment[i]);
        }
        return out;
    }

    private void drawLayer(XrPassthroughLayer layer, int[] out) {
        int[] src = layer.argb();
        int x0 = Math.max(0, layer.x());
        int y0 = Math.max(0, layer.y());
        int x1 = Math.min(width, layer.x() + layer.width());
        int y1 = Math.min(height, layer.y() + layer.height());
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int s = src[(y - layer.y()) * layer.width() + (x - layer.x())];
                if ((s >>> 24) != 0) {
                    int i = y * width + x;
                    out[i] = overAlpha(s, out[i]);
                }
            }
        }
    }

    /**
     * Porter-Duff-„over“ für nicht vormultiplizierte ARGB-Werte.
     *
     * @param src Vordergrund
     * @param dst Hintergrund
     * @return ARGB des Ergebnisses
     */
    static int overAlpha(int src, int dst) {
        int sa = src >>> 24;
        int da = dst >>> 24;
        int outA = sa + (da * (255 - sa) + 127) / 255;
        if (outA == 0) {
            return 0;
        }
        int r = blend(src >>> 16 & 0xFF, sa, dst >>> 16 & 0xFF, da, outA);
        int g = blend(src >>> 8 & 0xFF, sa, dst >>> 8 & 0xFF, da, outA);
        int b = blend(src & 0xFF, sa, dst & 0xFF, da, outA);
        return outA << 24 | r << 16 | g << 8 | b;
    }

    private static int blend(int sc, int sa, int dc, int da, int outA) {
        int weightedDst = (dc * da * (255 - sa) + 127) / 255;
        return Math.min(255, (sc * sa + weightedDst + outA / 2) / outA);
    }
}
