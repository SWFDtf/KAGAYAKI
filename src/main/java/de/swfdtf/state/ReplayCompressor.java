package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

/**
 * Verlustfreier Kompressor für Speedrun-Eingaben ({@code #1198}): gleiche aufeinanderfolgende Eingabemasken werden als
 * Lauf {@code (Länge, Maske)} gespeichert (Run-Length-Encoding). Die Maske wird auf die tatsächlich benutzte Bitbreite
 * gepackt, also nur so viele Bytes wie die höchste gesetzte Bitstelle aller Frames verlangt.
 *
 * <p>Format (Big-Endian Header): {@code int frames}, {@code byte maskBytes}, danach je Lauf ein LEB128-Längenwert und
 * {@code maskBytes} Bytes der Maske in Little-Endian-Reihenfolge.</p>
 */
public final class ReplayCompressor {

    private static final int HEADER_BYTES = Integer.BYTES + Byte.BYTES;

    private ReplayCompressor() {
    }

    /**
     * Komprimiert die Eingabemasken aller Frames.
     *
     * @param masks Eingabemaske je Frame (bis zu 64 Bit)
     * @return komprimierte Bytes
     */
    public static byte[] encode(long[] masks) {
        long union = 0;
        for (long m : masks) {
            union |= m;
        }
        int bits = 64 - Long.numberOfLeadingZeros(union);
        int maskBytes = Math.max(1, (bits + 7) / 8);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(ByteBuffer.allocate(HEADER_BYTES).putInt(masks.length).put((byte) maskBytes).array());
        int i = 0;
        while (i < masks.length) {
            int j = i;
            while (j < masks.length && masks[j] == masks[i]) {
                j++;
            }
            VarInt.writeUnsigned(out, j - i);
            for (int b = 0; b < maskBytes; b++) {
                out.write((int) (masks[i] >>> (8 * b)) & 0xFF);
            }
            i = j;
        }
        return out.toByteArray();
    }

    /**
     * Entpackt einen mit {@link #encode(long[])} erzeugten Strom verlustfrei.
     *
     * @param data komprimierte Bytes
     * @return Eingabemasken in Frame-Reihenfolge
     * @throws IllegalArgumentException wenn ein Lauf die Frame-Anzahl überschreitet
     */
    public static long[] decode(byte[] data) {
        ByteBuffer in = ByteBuffer.wrap(data);
        int frames = in.getInt();
        int maskBytes = in.get();
        long[] masks = new long[frames];
        int pos = 0;
        while (pos < frames) {
            long run = VarInt.readUnsigned(in);
            if (run < 1 || run > frames - pos) {
                throw new IllegalArgumentException("Ungültige Lauflänge " + run + " an Frame " + pos);
            }
            long mask = 0;
            for (int b = 0; b < maskBytes; b++) {
                mask |= (long) (in.get() & 0xFF) << (8 * b);
            }
            for (int k = 0; k < run; k++) {
                masks[pos++] = mask;
            }
        }
        return masks;
    }
}
