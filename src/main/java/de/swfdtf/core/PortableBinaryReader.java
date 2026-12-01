package de.swfdtf.core;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.zip.CRC32;

/**
 * Liest Datensätze im portablen Binärformat von {@link PortableBinaryWriter} ({@code #5448}).
 *
 * <p>Der Konstruktor prüft Kennung, Formatversion und CRC-32; Feldzugriffe prüfen die verbleibende Länge. Jeder
 * Formatfehler wird als {@link SaveCorruptionException} gemeldet.</p>
 */
public final class PortableBinaryReader {

    private final byte[] data;
    private final int end;
    private final int formatVersion;
    private final int schemaVersion;
    private final String schemaTag;
    private int position;

    /**
     * Öffnet einen Datensatz und prüft Header und Prüfsumme.
     *
     * @param data vollständiges Byteabbild inklusive Trailer
     * @throws SaveCorruptionException bei falscher Kennung, unbekannter Formatversion, Kürzung oder CRC-Fehler
     */
    public PortableBinaryReader(byte[] data) {
        this.data = Objects.requireNonNull(data, "data must not be null");
        if (data.length < 14) {
            throw new SaveCorruptionException("Portable record too short: " + data.length + " bytes");
        }
        this.end = data.length - 4;
        CRC32 crc = new CRC32();
        crc.update(data, 0, end);
        long stored = 0;
        for (int i = 0; i < 4; i++) {
            stored |= (data[end + i] & 0xFFL) << (8 * i);
        }
        if (stored != crc.getValue()) {
            throw new SaveCorruptionException("Portable record checksum mismatch");
        }
        String magic = new String(data, 0, 4, StandardCharsets.US_ASCII);
        if (!PortableBinaryWriter.MAGIC.equals(magic)) {
            throw new SaveCorruptionException("Not a portable record (magic '" + magic + "')");
        }
        position = 4;
        formatVersion = readU16();
        if (formatVersion != PortableBinaryWriter.FORMAT_VERSION) {
            throw new SaveCorruptionException("Unsupported portable format version " + formatVersion);
        }
        schemaVersion = readU16();
        int tagLength = readU16();
        require(tagLength);
        schemaTag = new String(data, position, tagLength, StandardCharsets.UTF_8);
        position += tagLength;
    }

    /**
     * Liefert die Containerformat-Version.
     *
     * @return Formatversion
     */
    public int formatVersion() {
        return formatVersion;
    }

    /**
     * Liefert die Schemaversion der Nutzlast.
     *
     * @return Schemaversion
     */
    public int schemaVersion() {
        return schemaVersion;
    }

    /**
     * Liefert die Schemakennung.
     *
     * @return Tag
     */
    public String schemaTag() {
        return schemaTag;
    }

    /**
     * Liefert die noch ungelesenen Nutzlastbytes.
     *
     * @return verbleibende Bytes vor dem Trailer
     */
    public int remaining() {
        return end - position;
    }

    /**
     * Liest ein vorzeichenloses Byte.
     *
     * @return Wert {@code 0..255}
     * @throws SaveCorruptionException bei Kürzung
     */
    public int readU8() {
        require(1);
        return data[position++] & 0xFF;
    }

    /**
     * Liest ein vorzeichenbehaftetes Byte.
     *
     * @return Wert
     * @throws SaveCorruptionException bei Kürzung
     */
    public byte readI8() {
        return (byte) readU8();
    }

    /**
     * Liest einen Wahrheitswert.
     *
     * @return Wert
     * @throws SaveCorruptionException bei Kürzung oder ungültigem Byte
     */
    public boolean readBool() {
        int value = readU8();
        if (value > 1) {
            throw new SaveCorruptionException("Invalid boolean byte " + value);
        }
        return value == 1;
    }

    /**
     * Liest eine vorzeichenlose 16-Bit-Ganzzahl.
     *
     * @return Wert {@code 0..65535}
     * @throws SaveCorruptionException bei Kürzung
     */
    public int readU16() {
        require(2);
        int value = (data[position] & 0xFF) | (data[position + 1] & 0xFF) << 8;
        position += 2;
        return value;
    }

    /**
     * Liest eine vorzeichenbehaftete 16-Bit-Ganzzahl.
     *
     * @return Wert
     * @throws SaveCorruptionException bei Kürzung
     */
    public short readI16() {
        return (short) readU16();
    }

    /**
     * Liest eine vorzeichenlose 32-Bit-Ganzzahl.
     *
     * @return Wert {@code 0..4294967295}
     * @throws SaveCorruptionException bei Kürzung
     */
    public long readU32() {
        return readI32() & 0xFFFFFFFFL;
    }

    /**
     * Liest eine vorzeichenbehaftete 32-Bit-Ganzzahl.
     *
     * @return Wert
     * @throws SaveCorruptionException bei Kürzung
     */
    public int readI32() {
        require(4);
        int value = (data[position] & 0xFF)
                | (data[position + 1] & 0xFF) << 8
                | (data[position + 2] & 0xFF) << 16
                | (data[position + 3] & 0xFF) << 24;
        position += 4;
        return value;
    }

    /**
     * Liest eine vorzeichenbehaftete 64-Bit-Ganzzahl.
     *
     * @return Wert
     * @throws SaveCorruptionException bei Kürzung
     */
    public long readI64() {
        long low = readI32() & 0xFFFFFFFFL;
        long high = readI32() & 0xFFFFFFFFL;
        return low | high << 32;
    }

    /**
     * Liest eine 32-Bit-Gleitkommazahl.
     *
     * @return Wert
     * @throws SaveCorruptionException bei Kürzung
     */
    public float readF32() {
        return Float.intBitsToFloat(readI32());
    }

    /**
     * Liest eine 64-Bit-Gleitkommazahl.
     *
     * @return Wert
     * @throws SaveCorruptionException bei Kürzung
     */
    public double readF64() {
        return Double.longBitsToDouble(readI64());
    }

    /**
     * Liest eine UTF-8-Zeichenkette.
     *
     * @return Zeichenkette
     * @throws SaveCorruptionException bei Kürzung
     */
    public String readString() {
        return new String(readBytes(), StandardCharsets.UTF_8);
    }

    /**
     * Liest ein längenpräfixiertes Bytefeld.
     *
     * @return Bytes
     * @throws SaveCorruptionException bei Kürzung oder negativer Länge
     */
    public byte[] readBytes() {
        long length = readU32();
        if (length > remaining()) {
            throw new SaveCorruptionException("Field length " + length + " exceeds record (" + remaining() + ")");
        }
        byte[] out = new byte[(int) length];
        System.arraycopy(data, position, out, 0, out.length);
        position += out.length;
        return out;
    }

    private void require(int count) {
        if (count > end - position) {
            throw new SaveCorruptionException("Portable record truncated at offset " + position);
        }
    }
}
