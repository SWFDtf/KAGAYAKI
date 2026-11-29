package de.swfdtf.core;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.zip.CRC32;

/**
 * Tickgestempelter, bit-gepackter Input-Zustand eines Simulations-Ticks ({@code #2423}): 64-Bit-Tastenmaske,
 * auf 16 Bit quantisierte Achsen und eine CRC32 über Tick, Maske und Achsen. Unabhängig vom Render-Frame; Grundlage
 * für Lockstep, Rollback und Replay.
 *
 * <p>Binärformat (Big-Endian, {@link #encodedSize(int)} Bytes): {@code tick:i64, mask:i64, axisCount:u16,
 * axes:i16[axisCount], crc32:u32}.</p>
 *
 * @param tick       Simulations-Tick
 * @param buttonMask Tastenmaske (Bit {@code i} = digitale Aktion {@code i} gedrückt)
 * @param axes       quantisierte Achsen ({@code -32767..32767})
 * @param crc32      CRC32 über Tick, Maske und Achsen
 */
public record InputFrameSnapshot(long tick, long buttonMask, short[] axes, int crc32) {

    /** Maximale Achsenzahl je Snapshot. */
    public static final int MAX_AXES = 255;

    private static final float AXIS_SCALE = 32767.0f;

    /**
     * Kopiert die Achsen defensiv und prüft die Grenzen.
     *
     * @param tick       Tick
     * @param buttonMask Maske
     * @param axes       quantisierte Achsen
     * @param crc32      CRC32
     */
    public InputFrameSnapshot {
        if (axes.length > MAX_AXES) {
            throw new IllegalArgumentException("Zu viele Achsen: " + axes.length);
        }
        axes = axes.clone();
    }

    /**
     * Erzeugt einen Snapshot mit berechneter CRC32.
     *
     * @param tick       Tick
     * @param buttonMask Maske
     * @param axes       quantisierte Achsen
     * @return Snapshot
     */
    public static InputFrameSnapshot of(long tick, long buttonMask, short[] axes) {
        return new InputFrameSnapshot(tick, buttonMask, axes, checksum(tick, buttonMask, axes, axes.length));
    }

    /**
     * Quantisiert einen Achsenwert deterministisch auf 16 Bit (Klemmung auf {@code [-1, 1]}, NaN → 0).
     *
     * @param value Achsenwert
     * @return quantisierter Wert
     */
    public static short quantize(float value) {
        if (Float.isNaN(value)) {
            return 0;
        }
        float clamped = Math.max(-1.0f, Math.min(1.0f, value));
        return (short) Math.round(clamped * AXIS_SCALE);
    }

    /**
     * Rechnet einen quantisierten Wert zurück.
     *
     * @param quantized quantisierter Wert
     * @return Achsenwert in {@code [-1, 1]}
     */
    public static float dequantize(short quantized) {
        return Math.max(-1.0f, quantized / AXIS_SCALE);
    }

    /**
     * Größe der Binärkodierung.
     *
     * @param axisCount Achsenzahl
     * @return Bytes
     */
    public static int encodedSize(int axisCount) {
        return 8 + 8 + 2 + 2 * axisCount + 4;
    }

    /**
     * Ob die digitale Aktion {@code bit} gedrückt ist.
     *
     * @param bit Bitindex {@code 0..63}
     * @return {@code true}, wenn gesetzt
     */
    public boolean isDown(int bit) {
        return (buttonMask >>> bit & 1L) != 0L;
    }

    /**
     * Dequantisierte Achse.
     *
     * @param index Achsenindex
     * @return Wert in {@code [-1, 1]}
     */
    public float axis(int index) {
        return dequantize(axes[index]);
    }

    /**
     * Quantisierte Achse ohne Kopie.
     *
     * @param index Achsenindex
     * @return quantisierter Wert
     */
    public short rawAxis(int index) {
        return axes[index];
    }

    /**
     * Achsenzahl.
     *
     * @return Anzahl
     */
    public int axisCount() {
        return axes.length;
    }

