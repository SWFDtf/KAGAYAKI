package de.swfdtf.math;

import java.util.Arrays;

/**
 * Z-Order-Morton-Kodierung für 2D-Gitterpositionen und Sortierung statischer Instanzdaten ({@code #1509}).
 *
 * <p>Die Bits von {@code x} (gerade Positionen) und {@code y} (ungerade Positionen) werden verschränkt. Benachbarte
 * Sprites im Raum landen dadurch nahe beieinander im Speicher, was die Textur- und Cache-Lokalität erhöht.
 * Koordinaten sind vorzeichenlose 16-Bit-Werte; die Kodierung ist exakt umkehrbar.</p>
 */
public final class MortonSpatialHash {

    /** Maximale Koordinate je Achse (16 Bit). */
    public static final int MAX_COORD = 0xFFFF;

    private MortonSpatialHash() {
    }

    /**
     * Verschränkt zwei 16-Bit-Koordinaten zu einem 32-Bit-Morton-Code.
     *
     * @param x Koordinate in {@code [0, 65535]}
     * @param y Koordinate in {@code [0, 65535]}
     * @return Morton-Code als unsigned {@code int}
     * @throws IllegalArgumentException bei Koordinaten außerhalb von {@code [0, 65535]}
     */
    public static int encode(int x, int y) {
        checkCoord(x);
        checkCoord(y);
        return spread(x) | (spread(y) << 1);
    }

    /**
     * Liefert die x-Koordinate eines Morton-Codes.
     *
     * @param code Morton-Code
     * @return x-Koordinate in {@code [0, 65535]}
     */
    public static int decodeX(int code) {
        return compact(code);
    }

    /**
     * Liefert die y-Koordinate eines Morton-Codes.
     *
     * @param code Morton-Code
     * @return y-Koordinate in {@code [0, 65535]}
     */
    public static int decodeY(int code) {
        return compact(code >>> 1);
    }

    /**
     * Ermittelt die Sortierreihenfolge der Punkte nach Morton-Code.
     *
     * @param x Koordinaten x, je {@code [0, 65535]}
     * @param y Koordinaten y, gleiche Länge wie {@code x}
     * @return Indizes in aufsteigender Morton-Reihenfolge; bei gleichem Code bleibt die Eingabereihenfolge erhalten
     * @throws IllegalArgumentException bei unterschiedlichen Längen oder ungültigen Koordinaten
     */
    public static int[] sortOrder(int[] x, int[] y) {
        if (x.length != y.length) {
            throw new IllegalArgumentException("x und y haben unterschiedliche Länge");
        }
        long[] keys = new long[x.length];
        for (int i = 0; i < x.length; i++) {
            long code = Integer.toUnsignedLong(encode(x[i], y[i]));
            keys[i] = (code << 32) | i;
        }
        Arrays.sort(keys);
        int[] order = new int[x.length];
        for (int i = 0; i < keys.length; i++) {
            order[i] = (int) (keys[i] & 0xFFFFFFFFL);
        }
        return order;
    }

    private static int spread(int v) {
        int r = v & 0xFFFF;
        r = (r | (r << 8)) & 0x00FF00FF;
        r = (r | (r << 4)) & 0x0F0F0F0F;
        r = (r | (r << 2)) & 0x33333333;
        r = (r | (r << 1)) & 0x55555555;
        return r;
    }

    private static int compact(int code) {
        int r = code & 0x55555555;
        r = (r | (r >>> 1)) & 0x33333333;
        r = (r | (r >>> 2)) & 0x0F0F0F0F;
        r = (r | (r >>> 4)) & 0x00FF00FF;
        r = (r | (r >>> 8)) & 0x0000FFFF;
        return r;
    }

    private static void checkCoord(int c) {
        if (c < 0 || c > MAX_COORD) {
            throw new IllegalArgumentException("Koordinate außerhalb [0, 65535]: " + c);
        }
    }
}
