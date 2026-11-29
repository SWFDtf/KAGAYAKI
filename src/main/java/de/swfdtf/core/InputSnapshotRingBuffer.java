package de.swfdtf.core;

import java.nio.ByteBuffer;
import java.util.zip.CRC32;

/**
 * Deterministischer, bit-gepackter Input-Ringpuffer für Rollback-Snapshots ({@code #2423}).
 *
 * <p>Hält die letzten {@link #capacity()} Ticks (Standard {@link #DEFAULT_DEPTH} = 64) als Struktur-von-Arrays:
 * Tick, 64-Bit-Tastenmaske, 16-Bit-quantisierte Achsen und CRC32. {@link #record(long, long, float[])} ist nach der
 * Konstruktion allokationsfrei. Der Puffer wird pro Simulations-Tick befüllt, nicht pro Render-Frame; Lockstep-,
 * Rollback- und Replay-Code liest über {@link #snapshot(long)} bzw. allokationsfrei über {@link #mask(long)} und
 * {@link #rawAxis(long, int)}.</p>
 *
 * <p>Serialisierung ({@link #toBytes()}): {@code magic "KIRB", capacity:u16, axisCount:u16, count:u16} gefolgt von
 * {@code count} Snapshots im Format von {@link InputFrameSnapshot} (ältester zuerst).</p>
 */
public final class InputSnapshotRingBuffer {

    /** Standard-Tiefe (Ticks). */
    public static final int DEFAULT_DEPTH = 64;

    private static final int MAGIC = 0x4B495242;

    private final int capacity;
    private final int axisCount;
    private final long[] ticks;
    private final long[] masks;
    private final short[] axes;
    private final int[] crcs;
    private final boolean[] written;
    private final CRC32 crc = new CRC32();
    private final byte[] scratch;
    private long newestTick = -1L;
    private int size;

    /**
     * Erzeugt einen Puffer mit {@link #DEFAULT_DEPTH} Ticks.
     *
     * @param axisCount Achsenzahl je Tick
     */
    public InputSnapshotRingBuffer(int axisCount) {
        this(DEFAULT_DEPTH, axisCount);
    }

    /**
     * Erzeugt einen Puffer.
     *
     * @param capacity  Tiefe in Ticks (Zweierpotenz, {@code 2..32768})
     * @param axisCount Achsenzahl je Tick ({@code 0..}{@link InputFrameSnapshot#MAX_AXES})
     */
    public InputSnapshotRingBuffer(int capacity, int axisCount) {
        if (capacity < 2 || capacity > 32768 || Integer.bitCount(capacity) != 1) {
            throw new IllegalArgumentException("capacity muss eine Zweierpotenz in 2..32768 sein: " + capacity);
        }
        if (axisCount < 0 || axisCount > InputFrameSnapshot.MAX_AXES) {
            throw new IllegalArgumentException("Ungültige Achsenzahl: " + axisCount);
        }
        this.capacity = capacity;
        this.axisCount = axisCount;
        this.ticks = new long[capacity];
        this.masks = new long[capacity];
        this.axes = new short[capacity * axisCount];
        this.crcs = new int[capacity];
        this.written = new boolean[capacity];
        this.scratch = new byte[InputFrameSnapshot.encodedSize(axisCount)];
    }

    /**
     * Zeichnet einen Tick auf (allokationsfrei). Ticks müssen streng monoton steigen; Lücken sind erlaubt.
     *
     * @param tick       Simulations-Tick
     * @param buttonMask Tastenmaske
     * @param axisValues Achsenwerte (mindestens {@link #axisCount()} Einträge)
     * @throws IllegalArgumentException bei nicht monotonem Tick oder zu wenigen Achsen
     */
    public void record(long tick, long buttonMask, float[] axisValues) {
        if (tick <= newestTick) {
            throw new IllegalArgumentException("Tick nicht monoton: " + tick + " <= " + newestTick);
        }
        if (axisValues.length < axisCount) {
            throw new IllegalArgumentException("Zu wenige Achsen: " + axisValues.length);
        }
        int slot = (int) (tick & (capacity - 1));
        int base = slot * axisCount;
        for (int i = 0; i < axisCount; i++) {
            axes[base + i] = InputFrameSnapshot.quantize(axisValues[i]);
        }
        store(slot, tick, buttonMask);
    }

    /**
     * Übernimmt einen bereits quantisierten, verifizierten Snapshot (z. B. vom Netzwerk oder aus einem Replay).
     *
     * @param snapshot Snapshot
     * @throws IllegalArgumentException bei CRC-Fehler, falscher Achsenzahl oder nicht monotonem Tick
     */
    public void put(InputFrameSnapshot snapshot) {
        if (!snapshot.isValid()) {
            throw new IllegalArgumentException("CRC32-Fehler: " + snapshot);
        }
        if (snapshot.axisCount() != axisCount) {
            throw new IllegalArgumentException("Achsenzahl " + snapshot.axisCount() + " != " + axisCount);
        }
        if (snapshot.tick() <= newestTick) {
            throw new IllegalArgumentException("Tick nicht monoton: " + snapshot.tick());
        }
        int slot = (int) (snapshot.tick() & (capacity - 1));
        for (int i = 0; i < axisCount; i++) {
            axes[slot * axisCount + i] = snapshot.rawAxis(i);
        }
        store(slot, snapshot.tick(), snapshot.buttonMask());
    }

