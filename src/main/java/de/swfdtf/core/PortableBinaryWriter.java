package de.swfdtf.core;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;
import java.util.zip.CRC32;

/**
 * Portable Binärserialisierung für Spielstände und Caches ({@code #5448}).
 *
 * <p>Das Layout ist unabhängig von Plattform, JVM und nativer Bytereihenfolge fest definiert:</p>
 * <pre>
 *   Header : "KPB1" (4 Byte ASCII) · u16 Formatversion · u16 Schemaversion · u16 Taglänge · Tag (UTF-8)
 *   Nutzlast: Felder in Schreibreihenfolge, jede Ganzzahl Little-Endian mit expliziter Breite
 *   Trailer: u32 CRC-32 (IEEE) über Header und Nutzlast
 * </pre>
 * <p>Gleitkommazahlen werden als IEEE-754-Bitmuster geschrieben, {@code NaN} kanonisch
 * ({@link Float#floatToIntBits(float)}/{@link Double#doubleToLongBits(double)}). Zeichenketten sind
 * {@code u32 Länge + UTF-8}. Die Klasse nutzt bewusst weder {@code ByteBuffer} noch native Bytereihenfolge,
 * Reflexion oder Dateisystem-APIs und kommt mit Java-8-Sprachmitteln aus, damit dieselbe Quelle unverändert auf
 * x86_64, ARM64 und in einem WebAssembly-Build (TeaVM) übersetzt werden kann.
 * Gegenstück: {@link PortableBinaryReader}.</p>
 */
public final class PortableBinaryWriter {

    /** Magische Kennung am Dateianfang ({@code "KPB1"}). */
    public static final String MAGIC = "KPB1";
    /** Version des Containerformats. */
    public static final int FORMAT_VERSION = 1;

    private byte[] buffer = new byte[64];
    private int size;

    /**
     * Beginnt einen neuen Datensatz und schreibt den Versions-Header.
     *
     * @param schemaTag     frei wählbare Schemakennung (z. B. {@code "save"}), höchstens 65535 UTF-8-Byte
     * @param schemaVersion Version des Nutzlast-Schemas ({@code 0..65535})
     * @throws IllegalArgumentException bei zu langem Tag oder ungültiger Schemaversion
     */
    public PortableBinaryWriter(String schemaTag, int schemaVersion) {
        Objects.requireNonNull(schemaTag, "schemaTag must not be null");
        byte[] tag = schemaTag.getBytes(StandardCharsets.UTF_8);
        if (tag.length > 0xFFFF) {
            throw new IllegalArgumentException("schemaTag too long: " + tag.length);
        }
        checkRange(schemaVersion, 0, 0xFFFF, "schemaVersion");
        byte[] magic = MAGIC.getBytes(StandardCharsets.US_ASCII);
        writeRaw(magic, 0, magic.length);
        writeU16(FORMAT_VERSION);
        writeU16(schemaVersion);
        writeU16(tag.length);
        writeRaw(tag, 0, tag.length);
    }

    /**
     * Schreibt ein vorzeichenloses Byte.
     *
     * @param value Wert {@code 0..255}
     * @return dieser Writer
     * @throws IllegalArgumentException außerhalb des Wertebereichs
     */
    public PortableBinaryWriter writeU8(int value) {
        checkRange(value, 0, 0xFF, "u8");
        put(value);
        return this;
    }

    /**
     * Schreibt ein vorzeichenbehaftetes Byte.
     *
     * @param value Wert
     * @return dieser Writer
     */
    public PortableBinaryWriter writeI8(byte value) {
        put(value);
        return this;
    }

    /**
     * Schreibt einen Wahrheitswert als ein Byte ({@code 0}/{@code 1}).
     *
     * @param value Wert
     * @return dieser Writer
     */
    public PortableBinaryWriter writeBool(boolean value) {
        put(value ? 1 : 0);
        return this;
    }

    /**
     * Schreibt eine vorzeichenlose 16-Bit-Ganzzahl (Little-Endian).
     *
     * @param value Wert {@code 0..65535}
     * @return dieser Writer
     * @throws IllegalArgumentException außerhalb des Wertebereichs
     */
    public PortableBinaryWriter writeU16(int value) {
        checkRange(value, 0, 0xFFFF, "u16");
        put(value);
        put(value >>> 8);
        return this;
    }

