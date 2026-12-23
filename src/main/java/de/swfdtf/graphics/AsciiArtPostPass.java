package de.swfdtf.graphics;

/**
 * ASCII- und Braille-Terminal-Stil-Pass (#1567), CPU-Referenz.
 *
 * <p>Der Framebuffer wird in Zellen zerlegt. Je Zelle wird am Mittelpunkt der Sobel-Gradient der Luminanz
 * berechnet. Starke Kanten erhalten ein Richtungszeichen (Strich, Schrägstrich, Balken). Flache Zellen werden
 * über eine Dichte-Skala nach mittlerer Helligkeit gewählt. Die Zeichen werden hier als Matrix geliefert; der
 * Glyphen-Atlas und die GPU-Ausgabe liegen beim Aufrufer.</p>
 */
public final class AsciiArtPostPass {

    /** Dichte-Skala von dunkel nach hell. */
    public static final String RAMP = " .:-=+*#%@";

    private final int cellWidth;
    private final int cellHeight;
    private final double edgeThreshold;

    /**
     * Erzeugt den Pass.
     *
     * @param cellWidth     Zellenbreite in Pixeln (mindestens 1)
     * @param cellHeight    Zellenhöhe in Pixeln (mindestens 1)
     * @param edgeThreshold Mindestbetrag des Sobel-Gradienten, ab dem eine Kante gilt (Luminanz 0 bis 1)
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public AsciiArtPostPass(int cellWidth, int cellHeight, double edgeThreshold) {
        if (cellWidth < 1 || cellHeight < 1 || edgeThreshold < 0) {
            throw new IllegalArgumentException("Ungültige Zellgröße oder Schwelle");
        }
        this.cellWidth = cellWidth;
        this.cellHeight = cellHeight;
        this.edgeThreshold = edgeThreshold;
    }

    /**
     * Wandelt ein Bild in eine Zeichenmatrix um.
     *
     * @param argb   Pixel als ARGB, zeilenweise, Länge {@code width * height}
     * @param width  Bildbreite
     * @param height Bildhöhe
     * @return Zeichen zeilenweise, Dimension {@code [ceil(height/cellHeight)][ceil(width/cellWidth)]}
     * @throws IllegalArgumentException bei falscher Pixelanzahl
     */
    public char[][] render(int[] argb, int width, int height) {
        if (width < 1 || height < 1 || argb.length != width * height) {
            throw new IllegalArgumentException("Pixelanzahl passt nicht zur Größe");
        }
        double[] luma = new double[argb.length];
        for (int i = 0; i < argb.length; i++) {
            luma[i] = luminance(argb[i]);
        }
        int rows = (height + cellHeight - 1) / cellHeight;
        int cols = (width + cellWidth - 1) / cellWidth;
        char[][] out = new char[rows][cols];
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int x0 = col * cellWidth;
                int y0 = row * cellHeight;
                int cx = Math.min(width - 1, x0 + cellWidth / 2);
                int cy = Math.min(height - 1, y0 + cellHeight / 2);
                double[] g = sobel(luma, width, height, cx, cy);
                if (Math.hypot(g[0], g[1]) >= edgeThreshold) {
                    out[row][col] = edgeGlyph(g[0], g[1]);
                } else {
                    out[row][col] = densityGlyph(meanLuma(luma, width, x0, y0,
                            Math.min(cellWidth, width - x0), Math.min(cellHeight, height - y0)));
                }
            }
        }
        return out;
    }

    /**
     * Wählt das Richtungszeichen für einen Kantengradienten.
     *
     * <p>Die Kantenrichtung ist senkrecht zum Gradienten. Sie wird auf den Bereich [0, π) abgebildet und in vier
     * Sektoren eingeteilt: Strich, Rückschrägstrich, Balken und Schrägstrich.</p>
     *
     * @param gx Gradient in x-Richtung
     * @param gy Gradient in y-Richtung
     * @return Zeichen für die Kantenrichtung
     */
    static char edgeGlyph(double gx, double gy) {
        double a = Math.atan2(gx, -gy);
        if (a < 0) {
            a += Math.PI;
        }
        if (a < Math.PI / 8 || a >= 7 * Math.PI / 8) {
            return '-';
        }
        if (a < 3 * Math.PI / 8) {
            return '\\';
        }
        if (a < 5 * Math.PI / 8) {
            return '|';
        }
        return '/';
    }

    /**
     * Wählt das Dichtezeichen für eine mittlere Helligkeit.
     *
     * @param lum mittlere Luminanz 0 bis 1
     * @return Zeichen aus {@link #RAMP}
     */
    static char densityGlyph(double lum) {
        int index = (int) Math.round(Math.max(0.0, Math.min(1.0, lum)) * (RAMP.length() - 1));
        return RAMP.charAt(index);
    }

    /**
     * Berechnet die Luminanz eines ARGB-Pixels nach Rec. 709.
     *
     * @param argb Pixel
     * @return Luminanz 0 bis 1
     */
    static double luminance(int argb) {
        double r = (argb >>> 16) & 0xFF;
        double g = (argb >>> 8) & 0xFF;
        double b = argb & 0xFF;
        return (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0;
    }

    /**
     * Berechnet den Sobel-Gradienten an einer Stelle mit Randklemmung.
     *
     * @return {@code {gx, gy}}
     */
    private static double[] sobel(double[] l, int w, int h, int x, int y) {
        int xl = Math.max(0, x - 1);
        int xr = Math.min(w - 1, x + 1);
        int yt = Math.max(0, y - 1);
        int yb = Math.min(h - 1, y + 1);
        double gx = (l[yt * w + xr] + 2 * l[y * w + xr] + l[yb * w + xr])
                - (l[yt * w + xl] + 2 * l[y * w + xl] + l[yb * w + xl]);
        double gy = (l[yb * w + xl] + 2 * l[yb * w + x] + l[yb * w + xr])
                - (l[yt * w + xl] + 2 * l[yt * w + x] + l[yt * w + xr]);
        return new double[] {gx, gy};
    }

    /**
     * Mittlere Luminanz einer Zelle.
     *
     * @return Mittelwert 0 bis 1
     */
    private static double meanLuma(double[] l, int w, int x0, int y0, int cw, int ch) {
        double sum = 0;
        for (int y = y0; y < y0 + ch; y++) {
            for (int x = x0; x < x0 + cw; x++) {
                sum += l[y * w + x];
            }
        }
        return sum / (cw * ch);
    }
}
