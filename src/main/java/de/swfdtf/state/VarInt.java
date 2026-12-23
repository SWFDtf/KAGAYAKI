package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

/** Gemeinsame Varint-Hilfen (LEB128 und Zigzag) für die Stream-Codecs des Pakets {@code state}. */
final class VarInt {

    private VarInt() {
    }

    /**
     * Schreibt eine vorzeichenlose Zahl als LEB128.
     *
     * @param out Ziel
     * @param value Wert (als vorzeichenlos interpretiert)
     */
    static void writeUnsigned(ByteArrayOutputStream out, long value) {
        long v = value;
        while ((v & ~0x7FL) != 0) {
            out.write((int) ((v & 0x7F) | 0x80));
            v >>>= 7;
        }
        out.write((int) v);
    }

    /**
     * Liest eine mit {@link #writeUnsigned(ByteArrayOutputStream, long)} geschriebene Zahl.
     *
     * @param in Quelle
     * @return gelesener Wert
     */
    static long readUnsigned(ByteBuffer in) {
        long result = 0;
        int shift = 0;
        byte b;
        do {
            b = in.get();
            result |= (long) (b & 0x7F) << shift;
            shift += 7;
        } while ((b & 0x80) != 0);
        return result;
    }

    /**
     * Bildet eine vorzeichenbehaftete Zahl auf eine vorzeichenlose ab (Zigzag).
     *
     * @param v Wert
     * @return Zigzag-kodierter Wert
     */
    static long zigzag(long v) {
        return (v << 1) ^ (v >> 63);
    }

    /**
     * Kehrt {@link #zigzag(long)} um.
     *
     * @param v Zigzag-kodierter Wert
     * @return ursprünglicher Wert
     */
    static long unzigzag(long v) {
        return (v >>> 1) ^ -(v & 1);
    }
}
