package de.swfdtf.state;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SortedMap;
import java.util.zip.CRC32C;

/**
 * Binäres {@code KStateV2}-Containerformat für Produktions-Snapshots ({@code #2222}).
 *
 * <p>Layout (alle Ganzzahlen Little-Endian, Gesamtlänge ein Vielfaches von 64 Byte):</p>
 * <pre>
 * Header (64 Byte):
 *   0  "KST2"                 Magic
 *   4  u16 formatVersion      = 2
 *   6  u16 flags              = 0
 *   8  u64 schemaFingerprint  FNV-1a-64 über sortierte Schlüssel + Werttypen (oder vom Aufrufer)
 *  16  u32 entryCount
 *  20  u32 payloadLength
 *  24  u32 payloadCrc32c
 *  28  32 Byte reserviert     = 0
 *  60  u32 headerCrc32c       CRC32C über die Bytes 0..59
 * Payload (ab Offset 64): je Eintrag LEB128-Schlüssellänge, UTF-8-Schlüssel, Typ-Tag, Wert
 *   (Ganzzahlen als ZigZag-LEB128, Gleitkomma als IEEE-754-Bits, Strings/Bytes mit LEB128-Länge),
 *   danach Null-Padding auf 64-Byte-Grenze.
 * </pre>
 *
 * <p>Schlüssel werden sortiert geschrieben, wodurch die Kodierung deterministisch ist (Voraussetzung für die
 * Payload-Deduplizierung im {@link MerkleTimelineDag}). Hinweis: Das Ziel nennt {@code MemorySegment};
 * {@code java.lang.foreign} ist in Java 21 Preview-API, daher arbeitet die Referenz-Implementierung auf einem
 * 64-Byte-alignierten {@code byte[]}-Layout mit identischem Header.</p>
 *
 * <p>Unterstützte Werttypen: {@code null}, {@link Boolean}, {@link Integer}, {@link Long}, {@link Float},
 * {@link Double}, {@link String} und {@code byte[]}. Instanzen sind nicht thread-sicher (wiederverwendeter
 * Schreibpuffer).</p>
 */
public final class KStateV2Codec {

    /** Header-Länge und Alignment in Byte. */
    public static final int HEADER_SIZE = 64;
    /** Formatversion im Header. */
    public static final int FORMAT_VERSION = 2;

    private static final byte[] MAGIC = {'K', 'S', 'T', '2'};
    private static final int HEADER_CRC_OFFSET = 60;
    private static final int RESERVED_START = 28;

    private static final int TAG_NULL = 0;
    private static final int TAG_FALSE = 1;
    private static final int TAG_TRUE = 2;
    private static final int TAG_INT = 3;
    private static final int TAG_LONG = 4;
    private static final int TAG_FLOAT = 5;
    private static final int TAG_DOUBLE = 6;
    private static final int TAG_STRING = 7;
    private static final int TAG_BYTES = 8;
    private static final int TAG_DECIMAL = 9;

    private static final long FNV_OFFSET = 0xCBF29CE484222325L;
    private static final long FNV_PRIME = 0x100000001B3L;

    private byte[] buf = new byte[4096];
    private int pos;
    private final CRC32C crc = new CRC32C();

    /** Erzeugt einen Codec mit leerem Schreibpuffer. */
    public KStateV2Codec() {
    }

    /**
     * Ergebnis einer Dekodierung.
     *
     * @param schemaFingerprint Schema-Fingerprint aus dem Header
     * @param values            Werte in sortierter Schlüsselreihenfolge
     */
    public record Snapshot(long schemaFingerprint, Map<String, Object> values) {
    }

    /**
     * Kodiert einen State mit automatisch berechnetem Schema-Fingerprint.
     *
     * @param state Schlüssel-Wert-Paare
     * @return 64-Byte-aligniertes {@code KST2}-Abbild
     */
    public byte[] encode(Map<String, ?> state) {
        return encode(state, 0L, true);
    }

    /**
     * Kodiert einen State mit vorgegebenem Schema-Fingerprint.
     *
     * @param state             Schlüssel-Wert-Paare
     * @param schemaFingerprint Fingerprint des Aufrufer-Schemas
     * @return 64-Byte-aligniertes {@code KST2}-Abbild
     */
    public byte[] encode(Map<String, ?> state, long schemaFingerprint) {
        return encode(state, schemaFingerprint, false);
    }

