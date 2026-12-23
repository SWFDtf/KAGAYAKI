package de.swfdtf.graphics;

/**
 * Pinselstrich-Maske ({@code #1619}): wandelt eine SDF-Form in Strichdeckung um. Das Strichfeld ist im Weltraum
 * verankert. Es hängt nur von Weltkoordinaten ab und nicht von Kameraposition oder Zeit, daher bleiben Striche beim
 * Schwenken an ihrer Welt-Stelle und flimmern nicht im Bildschirmraum. Die Klasse ist CPU-seitig und nicht als
 * Ölmalerei-Shader umgesetzt.
 */
public final class BrushStrokePainter {

    /** Kantenlänge einer Strich-Zelle in Welteinheiten. */
    public static final double STROKE_CELL = 4.0;

    /** Signierte Distanzfunktion einer Form in Weltkoordinaten; negativ innerhalb der Form. */
    @FunctionalInterface
    public interface Sdf {

        /**
         * Signierte Distanz eines Weltpunkts zur Form.
         *
         * @param worldX Weltkoordinate x
         * @param worldY Weltkoordinate y
         * @return negative Werte innerhalb der Form, positive außerhalb
         */
        double distance(double worldX, double worldY);
    }

    private BrushStrokePainter() {
    }

    /**
     * Strichwert an einem Weltpunkt, im Bereich [0, 1). Der Wert ist eine Hash-Funktion der Strich-Zelle und nicht
     * von Kamera oder Zeit abhängig.
     *
     * @param worldX Weltkoordinate x
     * @param worldY Weltkoordinate y
     * @return Strichwert
     */
    public static double strokeValue(double worldX, double worldY) {
        long cx = (long) Math.floor(worldX / STROKE_CELL);
        long cy = (long) Math.floor(worldY / STROKE_CELL);
        long h = cx * 0x9E3779B97F4A7C15L ^ cy * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    /**
     * Malt eine Maske für ein Kamera-Fenster. Pixel {@code (px, py)} entspricht Weltpunkt
     * {@code (px + cameraX, py + cameraY)}.
     *
     * @param sdf Form in Weltkoordinaten
     * @param width Breite in Pixeln (> 0)
     * @param height Höhe in Pixeln (> 0)
     * @param cameraX Kameraversatz x in Welteinheiten
     * @param cameraY Kameraversatz y in Welteinheiten
     * @return Deckung je Pixel, zeilenweise, Länge {@code width * height}
     * @throws IllegalArgumentException bei ungültiger Größe
     */
    public static double[] paint(Sdf sdf, int width, int height, double cameraX, double cameraY) {
        if (sdf == null || width <= 0 || height <= 0) {
            throw new IllegalArgumentException("SDF und positive Größe erforderlich");
        }
        double[] out = new double[width * height];
        for (int py = 0; py < height; py++) {
            for (int px = 0; px < width; px++) {
                double wx = px + cameraX;
                double wy = py + cameraY;
                out[py * width + px] = sdf.distance(wx, wy) <= 0 ? strokeValue(wx, wy) : 0;
            }
        }
        return out;
    }
}
