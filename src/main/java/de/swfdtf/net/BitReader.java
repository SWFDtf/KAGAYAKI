package de.swfdtf.net;

/**
 * Bitgenauer Leser ({@code #5026}), Gegenstück zu {@link BitWriter}. Allokationsfrei; Überlesen wird erkannt.
 */
public final class BitReader {

    private byte[] buffer;
    private int bytePos;
    private int limit;
    private long scratch;
    private int scratchBits;

    /**
     * Erzeugt einen Leser über einem Pufferbereich.
     *
     * @param data   Daten
     * @param length gültige Länge in Bytes
     */
    public BitReader(byte[] data, int length) {
        reset(data, length);
    }

    /**
     * Setzt den Leser auf einen (neuen) Pufferbereich zurück.
     *
     * @param data   Daten
     * @param length gültige Länge in Bytes
     */
    public void reset(byte[] data, int length) {
        this.buffer = data;
        this.limit = length;
        this.bytePos = 0;
        this.scratch = 0;
        this.scratchBits = 0;
    }

    /**
     * Liest {@code bits} Bits.
     *
     * @param bits Anzahl {@code [0, 64]}
     * @return Wert (vorzeichenlos in den unteren Bits)
     * @throws IllegalArgumentException bei ungültiger Bitanzahl
     * @throws IllegalStateException    beim Lesen über das Ende hinaus
     */
    public long readBits(int bits) {
        if (bits < 0 || bits > 64) {
            throw new IllegalArgumentException("bits muss in [0, 64] liegen: " + bits);
        }
        long result = 0;
        int got = 0;
        while (got < bits) {
            if (scratchBits == 0) {
                if (bytePos >= limit) {
                    throw new IllegalStateException("BitReader: Ende der Daten erreicht");
                }
                scratch = buffer[bytePos++] & 0xFFL;
                scratchBits = 8;
            }
            int take = Math.min(scratchBits, bits - got);
            result |= (scratch & ((1L << take) - 1)) << got;
            scratch >>>= take;
            scratchBits -= take;
            got += take;
        }
        return result;
    }

    /**
     * Liest ein Bit.
     *
     * @return Wert
     */
    public boolean readBoolean() {
        return readBits(1) != 0;
    }

    /**
     * Liest eine mit {@link BitWriter#writeVarUnsigned(long)} geschriebene Ganzzahl.
     *
     * @return Wert
     * @throws IllegalStateException bei ungültiger Länge
     */
    public long readVarUnsigned() {
        int length = (int) readBits(7);
        if (length > 64) {
            throw new IllegalStateException("Ungültige VarInt-Länge " + length);
        }
        return readBits(length);
    }

    /**
     * Liest eine mit {@link BitWriter#writeVarSigned(long)} geschriebene Ganzzahl.
     *
     * @return Wert
     */
    public long readVarSigned() {
        long zigzag = readVarUnsigned();
        return (zigzag >>> 1) ^ -(zigzag & 1);
    }

    /**
     * Liest einen quantisierten Float.
     *
     * @param min  Untergrenze
     * @param max  Obergrenze
     * @param bits Bits
     * @return rekonstruierter Wert
     */
    public float readQuantizedFloat(float min, float max, int bits) {
        return BitWriter.dequantize(readBits(bits), min, max, bits);
    }

    /**
     * Liest einen 32-Bit-Rohfloat.
     *
     * @return Wert
     */
    public float readFloat() {
        return Float.intBitsToFloat((int) readBits(32));
    }

    /**
     * Anzahl noch lesbarer Bits.
     *
     * @return Bits
     */
    public long remainingBits() {
        return (long) (limit - bytePos) * 8 + scratchBits;
    }
}