    private byte[] encode(Map<String, ?> state, long fixedFingerprint, boolean computeFingerprint) {
        pos = HEADER_SIZE;
        ensure(HEADER_SIZE);
        Arrays.fill(buf, 0, HEADER_SIZE, (byte) 0);
        long fingerprint = FNV_OFFSET;
        if (state instanceof SortedMap<String, ?> sorted && sorted.comparator() == null) {
            for (Map.Entry<String, ?> e : sorted.entrySet()) {
                fingerprint = writeEntry(e.getKey(), e.getValue(), fingerprint);
            }
        } else {
            String[] keys = state.keySet().toArray(new String[0]);
            Arrays.sort(keys);
            for (String key : keys) {
                fingerprint = writeEntry(key, state.get(key), fingerprint);
            }
        }
        int payloadLength = pos - HEADER_SIZE;
        int total = (pos + HEADER_SIZE - 1) & -HEADER_SIZE;
        ensure(total - pos);
        Arrays.fill(buf, pos, total, (byte) 0);
        crc.reset();
        crc.update(buf, HEADER_SIZE, payloadLength);
        int payloadCrc = (int) crc.getValue();
        System.arraycopy(MAGIC, 0, buf, 0, 4);
        putShort(4, FORMAT_VERSION);
        putShort(6, 0);
        putLong(8, computeFingerprint ? fingerprint : fixedFingerprint);
        putInt(16, state.size());
        putInt(20, payloadLength);
        putInt(24, payloadCrc);
        crc.reset();
        crc.update(buf, 0, HEADER_CRC_OFFSET);
        putInt(HEADER_CRC_OFFSET, (int) crc.getValue());
        return Arrays.copyOf(buf, total);
    }

    /**
     * Dekodiert und validiert ein {@code KST2}-Abbild.
     *
     * @param data Abbild
     * @return Fingerprint und Werte
     * @throws CorruptSaveHeaderException bei manipuliertem Header, falschen Längen oder Prüfsummen
     */
    public Snapshot decode(byte[] data) {
        if (data.length < HEADER_SIZE || data.length % HEADER_SIZE != 0) {
            throw new CorruptSaveHeaderException("KST2-Länge ungültig: " + data.length);
        }
        CRC32C check = new CRC32C();
        check.update(data, 0, HEADER_CRC_OFFSET);
        if ((int) check.getValue() != getInt(data, HEADER_CRC_OFFSET)) {
            throw new CorruptSaveHeaderException("Header-CRC32C stimmt nicht");
        }
        for (int i = 0; i < 4; i++) {
            if (data[i] != MAGIC[i]) {
                throw new CorruptSaveHeaderException("Magic-Bytes sind nicht KST2");
            }
        }
        if ((getInt(data, 4) & 0xFFFF) != FORMAT_VERSION || (getInt(data, 6) & 0xFFFF) != 0) {
            throw new CorruptSaveHeaderException("Unbekannte Formatversion oder Flags");
        }
        for (int i = RESERVED_START; i < HEADER_CRC_OFFSET; i++) {
            if (data[i] != 0) {
                throw new CorruptSaveHeaderException("Reservierte Header-Bytes sind nicht 0");
            }
        }
        long fingerprint = getLong(data, 8);
        int entryCount = getInt(data, 16);
        int payloadLength = getInt(data, 20);
        if (entryCount < 0 || payloadLength < 0 || payloadLength > data.length - HEADER_SIZE
                || ((HEADER_SIZE + payloadLength + HEADER_SIZE - 1) & -HEADER_SIZE) != data.length) {
            throw new CorruptSaveHeaderException("Payload-Länge passt nicht zum Container");
        }
        check.reset();
        check.update(data, HEADER_SIZE, payloadLength);
        if ((int) check.getValue() != getInt(data, 24)) {
            throw new CorruptSaveHeaderException("Payload-CRC32C stimmt nicht");
        }
        int end = HEADER_SIZE + payloadLength;
        for (int i = end; i < data.length; i++) {
            if (data[i] != 0) {
                throw new CorruptSaveHeaderException("Padding-Bytes sind nicht 0");
            }
        }
        Map<String, Object> values = new LinkedHashMap<>(Math.max(16, Math.min(entryCount, payloadLength) * 2));
        int[] cursor = {HEADER_SIZE};
        try {
            for (int i = 0; i < entryCount; i++) {
                int keyLen = (int) readVarint(data, cursor);
                if (keyLen < 0 || keyLen > end - cursor[0]) {
                    throw new CorruptSaveHeaderException("Schlüssellänge außerhalb der Payload: " + keyLen);
                }
                String key = new String(data, cursor[0], keyLen, StandardCharsets.UTF_8);
                cursor[0] += keyLen;
                values.put(key, readValue(data, cursor, end));
            }
        } catch (IndexOutOfBoundsException | IllegalArgumentException e) {
            throw new CorruptSaveHeaderException("Payload nicht dekodierbar: " + e.getMessage());
        }
        if (cursor[0] != end) {
            throw new CorruptSaveHeaderException("Payload enthält überzählige Bytes");
        }
        return new Snapshot(fingerprint, values);
    }

