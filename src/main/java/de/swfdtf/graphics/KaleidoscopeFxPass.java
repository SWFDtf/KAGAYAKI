package de.swfdtf.graphics;

/**
 * Kaleidoskop- und Radial-Symmetrie-Post-Pass (#1569), CPU-Referenz.
 *
 * <p>Der Szenen-Output wird um den Bildmittelpunkt in {@code N} Radialsektoren gespiegelt. Jeder Sektor der
 * Breite {@code s = 2π / N} wird auf seine erste Hälfte gefaltet. Das Ergebnis ist an allen Sektorgrenzen stetig,
 * ohne UV-Sprung. Nur gerade Sektorzahlen ab 4 sind erlaubt.</p>
 */
public final class KaleidoscopeFxPass {

    private final int sectors;

    /**
     * Erzeugt den Pass.
     *
     * @param sectors Anzahl der Radialsektoren; gerade und mindestens 4
     * @throws IllegalArgumentException wenn die Sektorzahl ungerade oder kleiner als 4 ist
     */
    public KaleidoscopeFxPass(int sectors) {
        if (sectors < 4 || sectors % 2 != 0) {
            throw new IllegalArgumentException("Sektorzahl muss gerade und mindestens 4 sein: " + sectors);
        }
        this.sectors = sectors;
    }

    /**
     * Bildet eine Quell-UV auf die gespiegelte UV ab. Der Mittelpunkt ist (0.5, 0.5).
     *
     * @param u horizontale Koordinate 0 bis 1
     * @param v vertikale Koordinate 0 bis 1
     * @return {@code {u', v'}} im Sektor der ersten Hälfte
     */
    public double[] mapUv(double u, double v) {
        double dx = u - 0.5;
        double dy = v - 0.5;
        double radius = Math.hypot(dx, dy);
        double theta = Math.atan2(dy, dx);
        if (theta < 0) {
            theta += 2 * Math.PI;
        }
        double folded = foldAngle(theta, sectors);
        return new double[] {0.5 + radius * Math.cos(folded), 0.5 + radius * Math.sin(folded)};
    }

    /**
     * Wendet den Pass auf ein Bild an (Nearest-Neighbour-Sampling).
     *
     * @param argb   Eingabepixel als ARGB, Länge {@code width * height}
     * @param width  Bildbreite
     * @param height Bildhöhe
     * @return gespiegeltes Bild gleicher Größe
     * @throws IllegalArgumentException bei falscher Pixelanzahl
     */
    public int[] apply(int[] argb, int width, int height) {
        if (width < 1 || height < 1 || argb.length != width * height) {
            throw new IllegalArgumentException("Pixelanzahl passt nicht zur Größe");
        }
        int[] out = new int[argb.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double[] uv = mapUv((x + 0.5) / width, (y + 0.5) / height);
                int sx = clampIndex((int) Math.floor(uv[0] * width), width);
                int sy = clampIndex((int) Math.floor(uv[1] * height), height);
                out[y * width + x] = argb[sy * width + sx];
            }
        }
        return out;
    }

    /**
     * Faltet einen Winkel in die erste Hälfte seines Sektors.
     *
     * @param theta Winkel in [0, 2π)
     * @param n     Sektorzahl
     * @return gefalteter Winkel in [0, π/N]
     */
    static double foldAngle(double theta, int n) {
        double sector = 2 * Math.PI / n;
        double t = theta % sector;
        if (t > sector / 2) {
            t = sector - t;
        }
        return t;
    }

    /**
     * Begrenzt einen Pixelindex auf den Bildbereich.
     *
     * @param index Index
     * @param size  Bildgröße in dieser Achse
     * @return begrenzter Index
     */
    private static int clampIndex(int index, int size) {
        return Math.max(0, Math.min(size - 1, index));
    }
}
