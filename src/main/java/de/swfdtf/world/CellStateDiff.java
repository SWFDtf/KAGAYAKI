package de.swfdtf.world;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;

/**
 * Kompaktes Delta-Format für die Objektzustände einer Partition-Zelle ({@code #3851}).
 *
 * <p>Der Zustand jedes statischen Props ist ein {@code long} (z. B. Flags: Truhe geöffnet, Baum gefällt, Wand
 * zerstört, dazu Lebenspunkte). Gespeichert werden nur Props, deren Zustand vom Initialzustand abweicht:</p>
 * <pre>
 * byte    Version (1)
 * varint  Zellindex
 * varint  Anzahl Props der Zelle (Konsistenzprüfung beim Wiederherstellen)
 * varint  Anzahl geänderter Props
 * je Änderung: varint Indexabstand zum vorigen geänderten Prop, varint (neu XOR initial)
 * short   Prüfsumme (CRC-32, untere 16 Bit) über alle vorherigen Bytes
 * </pre>
 * <p>Ein XOR gegen den Initialzustand hält typische Flag-Änderungen bei einem Byte; unveränderte Props kosten nichts.
 * Das Laden des Initialzustands (Level-Daten) ist Aufgabe des Aufrufers.</p>
 */
public final class CellStateDiff {

    /** Formatversion. */
    public static final int VERSION = 1;

    private CellStateDiff() {
    }

    /**
     * Serialisiert die Abweichungen.
     *
     * @param cellIndex Zellindex
     * @param initial   Initialzustand aller Props
     * @param current   aktueller Zustand (gleiche Länge)
     * @return Delta als Bytefolge
     */
    public static byte[] diff(int cellIndex, long[] initial, long[] current) {
        if (initial.length != current.length) {
            throw new IllegalArgumentException("state arrays must have the same length");
        }
        int changed = 0;
        for (int i = 0; i < initial.length; i++) {
            if (initial[i] != current[i]) {
                changed++;
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(16 + changed * 4);
        out.write(VERSION);
        writeVarint(out, cellIndex);
        writeVarint(out, initial.length);
        writeVarint(out, changed);
        int previous = 0;
        for (int i = 0; i < initial.length; i++) {
            if (initial[i] != current[i]) {
                writeVarint(out, i - previous);
                writeVarint(out, initial[i] ^ current[i]);
                previous = i;
            }
        }
        byte[] body = out.toByteArray();
        int crc = checksum(body, body.length);
        byte[] result = Arrays.copyOf(body, body.length + 2);
        result[body.length] = (byte) (crc >>> 8);
        result[body.length + 1] = (byte) crc;
        return result;
    }

    /**
     * Zellindex eines Deltas.
     *
     * @param diff Delta
     * @return Zellindex
     */
    public static int cellIndex(byte[] diff) {
        int[] pos = {1};
        verify(diff);
        return (int) readVarint(diff, pos);
    }

    /**
     * Stellt den Zustand durch Anwenden des Deltas auf den Initialzustand her.
     *
     * @param diff    Delta
     * @param initial Initialzustand
     * @return neuer Zustandsvektor
     * @throws IllegalArgumentException bei beschädigten Daten oder abweichender Propzahl
     */
    public static long[] apply(byte[] diff, long[] initial) {
        verify(diff);
        int[] pos = {1};
        readVarint(diff, pos);
        long count = readVarint(diff, pos);
        if (count != initial.length) {
            throw new IllegalArgumentException("prop count mismatch: " + count + " != " + initial.length);
        }
        long changed = readVarint(diff, pos);
        long[] state = initial.clone();
        int index = 0;
        for (long c = 0; c < changed; c++) {
            index += (int) readVarint(diff, pos);
            if (index < 0 || index >= state.length) {
                throw new IllegalArgumentException("prop index out of range");
            }
            state[index] ^= readVarint(diff, pos);
        }
        return state;
    }

    private static void verify(byte[] diff) {
        if (diff.length < 6 || diff[0] != VERSION) {
            throw new IllegalArgumentException("invalid cell diff");
        }
        int crc = checksum(diff, diff.length - 2);
        if (diff[diff.length - 2] != (byte) (crc >>> 8) || diff[diff.length - 1] != (byte) crc) {
            throw new IllegalArgumentException("cell diff checksum mismatch");
        }
    }

    private static int checksum(byte[] data, int length) {
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(data, 0, length);
        return (int) crc.getValue() & 0xFFFF;
    }

    static void writeVarint(ByteArrayOutputStream out, long value) {
        long v = value;
        while ((v & ~0x7FL) != 0) {
            out.write((int) ((v & 0x7F) | 0x80));
            v >>>= 7;
        }
        out.write((int) v);
    }

    static long readVarint(byte[] data, int[] pos) {
        long result = 0;
        int shift = 0;
        while (true) {
            if (pos[0] >= data.length || shift > 63) {
                throw new IllegalArgumentException("truncated varint");
            }
            int b = data[pos[0]++] & 0xFF;
            result |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return result;
            }
            shift += 7;
        }
    }
}
