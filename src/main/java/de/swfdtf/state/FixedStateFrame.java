package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.zip.CRC32;

/**
 * Rollback-kompatibler Byte-Snapshot eines festen Simulationsticks ({@code #1158}). Die Nutzlast besteht aus dem
 * Tick und einer festen Folge von 64-Bit-Worten (Fixpunkt- oder IEEE-Bits für Bewegung, Physik und Coroutinen).
 * Eine CRC32-Prüfsumme über die gesamte Nutzlast erlaubt den Vergleich zweier Läufe über einen einzigen Wert.
 *
 * @param payload kodierte Nutzlast (Tick gefolgt von den Worten, Big-Endian)
 * @param crc32 CRC32-Prüfsumme der Nutzlast
 */
public record FixedStateFrame(byte[] payload, long crc32) {

    /**
     * Erstellt einen Frame aus Tick und Zustandsworten und berechnet die Prüfsumme.
     *
     * @param tick Simulationstick
     * @param words Zustandsworte
     * @return Frame mit gültiger Prüfsumme
     */
    public static FixedStateFrame of(long tick, long... words) {
        ByteBuffer buf = ByteBuffer.allocate(Long.BYTES * (1 + words.length));
        buf.putLong(tick);
        for (long w : words) {
            buf.putLong(w);
        }
        byte[] payload = buf.array();
        return new FixedStateFrame(payload, checksum(payload));
    }

    /**
     * Prüft, ob die gespeicherte Prüfsumme zur Nutzlast passt.
     *
     * @return {@code true} bei unverfälschter Nutzlast
     */
    public boolean isValid() {
        return checksum(payload) == crc32;
    }

    /**
     * Liefert den Simulationstick des Frames.
     *
     * @return Tick
     */
    public long tick() {
        return ByteBuffer.wrap(payload).getLong();
    }

    /**
     * Liefert die Zustandsworte des Frames.
     *
     * @return Kopie der Worte
     */
    public long[] words() {
        ByteBuffer buf = ByteBuffer.wrap(payload);
        buf.getLong();
        long[] words = new long[(payload.length / Long.BYTES) - 1];
        for (int i = 0; i < words.length; i++) {
            words[i] = buf.getLong();
        }
        return words;
    }

    /**
     * Vergleicht Nutzlast und Prüfsumme.
     *
     * @param other Vergleichsobjekt
     * @return {@code true}, wenn beide Frames identisch sind
     */
    @Override
    public boolean equals(Object other) {
        return other instanceof FixedStateFrame f && crc32 == f.crc32 && Arrays.equals(payload, f.payload);
    }

    /**
     * Berechnet einen Hash passend zu {@link #equals(Object)}.
     *
     * @return Hashwert
     */
    @Override
    public int hashCode() {
        return 31 * Arrays.hashCode(payload) + Long.hashCode(crc32);
    }

    private static long checksum(byte[] payload) {
        CRC32 crc = new CRC32();
        crc.update(payload);
        return crc.getValue();
    }
}
