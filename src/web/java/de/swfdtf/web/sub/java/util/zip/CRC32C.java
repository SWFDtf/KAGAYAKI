package de.swfdtf.web.sub.java.util.zip;

import java.util.zip.Checksum;

/**
 * Web-Fassung von {@code java.util.zip.CRC32C} (Castagnoli), die der TeaVM-Klassenbibliothek fehlt. Ersetzt die
 * JDK-Klasse über {@code WebSubstitutionPolicy} ({@code #2421}).
 */
public final class CRC32C implements Checksum {

    private static final int[] TABLE = table();

    private int crc = -1;

    /** Erzeugt eine Prüfsumme im Startzustand. */
    public CRC32C() {
    }

    // Slicing-by-4: vier Tabellen hintereinander in einem Feld.
    private static int[] table() {
        int[] table = new int[1024];
        for (int i = 0; i < 256; i++) {
            int c = i;
            for (int bit = 0; bit < 8; bit++) {
                c = (c & 1) != 0 ? (c >>> 1) ^ 0x82F63B78 : c >>> 1;
            }
            table[i] = c;
        }
        for (int i = 256; i < 1024; i++) {
            table[i] = (table[i - 256] >>> 8) ^ table[table[i - 256] & 0xFF];
        }
        return table;
    }

    @Override
    public void update(int b) {
        crc = (crc >>> 8) ^ TABLE[(crc ^ b) & 0xFF];
    }

    @Override
    public void update(byte[] data, int offset, int length) {
        int c = crc;
        int i = offset;
        int end = offset + length;
        for (; i + 4 <= end; i += 4) {
            c ^= (data[i] & 0xFF) | (data[i + 1] & 0xFF) << 8 | (data[i + 2] & 0xFF) << 16 | data[i + 3] << 24;
            c = TABLE[768 + (c & 0xFF)] ^ TABLE[512 + (c >>> 8 & 0xFF)] ^ TABLE[256 + (c >>> 16 & 0xFF)]
                    ^ TABLE[c >>> 24];
        }
        for (; i < end; i++) {
            c = (c >>> 8) ^ TABLE[(c ^ data[i]) & 0xFF];
        }
        crc = c;
    }

    @Override
    public long getValue() {
        return ~crc & 0xFFFFFFFFL;
    }

    @Override
    public void reset() {
        crc = -1;
    }
}
