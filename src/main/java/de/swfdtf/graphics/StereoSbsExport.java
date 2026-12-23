package de.swfdtf.graphics;

/**
 * Stereoskopischer Side-by-Side-Export ({@code #1774}, CPU-Modell): Konvergenz über einen asymmetrischen
 * Frustum-Versatz, sodass Punkte in der Konvergenzebene ohne Disparität erscheinen, und das Zusammensetzen
 * zweier Augenbilder nebeneinander.
 *
 * @param interpupillaryDistance Augenabstand in Welteinheiten ({@code > 0})
 * @param convergenceDistance    Abstand der Konvergenzebene in Welteinheiten ({@code > 0})
 */
public record StereoSbsExport(double interpupillaryDistance, double convergenceDistance) {

    /**
     * Prüft die Konvergenzparameter.
     *
     * @throws IllegalArgumentException wenn ein Wert nicht endlich oder nicht positiv ist
     */
    public StereoSbsExport {
        if (!(interpupillaryDistance > 0.0) || !Double.isFinite(interpupillaryDistance)) {
            throw new IllegalArgumentException("interpupillaryDistance must be finite and > 0");
        }
        if (!(convergenceDistance > 0.0) || !Double.isFinite(convergenceDistance)) {
            throw new IllegalArgumentException("convergenceDistance must be finite and > 0");
        }
    }

    /**
     * Liefert die Augenposition relativ zur Mitte.
     *
     * @param right {@code true} für das rechte Auge
     * @return {@code +ipd/2} für rechts, {@code -ipd/2} für links
     */
    public double eyeOffset(boolean right) {
        return (right ? 0.5 : -0.5) * interpupillaryDistance;
    }

    /**
     * Projiziert einen Weltpunkt auf die Bildebene des gewählten Auges mit asymmetrischem Frustum-Versatz.
     *
     * @param worldX Weltkoordinate X
     * @param worldZ Tiefe des Punktes ({@code > 0})
     * @param focal  Brennweite in Pixeln
     * @param right  {@code true} für das rechte Auge
     * @return Bildkoordinate X in Pixeln
     * @throws IllegalArgumentException wenn {@code worldZ} nicht positiv ist
     */
    public double projectX(double worldX, double worldZ, double focal, boolean right) {
        if (!(worldZ > 0.0)) {
            throw new IllegalArgumentException("worldZ must be > 0, was: " + worldZ);
        }
        double eye = eyeOffset(right);
        return focal * (worldX - eye) / worldZ + focal * eye / convergenceDistance;
    }

    /**
     * Berechnet die Disparität zwischen rechtem und linkem Bild eines Punktes in Pixeln.
     *
     * @param worldX Weltkoordinate X
     * @param worldZ Tiefe des Punktes ({@code > 0})
     * @param focal  Brennweite in Pixeln
     * @return Disparität {@code xRechts - xLinks}; genau {@code 0} in der Konvergenzebene
     */
    public double disparity(double worldX, double worldZ, double focal) {
        return projectX(worldX, worldZ, focal, true) - projectX(worldX, worldZ, focal, false);
    }

    /**
     * Setzt zwei Augenbilder nebeneinander zu einem Bild mit doppelter Breite zusammen; links steht das linke Auge.
     *
     * @param left   ARGB-Pixel des linken Auges, Zeile für Zeile
     * @param right  ARGB-Pixel des rechten Auges, Zeile für Zeile
     * @param width  Breite eines Augenbildes in Pixeln ({@code > 0})
     * @param height Höhe in Pixeln ({@code > 0})
     * @return ARGB-Pixel des Side-by-Side-Bildes mit der Breite {@code 2 * width}
     * @throws IllegalArgumentException wenn Größen nicht passen
     */
    public static int[] sideBySide(int[] left, int[] right, int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("width und height müssen > 0 sein");
        }
        int expected = width * height;
        if (left.length != expected || right.length != expected) {
            throw new IllegalArgumentException("Augenbilder haben nicht die Größe " + width + "x" + height);
        }
        int outWidth = 2 * width;
        int[] out = new int[outWidth * height];
        for (int y = 0; y < height; y++) {
            System.arraycopy(left, y * width, out, y * outWidth, width);
            System.arraycopy(right, y * width, out, y * outWidth + width, width);
        }
        return out;
    }
}