    /**
     * Liefert eine Kopie der quantisierten Achsen.
     *
     * @return Kopie
     */
    @Override
    public short[] axes() {
        return axes.clone();
    }

    /**
     * Prüft die CRC32 gegen den Inhalt.
     *
     * @return {@code true}, wenn gültig
     */
    public boolean isValid() {
        return crc32 == checksum(tick, buttonMask, axes, axes.length);
    }

    /**
     * Kodiert den Snapshot.
     *
     * @return Bytes
     */
    public byte[] toBytes() {
        ByteBuffer buf = ByteBuffer.allocate(encodedSize(axes.length));
        writeTo(buf);
        return buf.array();
    }

    /**
     * Schreibt den Snapshot in einen Puffer.
     *
     * @param out Zielpuffer
     */
    public void writeTo(ByteBuffer out) {
        out.putLong(tick).putLong(buttonMask).putShort((short) axes.length);
        for (short a : axes) {
            out.putShort(a);
        }
        out.putInt(crc32);
    }

    /**
     * Dekodiert und verifiziert einen Snapshot.
     *
     * @param data Bytes
     * @return Snapshot
     * @throws IllegalArgumentException bei falscher Länge oder CRC-Fehler
     */
    public static InputFrameSnapshot fromBytes(byte[] data) {
        ByteBuffer in = ByteBuffer.wrap(data);
        InputFrameSnapshot s = readFrom(in);
        if (in.hasRemaining()) {
            throw new IllegalArgumentException("Überzählige Bytes im Snapshot");
        }
        return s;
    }

    /**
     * Liest und verifiziert einen Snapshot aus einem Puffer.
     *
     * @param in Quellpuffer
     * @return Snapshot
     * @throws IllegalArgumentException bei Unterlauf oder CRC-Fehler
     */
    public static InputFrameSnapshot readFrom(ByteBuffer in) {
        if (in.remaining() < encodedSize(0)) {
            throw new IllegalArgumentException("Snapshot zu kurz");
        }
        long tick = in.getLong();
        long mask = in.getLong();
        int count = Short.toUnsignedInt(in.getShort());
        if (count > MAX_AXES || in.remaining() < 2 * count + 4) {
            throw new IllegalArgumentException("Ungültige Achsenzahl: " + count);
        }
        short[] axes = new short[count];
        for (int i = 0; i < count; i++) {
            axes[i] = in.getShort();
        }
        int crc = in.getInt();
        if (crc != checksum(tick, mask, axes, count)) {
            throw new IllegalArgumentException("CRC32-Fehler in Snapshot für Tick " + tick);
        }
        return new InputFrameSnapshot(tick, mask, axes, crc);
    }

    static int checksum(long tick, long mask, short[] axes, int count) {
        return checksum(new CRC32(), new byte[encodedSize(count)], tick, mask, axes, 0, count);
    }

    static int checksum(CRC32 crc, byte[] scratch, long tick, long mask, short[] axes, int offset, int count) {
        int p = 0;
        for (int s = 56; s >= 0; s -= 8) {
            scratch[p++] = (byte) (tick >>> s);
        }
        for (int s = 56; s >= 0; s -= 8) {
            scratch[p++] = (byte) (mask >>> s);
        }
        scratch[p++] = (byte) (count >>> 8);
        scratch[p++] = (byte) count;
        for (int i = 0; i < count; i++) {
            short a = axes[offset + i];
            scratch[p++] = (byte) (a >>> 8);
            scratch[p++] = (byte) a;
        }
        crc.reset();
        crc.update(scratch, 0, p);
        return (int) crc.getValue();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof InputFrameSnapshot other && tick == other.tick && buttonMask == other.buttonMask
                && crc32 == other.crc32 && Arrays.equals(axes, other.axes);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * Long.hashCode(tick) + Long.hashCode(buttonMask)) + Arrays.hashCode(axes);
    }

    @Override
    public String toString() {
        return "InputFrameSnapshot[tick=" + tick + ", mask=0x" + Long.toHexString(buttonMask) + ", axes="
                + Arrays.toString(axes) + ", crc32=0x" + Integer.toHexString(crc32) + "]";
    }
}
