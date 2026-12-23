package de.swfdtf.vfx;

/**
 * Bewegungskompensierte Zwischenbilder für Flipbook-Sprite-Sheets ({@code #1481}).
 *
 * <p>Die Bewegung zwischen zwei Bildern wird blockweise per Block-Matching (Summe absoluter Differenzen) geschätzt.
 * Jede Blockposition erhält einen Verschiebungsvektor {@code v} von A nach B. Ein Zwischenbild bei {@code t}
 * setzt zwei Rückwärtsprojektionen zusammen: {@code (1 − t) · A(x − t·v) + t · B(x + (1 − t)·v)}. Der Inhalt
 * bewegt sich damit an der richtigen Stelle, statt sich als zwei überlagerte Geister zu zeigen wie bei einer
 * einfachen Überblendung. Das Bild ist einkanalig (Helligkeit, Alpha oder ein beliebiger Skalar), Abtastung ist
 * bilinear mit Randklemmung. Eine Zeitlupe mit {@code 0.2x} entspricht Zwischenbildern bei {@code t = 0.2}.</p>
 */
public final class OpticalFlowFlipbook {

    private final int width;
    private final int height;
    private final int blockSize;
    private final int searchRadius;
    private final float[] flowX;
    private final float[] flowY;

    /**
     * Erstellt den Schätzer für eine feste Bildgröße.
     *
     * @param width Breite in Pixeln ({@code > 0})
     * @param height Höhe in Pixeln ({@code > 0})
     * @param blockSize Blockgröße in Pixeln ({@code >= 2})
     * @param searchRadius Suchradius in Pixeln ({@code >= 1})
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public OpticalFlowFlipbook(int width, int height, int blockSize, int searchRadius) {
        if (width <= 0 || height <= 0 || blockSize < 2 || searchRadius < 1) {
            throw new IllegalArgumentException("Ungültige Flow-Parameter");
        }
        this.width = width;
        this.height = height;
        this.blockSize = blockSize;
        this.searchRadius = searchRadius;
        this.flowX = new float[width * height];
        this.flowY = new float[width * height];
    }

    /**
     * Schätzt die Bewegung von Bild A nach Bild B.
     *
     * @param a Bild A, Länge {@code width * height}
     * @param b Bild B, Länge {@code width * height}
     * @throws IllegalArgumentException bei falschen Längen
     */
    public void estimate(float[] a, float[] b) {
        checkLength(a);
        checkLength(b);
        for (int by = 0; by < height; by += blockSize) {
            for (int bx = 0; bx < width; bx += blockSize) {
                int bestDx = 0;
                int bestDy = 0;
                double best = Double.MAX_VALUE;
                for (int dy = -searchRadius; dy <= searchRadius; dy++) {
                    for (int dx = -searchRadius; dx <= searchRadius; dx++) {
                        double sad = blockSad(a, b, bx, by, dx, dy);
                        boolean better = sad < best - 1e-9;
                        boolean tie = Math.abs(sad - best) <= 1e-9
                                && dx * dx + dy * dy < bestDx * bestDx + bestDy * bestDy;
                        if (better || tie) {
                            best = sad;
                            bestDx = dx;
                            bestDy = dy;
                        }
                    }
                }
                for (int y = by; y < Math.min(height, by + blockSize); y++) {
                    for (int x = bx; x < Math.min(width, bx + blockSize); x++) {
                        flowX[y * width + x] = bestDx;
                        flowY[y * width + x] = bestDy;
                    }
                }
            }
        }
    }

    /**
     * Berechnet ein Zwischenbild.
     *
     * @param a Bild A
     * @param b Bild B
     * @param t Zeitpunkt zwischen 0 (A) und 1 (B)
     * @param out Ziel derselben Länge
     * @throws IllegalArgumentException bei falschen Längen oder {@code t} außerhalb von [0, 1]
     */
    public void interpolate(float[] a, float[] b, float t, float[] out) {
        checkLength(a);
        checkLength(b);
        checkLength(out);
        if (!(t >= 0f && t <= 1f)) {
            throw new IllegalArgumentException("t muss in [0, 1] liegen");
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int p = y * width + x;
                float vx = flowX[p];
                float vy = flowY[p];
                float fromA = sample(a, x - t * vx, y - t * vy);
                float fromB = sample(b, x + (1f - t) * vx, y + (1f - t) * vy);
                out[p] = (1f - t) * fromA + t * fromB;
            }
        }
    }

    /**
     * Liefert die geschätzte X-Verschiebung einer Pixelposition.
     *
     * @param x Pixel X
     * @param y Pixel Y
     * @return Verschiebung in Pixeln von A nach B
     */
    public float flowX(int x, int y) {
        return flowX[y * width + x];
    }

    /**
     * Liefert die geschätzte Y-Verschiebung einer Pixelposition.
     *
     * @param x Pixel X
     * @param y Pixel Y
     * @return Verschiebung in Pixeln von A nach B
     */
    public float flowY(int x, int y) {
        return flowY[y * width + x];
    }

    private double blockSad(float[] a, float[] b, int bx, int by, int dx, int dy) {
        double sum = 0;
        for (int y = by; y < Math.min(height, by + blockSize); y++) {
            for (int x = bx; x < Math.min(width, bx + blockSize); x++) {
                int bxs = Math.min(width - 1, Math.max(0, x + dx));
                int bys = Math.min(height - 1, Math.max(0, y + dy));
                sum += Math.abs(a[y * width + x] - b[bys * width + bxs]);
            }
        }
        return sum;
    }

    private float sample(float[] img, float sx, float sy) {
        float cx = Math.min(Math.max(sx, 0f), width - 1f);
        float cy = Math.min(Math.max(sy, 0f), height - 1f);
        int x0 = (int) Math.floor(cx);
        int y0 = (int) Math.floor(cy);
        int x1 = Math.min(x0 + 1, width - 1);
        int y1 = Math.min(y0 + 1, height - 1);
        float fx = cx - x0;
        float fy = cy - y0;
        float top = img[y0 * width + x0] * (1f - fx) + img[y0 * width + x1] * fx;
        float bottom = img[y1 * width + x0] * (1f - fx) + img[y1 * width + x1] * fx;
        return top * (1f - fy) + bottom * fy;
    }

    private void checkLength(float[] img) {
        if (img.length != width * height) {
            throw new IllegalArgumentException("Bildgröße passt nicht");
        }
    }
}
