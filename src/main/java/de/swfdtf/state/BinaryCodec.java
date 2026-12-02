package de.swfdtf.state;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Reflektionsfreier Binär-Codec für {@link SaveRecord}-Typen ({@code #2249}); Implementierungen erzeugt
 * {@link SchemaRegistryCompiler} zur Compile-Zeit.
 *
 * <p>Wire-Format (Protobuf-ähnlich, ohne {@code ObjectInputStream}): je Feld ein Varint-Tag
 * {@code (FieldId << 3) | Wire-Typ} (0 = Varint/ZigZag, 1 = 64 Bit, 2 = längenpräfixiert, 5 = 32 Bit), danach der
 * Wert; ein Tag {@code 0} beendet das Objekt. {@code null}-Referenzen werden weggelassen, unbekannte Felder beim
 * Lesen übersprungen.</p>
 *
 * @param <T> Save-Typ
 */
public interface BinaryCodec<T> {

    /** Wire-Typ Varint. */
    int WIRE_VARINT = 0;
    /** Wire-Typ 64 Bit. */
    int WIRE_FIXED64 = 1;
    /** Wire-Typ längenpräfixiert. */
    int WIRE_LENGTH = 2;
    /** Wire-Typ 32 Bit. */
    int WIRE_FIXED32 = 5;

    /**
     * Schreibt ein Objekt inklusive Endmarke.
     *
     * @param value Objekt
     * @param out   Ziel
     */
    void encode(T value, Writer out);

    /**
     * Liest ein Objekt bis zur Endmarke.
     *
     * @param in Quelle
     * @return Objekt
     * @throws IllegalArgumentException bei beschädigten Daten
     */
    T decode(Reader in);

    /**
     * Kodiert ein einzelnes Objekt.
     *
     * @param value Objekt
     * @return Bytes
     */
    default byte[] toBytes(T value) {
        Writer out = new Writer(64);
        encode(value, out);
        return out.toByteArray();
    }

    /**
     * Dekodiert ein einzelnes Objekt.
     *
     * @param bytes Bytes
     * @return Objekt
     */
    default T fromBytes(byte[] bytes) {
        return decode(new Reader(bytes, 0, bytes.length));
    }

    /** Wachsender Byte-Puffer mit Feld-Schreibmethoden. */
    final class Writer {

        private byte[] buf;
        private int size;

        /**
         * Erzeugt einen Writer.
         *
         * @param initialCapacity Startkapazität in Bytes
         */
        public Writer(int initialCapacity) {
            buf = new byte[Math.max(16, initialCapacity)];
        }

        /**
         * Geschriebene Bytes.
         *
         * @return Kopie des Inhalts
         */
        public byte[] toByteArray() {
            return Arrays.copyOf(buf, size);
        }

        /**
         * Anzahl geschriebener Bytes.
         *
         * @return Größe
         */
        public int size() {
            return size;
        }

        /**
         * Schreibt ein {@code int}-Feld (ZigZag-Varint).
         *
         * @param id    Feldnummer
         * @param value Wert
         */
        public void writeInt(int id, int value) {
            writeLong(id, value);
        }

        /**
         * Schreibt ein {@code long}-Feld (ZigZag-Varint).
         *
         * @param id    Feldnummer
         * @param value Wert
         */
        public void writeLong(int id, long value) {
            tag(id, WIRE_VARINT);
            varint((value << 1) ^ (value >> 63));
        }

        /**
         * Schreibt ein {@code boolean}-Feld.
         *
         * @param id    Feldnummer
         * @param value Wert
         */
        public void writeBoolean(int id, boolean value) {
            tag(id, WIRE_VARINT);
            varint(value ? 2 : 0);
        }

        /**
         * Schreibt ein {@code float}-Feld (32 Bit).
         *
         * @param id    Feldnummer
         * @param value Wert
         */
        public void writeFloat(int id, float value) {
            tag(id, WIRE_FIXED32);
            fixed(Float.floatToRawIntBits(value), 4);
        }

        /**
         * Schreibt ein {@code double}-Feld (64 Bit).
         *
         * @param id    Feldnummer
         * @param value Wert
         */
        public void writeDouble(int id, double value) {
            tag(id, WIRE_FIXED64);
            fixed(Double.doubleToRawLongBits(value), 8);
        }

        /**
         * Schreibt ein UTF-8-{@code String}-Feld; {@code null} wird weggelassen.
         *
         * @param id    Feldnummer
         * @param value Wert oder {@code null}
         */
        public void writeString(int id, String value) {
            if (value != null) {
                writeBytes(id, value.getBytes(StandardCharsets.UTF_8));
            }
        }

        /**
         * Schreibt ein {@code byte[]}-Feld; {@code null} wird weggelassen.
         *
         * @param id    Feldnummer
         * @param value Wert oder {@code null}
         */
        public void writeBytes(int id, byte[] value) {
            if (value == null) {
                return;
            }
            tag(id, WIRE_LENGTH);
            varint(value.length);
            ensure(value.length);
            System.arraycopy(value, 0, buf, size, value.length);
            size += value.length;
        }

        /**
         * Schreibt ein verschachteltes {@link SaveRecord}-Feld; {@code null} wird weggelassen.
         *
         * @param id    Feldnummer
         * @param codec Codec des Feldtyps
         * @param value Wert oder {@code null}
         * @param <V>   Feldtyp
         */
        public <V> void writeRecord(int id, BinaryCodec<V> codec, V value) {
            if (value == null) {
                return;
            }
            Writer nested = new Writer(32);
            codec.encode(value, nested);
            tag(id, WIRE_LENGTH);
            varint(nested.size);
            ensure(nested.size);
            System.arraycopy(nested.buf, 0, buf, size, nested.size);
            size += nested.size;
        }

        /** Schreibt die Endmarke eines Objekts. */
        public void end() {
            varint(0);
        }

        private void tag(int id, int wire) {
            if (id <= 0 || id >= 1 << 28) {
                throw new IllegalArgumentException("invalid field id " + id);
            }
            varint(((long) id << 3) | wire);
        }

        private void varint(long value) {
            ensure(10);
            long v = value;
            while ((v & ~0x7FL) != 0) {
                buf[size++] = (byte) ((v & 0x7F) | 0x80);
                v >>>= 7;
            }
            buf[size++] = (byte) v;
        }

        private void fixed(long bits, int bytes) {
            ensure(bytes);
            for (int i = 0; i < bytes; i++) {
                buf[size++] = (byte) (bits >>> (8 * i));
            }
        }

        private void ensure(int extra) {
            if (size + extra > buf.length) {
                buf = Arrays.copyOf(buf, Math.max(buf.length * 2, size + extra));
            }
        }
    }

    /** Leser über einem Byte-Bereich. */
    final class Reader {

        private final byte[] buf;
        private final int limit;
        private int pos;
        private int wire = -1;

        /**
         * Erzeugt einen Leser.
         *
         * @param buf    Daten
         * @param offset Start
         * @param length Länge
         */
        public Reader(byte[] buf, int offset, int length) {
            if (offset < 0 || length < 0 || offset + length > buf.length) {
                throw new IllegalArgumentException("invalid range");
            }
            this.buf = buf;
            this.pos = offset;
            this.limit = offset + length;
        }

        /**
         * Ob noch Bytes folgen.
         *
         * @return {@code true}, solange Daten übrig sind
         */
        public boolean hasRemaining() {
            return pos < limit;
        }

        /**
         * Liest das nächste Feld-Tag.
         *
         * @return Feldnummer oder {@code 0} am Objektende
         */
        public int nextField() {
            if (pos >= limit) {
                wire = -1;
                return 0;
            }
            long tag = varint();
            if (tag == 0) {
                wire = -1;
                return 0;
            }
            wire = (int) (tag & 7);
            long id = tag >>> 3;
            if (id <= 0 || id >= 1 << 28) {
                throw new IllegalArgumentException("corrupt field tag");
            }
            return (int) id;
        }

        /**
         * Liest ein {@code int}-Feld.
         *
         * @return Wert
         */
        public int readInt() {
            return (int) readLong();
        }

        /**
         * Liest ein {@code long}-Feld.
         *
         * @return Wert
         */
        public long readLong() {
            expect(WIRE_VARINT);
            long raw = varint();
            return (raw >>> 1) ^ -(raw & 1);
        }

        /**
         * Liest ein {@code boolean}-Feld.
         *
         * @return Wert
         */
        public boolean readBoolean() {
            return readLong() != 0;
        }

        /**
         * Liest ein {@code float}-Feld.
         *
         * @return Wert
         */
        public float readFloat() {
            expect(WIRE_FIXED32);
            return Float.intBitsToFloat((int) fixed(4));
        }

        /**
         * Liest ein {@code double}-Feld.
         *
         * @return Wert
         */
        public double readDouble() {
            expect(WIRE_FIXED64);
            return Double.longBitsToDouble(fixed(8));
        }

        /**
         * Liest ein UTF-8-{@code String}-Feld.
         *
         * @return Wert
         */
        public String readString() {
            int length = lengthPrefix();
            String value = new String(buf, pos, length, StandardCharsets.UTF_8);
            pos += length;
            return value;
        }

        /**
         * Liest ein {@code byte[]}-Feld.
         *
         * @return Wert
         */
        public byte[] readBytes() {
            int length = lengthPrefix();
            byte[] value = Arrays.copyOfRange(buf, pos, pos + length);
            pos += length;
            return value;
        }

        /**
         * Liest ein verschachteltes {@link SaveRecord}-Feld.
         *
         * @param codec Codec des Feldtyps
         * @param <V>   Feldtyp
         * @return Wert
         */
        public <V> V readRecord(BinaryCodec<V> codec) {
            int length = lengthPrefix();
            V value = codec.decode(new Reader(buf, pos, length));
            pos += length;
            return value;
        }

        /** Überspringt den Wert des aktuellen (unbekannten) Feldes. */
        public void skipField() {
            switch (wire) {
                case WIRE_VARINT -> varint();
                case WIRE_FIXED64 -> advance(8);
                case WIRE_FIXED32 -> advance(4);
                case WIRE_LENGTH -> advance(lengthPrefix0());
                default -> throw new IllegalArgumentException("unknown wire type " + wire);
            }
        }

        private int lengthPrefix() {
            expect(WIRE_LENGTH);
            return lengthPrefix0();
        }

        private int lengthPrefix0() {
            long length = varint();
            if (length < 0 || length > limit - pos) {
                throw new IllegalArgumentException("corrupt length prefix");
            }
            return (int) length;
        }

        private void expect(int expected) {
            if (wire != expected) {
                throw new IllegalArgumentException("wire type " + wire + " where " + expected + " expected");
            }
        }

        private void advance(int n) {
            if (n > limit - pos) {
                throw new IllegalArgumentException("truncated field");
            }
            pos += n;
        }

        private long varint() {
            long result = 0;
            for (int shift = 0; shift < 64; shift += 7) {
                if (pos >= limit) {
                    throw new IllegalArgumentException("truncated varint");
                }
                byte b = buf[pos++];
                result |= (long) (b & 0x7F) << shift;
                if (b >= 0) {
                    return result;
                }
            }
            throw new IllegalArgumentException("varint too long");
        }

        private long fixed(int bytes) {
            if (bytes > limit - pos) {
                throw new IllegalArgumentException("truncated field");
            }
            long bits = 0;
            for (int i = 0; i < bytes; i++) {
                bits |= (buf[pos++] & 0xFFL) << (8 * i);
            }
            return bits;
        }
    }
}
