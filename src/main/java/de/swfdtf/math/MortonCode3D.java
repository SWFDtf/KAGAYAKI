package de.swfdtf.math;

/**
 * Bitverschränkte 3D-Morton-Codes (Z-Order) für 10-Bit-Gitterkoordinaten ({@code #1702}).
 *
 * <p>Die Bits von {@code x}, {@code y} und {@code z} werden zu einem 30-Bit-{@code int} verschränkt
 * ({@code ... z2 y2 x2 z1 y1 x1 z0 y0 x0}). Räumlich benachbarte Zellen liegen dadurch im Speicher nahe beieinander,
 * was Clustered- und Probe-Lookups cache-freundlich macht. Koordinaten liegen im Bereich {@code 0..1023}; die
 * Abbildung ist für alle {@code 2^30} Kombinationen bijektiv umkehrbar.</p>
 */
public final class MortonCode3D {

    /** Größte zulässige Koordinate je Achse (10 Bit). */
    public static final int MAX_COORD = 1023;

    private MortonCode3D() {
    }

    /**
     * Verschränkt drei 10-Bit-Koordinaten zu einem 30-Bit-Code.
     *
     * @param x x-Koordinate, {@code 0..1023}
     * @param y y-Koordinate, {@code 0..1023}
     * @param z z-Koordinate, {@code 0..1023}
     * @return Morton-Code im Bereich {@code 0 .. 2^30 - 1}
     * @throws IllegalArgumentException wenn eine Koordinate außerhalb von {@code 0..1023} liegt
     */
    public static int encode(int x, int y, int z) {
        checkRange(x);
        checkRange(y);
        checkRange(z);
        return spreadBits(x) | (spreadBits(y) << 1) | (spreadBits(z) << 2);
    }

    /**
     * Liefert die x-Koordinate eines Morton-Codes.
     *
     * @param code Morton-Code, {@code 0 .. 2^30 - 1}
     * @return x-Koordinate
     */
    public static int decodeX(int code) {
        return compactBits(code);
    }

    /**
     * Liefert die y-Koordinate eines Morton-Codes.
     *
     * @param code Morton-Code, {@code 0 .. 2^30 - 1}
     * @return y-Koordinate
     */
    public static int decodeY(int code) {
        return compactBits(code >>> 1);
    }

    /**
     * Liefert die z-Koordinate eines Morton-Codes.
     *
     * @param code Morton-Code, {@code 0 .. 2^30 - 1}
     * @return z-Koordinate
     */
    public static int decodeZ(int code) {
        return compactBits(code >>> 2);
    }

    private static void checkRange(int v) {
        if (v < 0 || v > MAX_COORD) {
            throw new IllegalArgumentException("Koordinate ausserhalb 0..1023: " + v);
        }
    }

    /** Spreizt die 10 niederwertigen Bits so, dass zwischen je zwei Bits zwei Nullen stehen. */
    private static int spreadBits(int v) {
        int r = v & 0x3FF;
        r = (r | (r << 16)) & 0x030000FF;
        r = (r | (r << 8)) & 0x0300F00F;
        r = (r | (r << 4)) & 0x030C30C3;
        r = (r | (r << 2)) & 0x09249249;
        return r;
    }

    /** Umkehrung von {@link #spreadBits(int)}: sammelt jedes dritte Bit ab Position 0 ein. */
    private static int compactBits(int v) {
        int r = v & 0x09249249;
        r = (r | (r >>> 2)) & 0x030C30C3;
        r = (r | (r >>> 4)) & 0x0300F00F;
        r = (r | (r >>> 8)) & 0x030000FF;
        r = (r | (r >>> 16)) & 0x000003FF;
        return r;
    }
}
