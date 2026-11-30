package de.swfdtf.net;

import de.swfdtf.math.SplitMix64;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Schema-generierter Bit-Packing-Codec für Netzwerknachrichten ({@code #5026}). Ein {@link Builder} beschreibt die
 * Felder einer Nachricht; {@link Builder#build()} übersetzt das Schema in flache Instruktionstabellen (Feldart,
 * Bitbreite, Wertebereich, Quantisierungsparameter), die {@link #encode(Message, BitWriter)} und
 * {@link #decode(BitReader, Message)} ohne Reflection und ohne Allokation abarbeiten. Werte liegen in einer
 * wiederverwendbaren {@link Message} (primitive Arrays je Feldindex).
 *
 * <p>Feldarten: {@link FieldKind#BOOL} (1 Bit), {@link FieldKind#UINT}/{@link FieldKind#SINT} (feste Bitbreite,
 * Bereich wird geprüft), {@link FieldKind#VAR_UINT}/{@link FieldKind#VAR_SINT} (variable Länge: 7-Bit-Längenpräfix +
 * signifikante Bits, ZigZag für vorzeichenbehaftete Werte), {@link FieldKind#QUANTIZED_FLOAT} (Bereich + Bitbreite,
 * gerundet und geklemmt) und {@link FieldKind#FLOAT32} (Rohbits, verlustfrei).</p>
 */
public final class BitStreamCodec {

    /** Feldarten. */
    public enum FieldKind {
        /** Ein Bit. */
        BOOL,
        /** Vorzeichenlose Ganzzahl fester Breite. */
        UINT,
        /** Vorzeichenbehaftete Ganzzahl fester Breite (Zweierkomplement). */
        SINT,
        /** Vorzeichenlose Ganzzahl variabler Länge. */
        VAR_UINT,
        /** Vorzeichenbehaftete Ganzzahl variabler Länge (ZigZag). */
        VAR_SINT,
        /** Auf einen Bereich quantisierter Float. */
        QUANTIZED_FLOAT,
        /** 32-Bit-Float (Rohbits). */
        FLOAT32
    }

    /**
     * Schema-Builder.
     */
    public static final class Builder {

        private final String name;
        private final List<String> names = new ArrayList<>();
        private final List<FieldKind> kinds = new ArrayList<>();
        private final List<Integer> bits = new ArrayList<>();
        private final List<float[]> ranges = new ArrayList<>();

        private Builder(String name) {
            this.name = Objects.requireNonNull(name, "name");
        }

        private Builder add(String field, FieldKind kind, int width, float min, float max) {
            Objects.requireNonNull(field, "field");
            if (names.contains(field)) {
                throw new IllegalArgumentException("Doppeltes Feld: " + field);
            }
            names.add(field);
            kinds.add(kind);
            bits.add(width);
            ranges.add(new float[] {min, max});
            return this;
        }

        /**
         * Fügt ein Bool-Feld hinzu.
         *
         * @param field Feldname
         * @return dieser Builder
         */
        public Builder bool(String field) {
            return add(field, FieldKind.BOOL, 1, 0, 0);
        }

        /**
         * Fügt eine vorzeichenlose Ganzzahl fester Breite hinzu.
         *
         * @param field Feldname
         * @param width Bits {@code [1, 63]}
         * @return dieser Builder
         * @throws IllegalArgumentException bei ungültiger Breite
         */
        public Builder uint(String field, int width) {
            requireWidth(width, 63);
            return add(field, FieldKind.UINT, width, 0, 0);
        }

        /**
         * Fügt eine vorzeichenbehaftete Ganzzahl fester Breite hinzu.
         *
         * @param field Feldname
         * @param width Bits {@code [2, 64]}
         * @return dieser Builder
         * @throws IllegalArgumentException bei ungültiger Breite
         */
        public Builder sint(String field, int width) {
            requireWidth(width, 64);
            if (width < 2) {
                throw new IllegalArgumentException("sint braucht mindestens 2 Bit");
            }
            return add(field, FieldKind.SINT, width, 0, 0);
        }

        /**
         * Fügt eine vorzeichenlose Ganzzahl variabler Länge hinzu.
         *
         * @param field Feldname
         * @return dieser Builder
         */
        public Builder varUint(String field) {
            return add(field, FieldKind.VAR_UINT, 71, 0, 0);
        }

        /**
         * Fügt eine vorzeichenbehaftete Ganzzahl variabler Länge hinzu.
         *
         * @param field Feldname
         * @return dieser Builder
         */
        public Builder varSint(String field) {
            return add(field, FieldKind.VAR_SINT, 71, 0, 0);
        }

        /**
         * Fügt einen quantisierten Float hinzu.
         *
         * @param field Feldname
         * @param min   Untergrenze (endlich)
         * @param max   Obergrenze (endlich, größer als {@code min})
         * @param width Bits {@code [1, 32]}
         * @return dieser Builder
         * @throws IllegalArgumentException bei ungültigem Bereich oder ungültiger Breite
         */
        public Builder quantizedFloat(String field, float min, float max, int width) {
            requireWidth(width, 32);
            if (!Float.isFinite(min) || !Float.isFinite(max) || !(max > min)) {
                throw new IllegalArgumentException("Ungültiger Bereich [" + min + ", " + max + "]");
            }
            return add(field, FieldKind.QUANTIZED_FLOAT, width, min, max);
        }

        /**
         * Fügt einen verlustfreien 32-Bit-Float hinzu.
         *
         * @param field Feldname
         * @return dieser Builder
         */
        public Builder float32(String field) {
            return add(field, FieldKind.FLOAT32, 32, 0, 0);
        }

        /**
         * Übersetzt das Schema in einen Codec.
         *
         * @return Codec
         * @throws IllegalStateException bei leerem Schema
         */
        public BitStreamCodec build() {
            if (names.isEmpty()) {
                throw new IllegalStateException("Schema ohne Felder");
            }
            return new BitStreamCodec(this);
        }

        private static void requireWidth(int width, int max) {
            if (width < 1 || width > max) {
                throw new IllegalArgumentException("Bitbreite muss in [1, " + max + "] liegen: " + width);
            }
        }
    }

    /**
     * Wiederverwendbarer Nachrichtenpuffer eines Codecs (ein Wert je Feld).
     */
    public static final class Message {

        private final BitStreamCodec codec;
        private final long[] ints;
        private final float[] floats;

        private Message(BitStreamCodec codec) {
            this.codec = codec;
            this.ints = new long[codec.fieldCount()];
            this.floats = new float[codec.fieldCount()];
        }

        /**
         * Zugehöriger Codec.
         *
         * @return Codec
         */
        public BitStreamCodec codec() {
            return codec;
        }

        /**
         * Ganzzahlwert eines Feldes.
         *
         * @param field Feldindex
         * @return Wert
         */
        public long getLong(int field) {
            return ints[field];
        }

        /**
         * Setzt den Ganzzahlwert eines Feldes.
         *
         * @param field Feldindex
         * @param value Wert
         * @return diese Nachricht
         */
        public Message setLong(int field, long value) {
            ints[field] = value;
            return this;
        }

        /**
         * Bool-Wert eines Feldes.
         *
         * @param field Feldindex
         * @return Wert
         */
        public boolean getBoolean(int field) {
            return ints[field] != 0;
        }

        /**
         * Setzt den Bool-Wert eines Feldes.
         *
         * @param field Feldindex
         * @param value Wert
         * @return diese Nachricht
         */
        public Message setBoolean(int field, boolean value) {
            ints[field] = value ? 1 : 0;
            return this;
        }

        /**
         * Float-Wert eines Feldes.
         *
         * @param field Feldindex
         * @return Wert
         */
        public float getFloat(int field) {
            return floats[field];
        }

        /**
         * Setzt den Float-Wert eines Feldes.
         *
         * @param field Feldindex
         * @param value Wert
         * @return diese Nachricht
         */
        public Message setFloat(int field, float value) {
            floats[field] = value;
            return this;
        }

        /**
         * Prüft bitgenaue Gleichheit aller Feldwerte (Floats über Rohbits).
         *
         * @param other andere Nachricht desselben Codecs
         * @return {@code true}, wenn gleich
         */
        public boolean contentEquals(Message other) {
            if (other.codec != codec) {
                return false;
            }
            for (int i = 0; i < ints.length; i++) {
                if (ints[i] != other.ints[i]
                        || Float.floatToRawIntBits(floats[i]) != Float.floatToRawIntBits(other.floats[i])) {
                    return false;
                }
            }
            return true;
        }
    }

    private final String name;
    private final String[] fieldNames;
    private final Map<String, Integer> indexByName = new HashMap<>();
    private final int[] ops;
    private final int[] widths;
    private final float[] mins;
    private final float[] maxs;
    private final long schemaHash;
    private final int maxBits;

    private BitStreamCodec(Builder builder) {
        int n = builder.names.size();
        this.name = builder.name;
        this.fieldNames = builder.names.toArray(new String[0]);
        this.ops = new int[n];
        this.widths = new int[n];
        this.mins = new float[n];
        this.maxs = new float[n];
        long hash = 0x4B47424954L;
        int total = 0;
        for (int i = 0; i < n; i++) {
            indexByName.put(fieldNames[i], i);
            ops[i] = builder.kinds.get(i).ordinal();
            widths[i] = builder.bits.get(i);
            mins[i] = builder.ranges.get(i)[0];
            maxs[i] = builder.ranges.get(i)[1];
            total += widths[i];
            hash = SplitMix64.mix64(hash ^ fieldNames[i].hashCode() ^ ((long) ops[i] << 40) ^ ((long) widths[i] << 48)
                    ^ ((long) Float.floatToRawIntBits(mins[i]) << 8) ^ Float.floatToRawIntBits(maxs[i]));
        }
        this.schemaHash = hash;
        this.maxBits = total;
    }

    /**
     * Beginnt ein neues Schema.
     *
     * @param name Nachrichtenname
     * @return Builder
     */
    public static Builder builder(String name) {
        return new Builder(name);
    }

    /**
     * Erzeugt einen leeren, wiederverwendbaren Nachrichtenpuffer.
     *
     * @return Nachricht
     */
    public Message newMessage() {
        return new Message(this);
    }

    /**
     * Kodiert eine Nachricht (allokationsfrei).
     *
     * @param message Nachricht dieses Codecs
     * @param out     Schreiber
     * @throws IllegalArgumentException wenn ein Ganzzahlwert nicht in seine feste Bitbreite passt
     */
    public void encode(Message message, BitWriter out) {
        long[] ints = message.ints;
        float[] floats = message.floats;
        for (int i = 0; i < ops.length; i++) {
            int width = widths[i];
            switch (ops[i]) {
                case 0 -> out.writeBits(ints[i] != 0 ? 1 : 0, 1);
                case 1 -> {
                    if (ints[i] < 0 || ints[i] >>> width != 0) {
                        throw new IllegalArgumentException(outOfRange(i, ints[i]));
                    }
                    out.writeBits(ints[i], width);
                }
                case 2 -> {
                    long v = ints[i];
                    if (width < 64 && (v < -(1L << (width - 1)) || v >= 1L << (width - 1))) {
                        throw new IllegalArgumentException(outOfRange(i, v));
                    }
                    out.writeBits(v, width);
                }
                case 3 -> out.writeVarUnsigned(ints[i]);
                case 4 -> out.writeVarSigned(ints[i]);
                case 5 -> out.writeQuantizedFloat(floats[i], mins[i], maxs[i], width);
                default -> out.writeFloat(floats[i]);
            }
        }
    }

    /**
     * Dekodiert eine Nachricht in einen vorhandenen Puffer (allokationsfrei).
     *
     * @param in      Leser
     * @param message Zielnachricht dieses Codecs
     */
    public void decode(BitReader in, Message message) {
        long[] ints = message.ints;
        float[] floats = message.floats;
        for (int i = 0; i < ops.length; i++) {
            int width = widths[i];
            switch (ops[i]) {
                case 0 -> ints[i] = in.readBits(1);
                case 1 -> ints[i] = in.readBits(width);
                case 2 -> ints[i] = (in.readBits(width) << (64 - width)) >> (64 - width);
                case 3 -> ints[i] = in.readVarUnsigned();
                case 4 -> ints[i] = in.readVarSigned();
                case 5 -> floats[i] = in.readQuantizedFloat(mins[i], maxs[i], width);
                default -> floats[i] = in.readFloat();
            }
        }
    }

    /**
     * Wert, den ein Float-Feld nach einem Round-Trip annimmt (Quantisierung bzw. identisch für {@code FLOAT32}).
     *
     * @param field Feldindex
     * @param value Originalwert
     * @return rekonstruierter Wert
     */
    public float roundTripFloat(int field, float value) {
        if (ops[field] != FieldKind.QUANTIZED_FLOAT.ordinal()) {
            return value;
        }
        return BitWriter.dequantize(BitWriter.quantize(value, mins[field], maxs[field], widths[field]),
                mins[field], maxs[field], widths[field]);
    }

    /**
     * Nachrichtenname.
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Anzahl der Felder.
     *
     * @return Anzahl
     */
    public int fieldCount() {
        return ops.length;
    }

    /**
     * Index eines Feldes.
     *
     * @param field Feldname
     * @return Index
     * @throws IllegalArgumentException bei unbekanntem Feld
     */
    public int fieldIndex(String field) {
        Integer index = indexByName.get(field);
        if (index == null) {
            throw new IllegalArgumentException("Unbekanntes Feld: " + field);
        }
        return index;
    }

    /**
     * Name eines Feldes.
     *
     * @param field Feldindex
     * @return Name
     */
    public String fieldName(int field) {
        return fieldNames[field];
    }

    /**
     * Art eines Feldes.
     *
     * @param field Feldindex
     * @return Art
     */
    public FieldKind fieldKind(int field) {
        return FieldKind.values()[ops[field]];
    }

    /**
     * Bitbreite eines Feldes (für variable Längen das Maximum 71).
     *
     * @param field Feldindex
     * @return Bits
     */
    public int fieldBits(int field) {
        return widths[field];
    }

    /**
     * Obere Schranke der kodierten Nachrichtengröße in Bits.
     *
     * @return Bits
     */
    public int maxBits() {
        return maxBits;
    }

    /**
     * 64-Bit-Fingerabdruck des Schemas (Feldnamen, Arten, Breiten, Bereiche) zur Versionsprüfung.
     *
     * @return Hash
     */
    public long schemaHash() {
        return schemaHash;
    }

    @Override
    public String toString() {
        return "BitStreamCodec[" + name + ", " + Arrays.toString(fieldNames) + "]";
    }

    private String outOfRange(int field, long value) {
        return "Wert " + value + " passt nicht in " + widths[field] + " Bit (Feld " + fieldNames[field] + ")";
    }
}
