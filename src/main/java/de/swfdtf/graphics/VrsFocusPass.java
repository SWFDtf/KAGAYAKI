package de.swfdtf.graphics;

/**
 * Variable-Rate-Shading-Maske für den Vignette-Rand ({@code #1614}). Die Klasse berechnet, welche 2x2-Pixelblöcke
 * außerhalb einer elliptischen Fokuszone liegen und grob schattiert werden dürfen. Eine Hardware-VRS-Anbindung und
 * eine Messung der Fragment-Zeit enthält sie nicht.
 */
public final class VrsFocusPass {

    /** Kantenlänge eines Grobblocks in Pixeln. */
    public static final int COARSE_BLOCK = 2;

    private final int blocksX;
    private final int blocksY;
    private final boolean[] coarse;

    /**
     * Berechnet die Maske. Der Radius ist normiert, sodass die Bildmitte 0 und die Ecken 1 ergeben.
     *
     * @param width Bildbreite in Pixeln (> 0)
     * @param height Bildhöhe in Pixeln (> 0)
     * @param innerRadius Radius der Fokuszone in (0, 1]; Blöcke außerhalb werden grob geschattiert
     * @throws IllegalArgumentException bei ungültiger Größe oder ungültigem Radius
     */
    public VrsFocusPass(int width, int height, double innerRadius) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Bildgröße muss positiv sein");
        }
        if (!(innerRadius > 0 && innerRadius <= 1)) {
            throw new IllegalArgumentException("innerRadius muss in (0, 1] liegen");
        }
        blocksX = (width + COARSE_BLOCK - 1) / COARSE_BLOCK;
        blocksY = (height + COARSE_BLOCK - 1) / COARSE_BLOCK;
        coarse = new boolean[blocksX * blocksY];
        double halfW = width / 2.0;
        double halfH = height / 2.0;
        for (int by = 0; by < blocksY; by++) {
            for (int bx = 0; bx < blocksX; bx++) {
                double cx = bx * COARSE_BLOCK + COARSE_BLOCK / 2.0;
                double cy = by * COARSE_BLOCK + COARSE_BLOCK / 2.0;
                double nx = (cx - halfW) / halfW;
                double ny = (cy - halfH) / halfH;
                double radius = Math.sqrt(nx * nx + ny * ny) / Math.sqrt(2);
                coarse[by * blocksX + bx] = radius > innerRadius;
            }
        }
    }

    /**
     * Anzahl Blöcke in x-Richtung.
     *
     * @return Blockanzahl x
     */
    public int blocksX() {
        return blocksX;
    }

    /**
     * Anzahl Blöcke in y-Richtung.
     *
     * @return Blockanzahl y
     */
    public int blocksY() {
        return blocksY;
    }

    /**
     * Ob ein Block grob schattiert wird.
     *
     * @param bx Blockspalte
     * @param by Blockzeile
     * @return true, wenn der Block außerhalb der Fokuszone liegt
     * @throws IndexOutOfBoundsException bei Koordinaten außerhalb der Maske
     */
    public boolean isCoarse(int bx, int by) {
        if (bx < 0 || by < 0 || bx >= blocksX || by >= blocksY) {
            throw new IndexOutOfBoundsException("Block (" + bx + "," + by + ") außerhalb der Maske");
        }
        return coarse[by * blocksX + bx];
    }

    /**
     * Anteil grob schattierter Blöcke.
     *
     * @return Anteil in [0, 1]
     */
    public double coarseFraction() {
        int count = 0;
        for (boolean c : coarse) {
            if (c) {
                count++;
            }
        }
        return count / (double) coarse.length;
    }
}