    /**
     * Kodiert einen vorzeichenlosen Wert als LEB128.
     *
     * @param value Wert (als vorzeichenlos interpretiert)
     * @return LEB128-Bytes
     */
    public static byte[] leb128(long value) {
        byte[] out = new byte[10];
        int n = 0;
        long v = value;
        while ((v & ~0x7FL) != 0L) {
            out[n++] = (byte) ((v & 0x7F) | 0x80);
            v >>>= 7;
        }
        out[n++] = (byte) v;
        return Arrays.copyOf(out, n);
    }

    private long writeEntry(String key, Object value, long fingerprint) {
        long fp = fingerprint;
        writeString(key);
        for (int i = 0, n = key.length(); i < n; i++) {
            fp = (fp ^ key.charAt(i)) * FNV_PRIME;
        }
        int tag = writeValue(value);
        return (fp ^ (0x100 | tag)) * FNV_PRIME;
    }

    private int writeValue(Object value) {
        ensure(11);
        int tag;
        if (value == null) {
            tag = TAG_NULL;
            buf[pos++] = (byte) tag;
        } else if (value instanceof Boolean b) {
            tag = b ? TAG_TRUE : TAG_FALSE;
            buf[pos++] = (byte) tag;
        } else if (value instanceof Integer i) {
            tag = TAG_INT;
            buf[pos++] = (byte) tag;
            writeVarint(((i << 1) ^ (i >> 31)) & 0xFFFFFFFFL);
        } else if (value instanceof Long l) {
            tag = TAG_LONG;
            buf[pos++] = (byte) tag;
            writeVarint((l << 1) ^ (l >> 63));
        } else if (value instanceof Float f) {
            tag = TAG_FLOAT;
            buf[pos++] = (byte) tag;
            putInt(pos, Float.floatToRawIntBits(f));
            pos += 4;
        } else if (value instanceof Double d) {
            tag = TAG_DOUBLE;
            buf[pos++] = (byte) tag;
            putLong(pos, Double.doubleToRawLongBits(d));
            pos += 8;
        } else if (value instanceof String s) {
            tag = TAG_STRING;
            buf[pos++] = (byte) tag;
            writeString(s);
        } else if (value instanceof byte[] bytes) {
            tag = TAG_BYTES;
            buf[pos++] = (byte) tag;
            writeVarint(bytes.length);
            ensure(bytes.length);
            System.arraycopy(bytes, 0, buf, pos, bytes.length);
            pos += bytes.length;
        } else if (value instanceof BigDecimal decimal) {
            tag = TAG_DECIMAL;
            buf[pos++] = (byte) tag;
            writeString(decimal.toString());
        } else {
            throw new IllegalArgumentException("Nicht unterstützter KStateV2-Werttyp: " + value.getClass().getName());
        }
        return tag;
    }

