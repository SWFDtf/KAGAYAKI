package de.swfdtf.graphics;

/**
 * Entfernt beim Paketieren überschüssige Mip-Level oberhalb der Zielauflösung ({@code #1579}).
 *
 * <p>Ein Mip-Level bleibt erhalten, wenn seine längere Kante höchstens {@code targetMaxEdge} beträgt. Die größeren
 * Level davor werden verworfen. Für das Zielprofil 720p ist die Zielkante {@link #TARGET_720P_EDGE}, weil ein
 * 720p-Bild an der Längsseite höchstens 1280 Pixel braucht. Diese Klasse rechnet die Größen nach; ein CLI-Exporter
 * für ganze Pakete ist noch nicht gebaut.
 */
public final class BuildAssetOptimizer {

    /** Längere Kante des Zielprofils 720p in Pixeln. */
    public static final int TARGET_720P_EDGE = 1280;

    private BuildAssetOptimizer() {
    }

    /**
     * Ergebnis einer Optimierung.
     *
     * @param firstKeptLevel erster erhaltener Mip-Level, 0 ist die Basisstufe
     * @param originalBytes Speicher der vollständigen Mip-Kette
     * @param optimizedBytes Speicher nach dem Entfernen der überschüssigen Level
     */
    public record Report(int firstKeptLevel, long originalBytes, long optimizedBytes) {

        /**
         * Relative Verkleinerung in Prozent.
         *
         * @return Anteil der eingesparten Bytes, {@code 0..100}
         */
        public double reductionPercent() {
            return originalBytes == 0 ? 0.0 : 100.0 * (originalBytes - optimizedBytes) / originalBytes;
        }
    }

    /**
     * Berechnet den Speicher einer Textur mit vollständiger und gekürzter Mip-Kette.
     *
     * @param width Breite der Basisstufe in Pixeln, positiv
     * @param height Höhe der Basisstufe in Pixeln, positiv
     * @param bytesPerPixel Bytes je Pixel, positiv
     * @param targetMaxEdge größte erlaubte lange Kante der erhaltenen Stufen, positiv
     * @return Speicherbilanz
     */
    public static Report optimize(int width, int height, int bytesPerPixel, int targetMaxEdge) {
        if (width <= 0 || height <= 0 || bytesPerPixel <= 0 || targetMaxEdge <= 0) {
            throw new IllegalArgumentException("Alle Größen müssen positiv sein");
        }
        long original = 0;
        long optimized = 0;
        int firstKept = -1;
        int w = width;
        int h = height;
        for (int level = 0;; level++) {
            long bytes = (long) w * h * bytesPerPixel;
            original += bytes;
            if (firstKept < 0 && Math.max(w, h) <= targetMaxEdge) {
                firstKept = level;
            }
            if (firstKept >= 0) {
                optimized += bytes;
            }
            if (w == 1 && h == 1) {
                break;
            }
            w = Math.max(1, w / 2);
            h = Math.max(1, h / 2);
        }
        return new Report(firstKept, original, optimized);
    }
}
