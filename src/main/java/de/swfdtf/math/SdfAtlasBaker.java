package de.swfdtf.math;

/**
 * Backt hochauflösende Alpha-Masken in kompakte 8-Bit-Signed-Distance-Kacheln ({@code #1467}).
 *
 * <p>Die Distanz kommt aus der exakten euklidischen Distanztransformation von {@link JumpFloodSDF2D} (Referenz
 * für Dead-Reckoning). Pro Kachelpixel wird das Distanzfeld bilinear an der entsprechenden Quellposition
 * abgetastet, in Kachelpixel umgerechnet und auf einen Wert {@code [0, 255]} abgebildet. Wert {@code 128}
 * entspricht Distanz 0 (Kante). Positive Distanzen liegen außen, negative innen. Die Kodierung umfasst
 * {@code ±spread} Kachelpixel.</p>
 *
 * <p>Ein Atlas aus {@code n} Kacheln ist ein quadratisches Raster aus {@code ceil(sqrt(n))} Spalten.</p>
 */
public final class SdfAtlasBaker {

    private static final int MID = 128;

    private SdfAtlasBaker() {
    }

    /**
     * Backt eine einzelne Kachel.
     *
     * @param mask    Alpha-Maske der Quelle, {@code srcSize²} Werte, {@code != 0} = innen
     * @param srcSize Kantenlänge der quadratischen Quelle in Pixeln
     * @param tile    Kantenlänge der Kachel in Pixeln, {@code 1 … srcSize}
     * @param spread  Kodierbereich in Kachelpixeln, positiv
     * @return Kachel mit {@code tile²} Bytes, zeilenweise von oben
     * @throws IllegalArgumentException bei ungültigen Größen
     */
    public static byte[] bakeTile(byte[] mask, int srcSize, int tile, double spread) {
        validate(mask, srcSize, tile, spread);
        float[] sdf = JumpFloodSDF2D.exactSignedDistance(mask, srcSize, srcSize);
        double scale = srcSize / (double) tile;
        byte[] out = new byte[tile * tile];
        for (int y = 0; y < tile; y++) {
            double sy = (y + 0.5) * scale - 0.5;
            for (int x = 0; x < tile; x++) {
                double sx = (x + 0.5) * scale - 0.5;
                double d = bilinear(sdf, srcSize, sx, sy) / scale;
                out[y * tile + x] = encode(d, spread);
            }
        }
        return out;
    }

    /**
     * Backt einen Atlas aus mehreren Quellmasken in ein quadratisches Raster.
     *
     * @param masks   Alpha-Masken aller Icons, je {@code srcSize²} Werte
     * @param srcSize Kantenlänge jeder Quelle
     * @param tile    Kachelgröße in Pixeln
     * @param spread  Kodierbereich in Kachelpixeln
     * @return Atlas mit {@code cols·tile} Kantenlänge, {@code cols = ceil(sqrt(masks.length))}
     * @throws IllegalArgumentException bei ungültigen Größen oder leerer Liste
     */
    public static byte[] bakeAtlas(byte[][] masks, int srcSize, int tile, double spread) {
        if (masks.length == 0) {
            throw new IllegalArgumentException("Atlas braucht mindestens ein Icon");
        }
        int cols = (int) Math.ceil(Math.sqrt(masks.length));
        int side = cols * tile;
        byte[] atlas = new byte[side * side];
        for (int i = 0; i < masks.length; i++) {
            byte[] t = bakeTile(masks[i], srcSize, tile, spread);
            int ox = (i % cols) * tile;
            int oy = (i / cols) * tile;
            for (int y = 0; y < tile; y++) {
                System.arraycopy(t, y * tile, atlas, (oy + y) * side + ox, tile);
            }
        }
        return atlas;
    }

    /**
     * Dekodiert einen Kachelwert zurück in eine Distanz.
     *
     * @param value  Kachelbyte (unsigned 0 … 255)
     * @param spread Kodierbereich in Kachelpixeln, der beim Backen verwendet wurde
     * @return Distanz in Kachelpixeln, außen positiv
     */
    public static double decode(byte value, double spread) {
        return (MID - (value & 0xFF)) * spread / MID;
    }

    private static byte encode(double d, double spread) {
        double v = MID - d * MID / spread;
        long r = Math.round(v);
        return (byte) Math.min(255, Math.max(0, r));
    }

    private static double bilinear(float[] g, int size, double x, double y) {
        double cx = Math.min(size - 1, Math.max(0, x));
        double cy = Math.min(size - 1, Math.max(0, y));
        int x0 = (int) Math.floor(cx);
        int y0 = (int) Math.floor(cy);
        int x1 = Math.min(size - 1, x0 + 1);
        int y1 = Math.min(size - 1, y0 + 1);
        double fx = cx - x0;
        double fy = cy - y0;
        double top = g[y0 * size + x0] * (1 - fx) + g[y0 * size + x1] * fx;
        double bottom = g[y1 * size + x0] * (1 - fx) + g[y1 * size + x1] * fx;
        return top * (1 - fy) + bottom * fy;
    }

    private static void validate(byte[] mask, int srcSize, int tile, double spread) {
        if (srcSize < 1 || mask.length != srcSize * srcSize) {
            throw new IllegalArgumentException("Maskengröße passt nicht zu srcSize " + srcSize);
        }
        if (tile < 1 || tile > srcSize) {
            throw new IllegalArgumentException("Kachelgröße muss in [1, srcSize] liegen: " + tile);
        }
        if (!(spread > 0)) {
            throw new IllegalArgumentException("Spread muss positiv sein");
        }
    }
}