    private Object readValue(byte[] data, int[] cursor, int end) {
        if (cursor[0] >= end) {
            throw new IllegalArgumentException("Payload unerwartet zu Ende");
        }
        int tag = data[cursor[0]++];
        switch (tag) {
            case TAG_NULL:
                return null;
            case TAG_FALSE:
                return Boolean.FALSE;
            case TAG_TRUE:
                return Boolean.TRUE;
            case TAG_INT: {
                long raw = readVarint(data, cursor);
                int zz = (int) raw;
                return (zz >>> 1) ^ -(zz & 1);
            }
            case TAG_LONG: {
                long zz = readVarint(data, cursor);
                return (zz >>> 1) ^ -(zz & 1);
            }
            case TAG_FLOAT: {
                float f = Float.intBitsToFloat(getInt(data, cursor[0]));
                cursor[0] += 4;
                return f;
            }
            case TAG_DOUBLE: {
                double d = Double.longBitsToDouble(getLong(data, cursor[0]));
                cursor[0] += 8;
                return d;
            }
            case TAG_STRING: {
                int len = (int) readVarint(data, cursor);
                if (len < 0 || len > end - cursor[0]) {
                    throw new IllegalArgumentException("String-Länge außerhalb der Payload: " + len);
                }
                String s = new String(data, cursor[0], len, StandardCharsets.UTF_8);
                cursor[0] += len;
                return s;
            }
            case TAG_BYTES: {
                int len = (int) readVarint(data, cursor);
                if (len < 0 || len > end - cursor[0]) {
                    throw new IllegalArgumentException("Byte-Länge außerhalb der Payload: " + len);
                }
                byte[] out = Arrays.copyOfRange(data, cursor[0], cursor[0] + len);
                cursor[0] += len;
                return out;
            }
            case TAG_DECIMAL: {
                int len = (int) readVarint(data, cursor);
                if (len < 0 || len > end - cursor[0]) {
                    throw new IllegalArgumentException("Dezimalzahl außerhalb der Payload: " + len);
                }
                String text = new String(data, cursor[0], len, StandardCharsets.UTF_8);
                cursor[0] += len;
                return new BigDecimal(text);
            }
            default:
                throw new IllegalArgumentException("Unbekanntes Typ-Tag " + tag);
        }
    }

    private void writeString(String s) {
        int n = s.length();
        boolean ascii = true;
        for (int i = 0; i < n; i++) {
            if (s.charAt(i) >= 0x80) {
                ascii = false;
                break;
            }
        }
        if (ascii) {
            ensure(n + 5);
            writeVarint(n);
            for (int i = 0; i < n; i++) {
                buf[pos++] = (byte) s.charAt(i);
            }
        } else {
            byte[] utf8 = s.getBytes(StandardCharsets.UTF_8);
            ensure(utf8.length + 5);
            writeVarint(utf8.length);
            System.arraycopy(utf8, 0, buf, pos, utf8.length);
            pos += utf8.length;
        }
    }

    private void writeVarint(long value) {
        ensure(10);
        long v = value;
        while ((v & ~0x7FL) != 0L) {
            buf[pos++] = (byte) ((v & 0x7F) | 0x80);
            v >>>= 7;
        }
        buf[pos++] = (byte) v;
    }

    private static long readVarint(byte[] data, int[] cursor) {
        long result = 0;
        for (int shift = 0; shift < 64; shift += 7) {
            byte b = data[cursor[0]++];
            result |= (long) (b & 0x7F) << shift;
            if (b >= 0) {
                if (result < 0 && shift < 63) {
                    throw new IllegalArgumentException("Varint überläuft");
                }
                return result;
            }
        }
        throw new IllegalArgumentException("Varint zu lang");
    }

    private void ensure(int extra) {
        if (pos + extra > buf.length) {
            buf = Arrays.copyOf(buf, Math.max(buf.length * 2, pos + extra));
        }
    }

    private void putShort(int at, int v) {
        buf[at] = (byte) v;
        buf[at + 1] = (byte) (v >>> 8);
    }

    private void putInt(int at, int v) {
        buf[at] = (byte) v;
        buf[at + 1] = (byte) (v >>> 8);
        buf[at + 2] = (byte) (v >>> 16);
        buf[at + 3] = (byte) (v >>> 24);
    }

    private void putLong(int at, long v) {
        putInt(at, (int) v);
        putInt(at + 4, (int) (v >>> 32));
    }

    private static int getInt(byte[] b, int at) {
        return (b[at] & 0xFF) | (b[at + 1] & 0xFF) << 8 | (b[at + 2] & 0xFF) << 16 | (b[at + 3] & 0xFF) << 24;
    }

    private static long getLong(byte[] b, int at) {
        return (getInt(b, at) & 0xFFFFFFFFL) | (long) getInt(b, at + 4) << 32;
    }
}