    private void store(int slot, long tick, long buttonMask) {
        ticks[slot] = tick;
        masks[slot] = buttonMask;
        written[slot] = true;
        crcs[slot] = InputFrameSnapshot.checksum(crc, scratch, tick, buttonMask, axes, slot * axisCount, axisCount);
        newestTick = tick;
        size = 0;
        for (int i = 0; i < capacity; i++) {
            if (isLive(i)) {
                size++;
            }
        }
    }

    private boolean isLive(int slot) {
        return written[slot] && ticks[slot] > newestTick - capacity;
    }

    /**
     * Ob der Tick noch im Puffer liegt.
     *
     * @param tick Tick
     * @return {@code true}, wenn verfügbar
     */
    public boolean contains(long tick) {
        if (tick < 0 || tick > newestTick || tick <= newestTick - capacity) {
            return false;
        }
        int slot = (int) (tick & (capacity - 1));
        return written[slot] && ticks[slot] == tick;
    }

    /**
     * Tastenmaske eines Ticks (allokationsfrei).
     *
     * @param tick Tick
     * @return Maske
     * @throws IllegalArgumentException wenn der Tick nicht (mehr) vorliegt
     */
    public long mask(long tick) {
        return masks[requireSlot(tick)];
    }

    /**
     * Quantisierte Achse eines Ticks (allokationsfrei).
     *
     * @param tick  Tick
     * @param index Achsenindex
     * @return quantisierter Wert
     * @throws IllegalArgumentException wenn der Tick nicht (mehr) vorliegt
     */
    public short rawAxis(long tick, int index) {
        if (index < 0 || index >= axisCount) {
            throw new IndexOutOfBoundsException(index);
        }
        return axes[requireSlot(tick) * axisCount + index];
    }

    /**
     * Snapshot eines Ticks.
     *
     * @param tick Tick
     * @return Snapshot
     * @throws IllegalArgumentException wenn der Tick nicht (mehr) vorliegt
     */
    public InputFrameSnapshot snapshot(long tick) {
        int slot = requireSlot(tick);
        short[] a = new short[axisCount];
        System.arraycopy(axes, slot * axisCount, a, 0, axisCount);
        return new InputFrameSnapshot(tick, masks[slot], a, crcs[slot]);
    }

    private int requireSlot(long tick) {
        if (!contains(tick)) {
            throw new IllegalArgumentException("Tick nicht im Ringpuffer: " + tick);
        }
        return (int) (tick & (capacity - 1));
    }

    /**
     * Ältester verfügbarer Tick oder {@code -1}.
     *
     * @return Tick
     */
    public long oldestTick() {
        if (newestTick < 0) {
            return -1L;
        }
        for (long t = Math.max(0L, newestTick - capacity + 1); t <= newestTick; t++) {
            if (contains(t)) {
                return t;
            }
        }
        return -1L;
    }

    /**
     * Neuester Tick oder {@code -1}.
     *
     * @return Tick
     */
    public long newestTick() {
        return newestTick;
    }

    /**
     * Anzahl verfügbarer Ticks.
     *
     * @return Anzahl
     */
    public int size() {
        return size;
    }

    /**
     * Tiefe.
     *
     * @return Kapazität in Ticks
     */
    public int capacity() {
        return capacity;
    }

    /**
     * Achsenzahl je Tick.
     *
     * @return Achsenzahl
     */
    public int axisCount() {
        return axisCount;
    }

    /**
     * Serialisiert alle verfügbaren Ticks (ältester zuerst).
     *
     * @return Bytes
     */
    public byte[] toBytes() {
        ByteBuffer out = ByteBuffer.allocate(10 + size * InputFrameSnapshot.encodedSize(axisCount));
        out.putInt(MAGIC).putShort((short) capacity).putShort((short) axisCount).putShort((short) size);
        long oldest = oldestTick();
        for (long t = oldest; t >= 0 && t <= newestTick; t++) {
            if (contains(t)) {
                snapshot(t).writeTo(out);
            }
        }
        return out.array();
    }

    /**
     * Stellt einen Puffer aus {@link #toBytes()} wieder her; jeder Snapshot wird per CRC32 geprüft.
     *
     * @param data Bytes
     * @return Puffer
     * @throws IllegalArgumentException bei Formatfehlern oder CRC-Fehlern
     */
    public static InputSnapshotRingBuffer fromBytes(byte[] data) {
        ByteBuffer in = ByteBuffer.wrap(data);
        if (in.remaining() < 10 || in.getInt() != MAGIC) {
            throw new IllegalArgumentException("Kein KIRB-Ringpuffer");
        }
        int cap = Short.toUnsignedInt(in.getShort());
        int axisCount = Short.toUnsignedInt(in.getShort());
        int count = Short.toUnsignedInt(in.getShort());
        InputSnapshotRingBuffer ring = new InputSnapshotRingBuffer(cap, axisCount);
        for (int i = 0; i < count; i++) {
            ring.put(InputFrameSnapshot.readFrom(in));
        }
        if (in.hasRemaining()) {
            throw new IllegalArgumentException("Überzählige Bytes im Ringpuffer");
        }
        return ring;
    }
}
