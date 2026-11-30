package de.swfdtf.net;

/**
 * Bitgenauer Schreiber ({@code #5026}) über einem wiederverwendbaren {@code byte[]}: Bits werden LSB-zuerst in einen
 * 64-Bit-Akkumulator geschoben und byteweise ausgegeben. Allokationsfrei nach der Konstruktion.
 */
public final class BitWriter {

    private byte[] buffer;
    private int bytePos;
    private long scratch;
    private int scratchBits;
    private long bitsWritten;

    /**
     * Erzeugt einen Schreiber mit eigenem Puffer.
     *
     * @param capacityBytes Puffergröße in Bytes
     */
    public BitWriter(int capacityBytes) {
        this.buffer = new byte[capacityBytes];
    }

    /**
     * Setzt den Schreiber zurück (gleicher Puffer).
     */
    public void reset() {
        bytePos = 0;
        scratch = 0;
        scratchBits = 0;
        bitsWritten = 0;
    }

    /**
     * Setzt den Schreiber auf einen anderen Puffer zurück.
     *
     * @param target Zielpuffer
     */
    public void reset(byte[] target) {
        this.buffer = target;
        reset();
    }

    /**
     * Schreibt die unteren {@code bits} Bits eines Werts.
     *
     * @param value Wert
     * @param bits  Anzahl Bits {@code [0, 64]}
     * @throws IllegalArgumentException bei ungültiger Bitanzahl
     * @throws IllegalStateException    wenn der Puffer voll ist
     */
    public void writeBits(long value, int bits) {
        if (bits < 0 || bits > 64) {
            throw new IllegalArgumentException("bits muss in [0, 64] liegen: " + bits);
        }
        long v = bits == 64 ? value : value & ((1L << bits) - 1);
        int remaining = bits;
        while (remaining > 0) {
            int take = Math.min(64 - scratchBits, remaining);
            long part = take == 64 ? v : v & ((1L << take) - 1);
            scratch |= part << scratchBits;
            scratchBits += take;
            v = take == 64 ? 0 : v >>> take;
            remaining -= take;
            while (scratchBits >= 8) {
                if (bytePos >= buffer.length) {
                    throw new IllegalStateException("BitWriter-Puffer voll");
                }
                buffer[bytePos++] = (byte) scratch;
                scratch >>>= 8;
                scratchBits -= 8;
            }
        }
        bitsWritten += bits;
    }

    /**
     * Schreibt ein Bit.
     *
     * @param value Wert
     */
    public void writeBoolean(boolean value) {
        writeBits(value ? 1 : 0, 1);
    }

    /**
     * Schreibt eine vorzeichenlose Ganzzahl variabler Länge: 7 Bit signifikante Länge, dann die Bits selbst.
     *
     * @param value Wert (als vorzeichenlos interpretiert)
     */
    public void writeVarUnsigned(long value) {
        int length = 64 - Long.numberOfLeadingZeros(value);
        writeBits(length, 7);
        writeBits(value, length);
    }

    /**
     * Schreibt eine vorzeichenbehaftete Ganzzahl variabler Länge (ZigZag-kodiert).
     *
     * @param value Wert
     */
    public void writeVarSigned(long value) {
        writeVarUnsigned((value << 1) ^ (value >> 63));
    }

    /**
     * Schreibt einen auf {@code [min, max]} geklemmten, auf {@code bits} Bits quantisierten Float.
     *
     * @param value Wert
     * @param min   Untergrenze
     * @param max   Obergrenze
     * @param bits  Bits {@code [1, 32]}
     */
    public void writeQuantizedFloat(float value, float min, float max, int bits) {
        writeBits(quantize(value, min, max, bits), bits);
    }

    /**
     * Schreibt die 32 Rohbits eines Floats (verlustfrei).
     *
     * @param value Wert
     */
    public void writeFloat(float value) {
        writeBits(Float.floatToRawIntBits(value), 32);
    }

    /**
     * Schreibt angefangene Bytes aus; danach liegt die Nachricht vollständig in {@link #buffer()}.
     *
     * @return Länge in Bytes
     * @throws IllegalStateException wenn der Puffer voll ist
     */
    public int finish() {
        if (scratchBits > 0) {
            if (bytePos >= buffer.length) {
                throw new IllegalStateException("BitWriter-Puffer voll");
            }
            buffer[bytePos++] = (byte) scratch;
            scratch = 0;
            scratchBits = 0;
        }
        return bytePos;
    }

    /**
     * Anzahl geschriebener Bits.
     *
     * @return Bits
     */
    public long bitsWritten() {
        return bitsWritten;
    }

    /**
     * Zugrunde liegender Puffer.
     *
     * @return Puffer
     */
    public byte[] buffer() {
        return buffer;
    }

    /**
     * Quantisiert einen Float auf {@code bits} Bits über {@code [min, max]} (gerundet, geklemmt, NaN → min).
     *
     * @param value Wert
     * @param min   Untergrenze
     * @param max   Obergrenze
     * @param bits  Bits {@code [1, 32]}
     * @return quantisierter Wert
     */
    public static long quantize(float value, float min, float max, int bits) {
        long steps = (1L << bits) - 1;
        if (!(value > min)) {
            return 0;
        }
        if (value >= max) {
            return steps;
        }
        double normalized = ((double) value - min) / ((double) max - min);
        return Math.min(steps, Math.round(normalized * steps));
    }

    /**
     * Rekonstruiert einen quantisierten Float.
     *
     * @param quantized quantisierter Wert
     * @param min       Untergrenze
     * @param max       Obergrenze
     * @param bits      Bits {@code [1, 32]}
     * @return Wert
     */
    public static float dequantize(long quantized, float min, float max, int bits) {
        long steps = (1L << bits) - 1;
        return (float) (min + ((double) max - min) * quantized / steps);
    }
}
