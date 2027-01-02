package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Erzeugt Partikel-Positionen entlang der Konturen von Text-Glyphenmasken ({@code #4949}).
 *
 * <p>Extrahiert sämtliche Randpixel einer binären Glyphenmaske (Vordergrundpixel mit mindestens einem
 * Hintergrund- oder Randnachbarn) und verteilt Partikel deterministisch über diese Kontur. Bietet zusätzlich eine
 * Rück-Rasterung zur automatisierten Überprüfung der Lesbarkeit gegen die Originalmaske.</p>
 */
public final class TextGlyphEmitter {

    /**
     * 2D-Konturpunkt in Pixelkoordinaten der Glyphenmaske.
     *
     * @param x Spalte
     * @param y Zeile
     */
    public record ContourPoint(int x, int y) {
    }

    private final int width;
    private final int height;
    private final List<ContourPoint> contourPoints;

    /**
     * Erzeugt einen Glyphen-Emitter aus einer binären Maske ({@code width * height}).
     *
     * @param width Maskenbreite in Pixeln (&gt; 0)
     * @param height Maskenhöhe in Pixeln (&gt; 0)
     * @param mask Foreground-Maske (zeilenweise)
     * @throws IllegalArgumentException bei ungültigen Abmessungen
     */
    public TextGlyphEmitter(int width, int height, boolean[] mask) {
        Objects.requireNonNull(mask, "mask");
        if (width < 1 || height < 1 || mask.length != width * height) {
            throw new IllegalArgumentException("Maskengröße stimmt nicht mit width * height überein");
        }
        this.width = width;
        this.height = height;
        List<ContourPoint> points = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (!mask[y * width + x]) {
                    continue;
                }
                if (isContourPixel(x, y, width, height, mask)) {
                    points.add(new ContourPoint(x, y));
                }
            }
        }
        this.contourPoints = List.copyOf(points);
    }

    /**
     * Verteilt {@code count} Partikel deterministisch auf den extrahierten Konturpunkten.
     *
     * @param count Anzahl der zu erzeugenden Partikel (&ge; 0)
     * @param scale Pixel-zu-Welt-Skalierungsfaktor (&gt; 0)
     * @return gepackte Positionen ({@code [x, y, z]} je Partikel)
     */
    public float[] emitContourParticles(int count, float scale) {
        if (count < 0 || !(scale > 0f)) {
            throw new IllegalArgumentException("count >= 0 und scale > 0 erforderlich");
        }
        if (contourPoints.isEmpty() || count == 0) {
            return new float[0];
        }
        float[] out = new float[count * 3];
        int n = contourPoints.size();
        for (int i = 0; i < count; i++) {
            ContourPoint p = contourPoints.get(i % n);
            int o = i * 3;
            out[o] = p.x() * scale;
            out[o + 1] = p.y() * scale;
            out[o + 2] = 0f;
        }
        return out;
    }

    /**
     * Rastert Partikelpositionen zurück in eine binäre Maske gleicher Größe wie die Glyphenmaske.
     *
     * @param positions gepackte Partikelpositionen ({@code 3 * count} Floats)
     * @param scale verwendeter Pixel-zu-Welt-Skalierungsfaktor
     * @return gerasterte Maske ({@code width * height})
     */
    public boolean[] rasterize(float[] positions, float scale) {
        boolean[] out = new boolean[width * height];
        for (int i = 0; i + 2 < positions.length; i += 3) {
            int x = Math.round(positions[i] / scale);
            int y = Math.round(positions[i + 1] / scale);
            if (x >= 0 && x < width && y >= 0 && y < height) {
                out[y * width + x] = true;
            }
        }
        return out;
    }

    /**
     * Berechnet den Anteil der Konturpixel, die durch die gerasterte Partikelmaske abgedeckt werden.
     *
     * @param rasterized gerasterte Partikelmaske
     * @return Abdeckung in {@code [0, 1]}
     */
    public float contourCoverage(boolean[] rasterized) {
        if (contourPoints.isEmpty()) {
            return 1f;
        }
        int hits = 0;
        for (ContourPoint p : contourPoints) {
            if (rasterized[p.y() * width + p.x()]) {
                hits++;
            }
        }
        return (float) hits / contourPoints.size();
    }

    /**
     * Liefert die extrahierten Konturpunkte.
     *
     * @return unveränderliche Punktliste
     */
    public List<ContourPoint> contourPoints() {
        return contourPoints;
    }

    private static boolean isContourPixel(int x, int y, int width, int height, boolean[] mask) {
        if (x == 0 || y == 0 || x == width - 1 || y == height - 1) {
            return true;
        }
        return !mask[(y - 1) * width + x]
                || !mask[(y + 1) * width + x]
                || !mask[y * width + (x - 1)]
                || !mask[y * width + (x + 1)];
    }
}