    /**
     * Schreibt eine vorzeichenbehaftete 16-Bit-Ganzzahl (Little-Endian).
     *
     * @param value Wert
     * @return dieser Writer
     */
    public PortableBinaryWriter writeI16(short value) {
        put(value);
        put(value >>> 8);
        return this;
    }

    /**
     * Schreibt eine vorzeichenlose 32-Bit-Ganzzahl (Little-Endian).
     *
     * @param value Wert {@code 0..4294967295}
     * @return dieser Writer
     * @throws IllegalArgumentException außerhalb des Wertebereichs
     */
    public PortableBinaryWriter writeU32(long value) {
        if (value < 0 || value > 0xFFFFFFFFL) {
            throw new IllegalArgumentException("u32 out of range: " + value);
        }
        writeI32((int) value);
        return this;
    }

    /**
     * Schreibt eine vorzeichenbehaftete 32-Bit-Ganzzahl (Little-Endian, Zweierkomplement).
     *
     * @param value Wert
     * @return dieser Writer
     */
    public PortableBinaryWriter writeI32(int value) {
        put(value);
        put(value >>> 8);
        put(value >>> 16);
        put(value >>> 24);
        return this;
    }

    /**
     * Schreibt eine vorzeichenbehaftete 64-Bit-Ganzzahl (Little-Endian, Zweierkomplement).
     *
     * @param value Wert
     * @return dieser Writer
     */
    public PortableBinaryWriter writeI64(long value) {
        writeI32((int) value);
        writeI32((int) (value >>> 32));
        return this;
    }

    /**
     * Schreibt eine 32-Bit-Gleitkommazahl als IEEE-754-Bitmuster ({@code NaN} kanonisch).
     *
     * @param value Wert
     * @return dieser Writer
     */
    public PortableBinaryWriter writeF32(float value) {
        return writeI32(Float.floatToIntBits(value));
    }

    /**
     * Schreibt eine 64-Bit-Gleitkommazahl als IEEE-754-Bitmuster ({@code NaN} kanonisch).
     *
     * @param value Wert
     * @return dieser Writer
     */
    public PortableBinaryWriter writeF64(double value) {
        return writeI64(Double.doubleToLongBits(value));
    }

    /**
     * Schreibt eine Zeichenkette als {@code u32 Bytelänge + UTF-8}.
     *
     * @param value Zeichenkette
     * @return dieser Writer
     */
    public PortableBinaryWriter writeString(String value) {
        Objects.requireNonNull(value, "value must not be null");
        return writeBytes(value.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Schreibt ein Bytefeld als {@code u32 Länge + Rohbytes}.
     *
     * @param value Bytes
     * @return dieser Writer
     */
    public PortableBinaryWriter writeBytes(byte[] value) {
        Objects.requireNonNull(value, "value must not be null");
        writeI32(value.length);
        writeRaw(value, 0, value.length);
        return this;
    }

    /**
     * Liefert die aktuelle Größe aus Header und Nutzlast (ohne Trailer).
     *
     * @return Anzahl geschriebener Bytes
     */
    public int size() {
        return size;
    }

    /**
     * Schließt den Datensatz mit der CRC-32 ab und liefert das vollständige Byteabbild.
     * Der Writer bleibt unverändert; weitere Felder können angehängt werden.
     *
     * @return Header, Nutzlast und Trailer
     */
    public byte[] toByteArray() {
        CRC32 crc = new CRC32();
        crc.update(buffer, 0, size);
        long checksum = crc.getValue();
        byte[] out = Arrays.copyOf(buffer, size + 4);
        for (int i = 0; i < 4; i++) {
            out[size + i] = (byte) (checksum >>> (8 * i));
        }
        return out;
    }

    private void writeRaw(byte[] bytes, int offset, int length) {
        ensure(length);
        System.arraycopy(bytes, offset, buffer, size, length);
        size += length;
    }

    private void put(int value) {
        ensure(1);
        buffer[size++] = (byte) value;
    }

    private void ensure(int extra) {
        if (size + extra > buffer.length) {
            buffer = Arrays.copyOf(buffer, Math.max(buffer.length * 2, size + extra));
        }
    }

    private static void checkRange(int value, int min, int max, String name) {
        if (value < min || value > max) {
            throw new IllegalArgumentException(name + " out of range: " + value);
        }
    }
}
