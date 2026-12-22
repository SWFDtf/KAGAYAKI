package de.swfdtf.core;

import java.nio.ByteBuffer;
import java.util.Objects;

/**
 * Off-Heap-Allokator für Frame-temporäre Puffer über {@code java.lang.foreign.Arena} ({@code #5524}).
 *
 * <p>Ein einmal reservierter nativer Block wird per Zeiger-Bump vergeben und mit {@link #reset()} je Frame geleert.
 * {@link #allocate(int, int)} liefert nur einen Offset in {@link #buffer()} und erzeugt kein Java-Objekt. Gelesen und
 * geschrieben wird mit den absoluten Methoden des Puffers. Nicht thread-sicher (ein Frame-Thread).</p>
 */
public final class ArenaAllocator implements AutoCloseable {

    private static final int BLOCK_ALIGNMENT = 64;

    private final AutoCloseable arena;
    private final ByteBuffer buffer;
    private int used;
    private int highWaterMark;
    private boolean closed;

    /**
     * Reserviert den nativen Block.
     *
     * @param capacityBytes Kapazität in Bytes, größer 0
     */
    public ArenaAllocator(int capacityBytes) {
        if (capacityBytes <= 0) {
            throw new IllegalArgumentException("capacityBytes muss positiv sein: " + capacityBytes);
        }
        Object shared = ForeignAccess.sharedArena();
        this.arena = (AutoCloseable) Objects.requireNonNull(shared);
        this.buffer = ForeignAccess.view(ForeignAccess.allocate(shared, capacityBytes, BLOCK_ALIGNMENT));
    }

    /**
     * Vergibt einen Bereich im aktuellen Frame.
     *
     * @param bytes     Größe, nicht negativ
     * @param alignment Zweierpotenz bis 64
     * @return Offset in {@link #buffer()}
     * @throws KagayakiException     wenn die Kapazität nicht reicht
     * @throws IllegalStateException nach {@link #close()}
     */
    public int allocate(int bytes, int alignment) {
        requireOpen();
        if (bytes < 0 || alignment <= 0 || alignment > BLOCK_ALIGNMENT || Integer.bitCount(alignment) != 1) {
            throw new IllegalArgumentException("Ungültige Anforderung: " + bytes + " B, Ausrichtung " + alignment);
        }
        long offset = (used + (long) alignment - 1) & -(long) alignment;
        if (offset + bytes > buffer.capacity()) {
            throw new KagayakiException("Frame-Arena voll: " + (offset + bytes) + " > " + buffer.capacity());
        }
        used = (int) (offset + bytes);
        highWaterMark = Math.max(highWaterMark, used);
        return (int) offset;
    }

    /**
     * Gesamter nativer Block in nativer Byte-Reihenfolge (direkter Puffer, auch für GL-Uploads).
     *
     * @return Puffer
     */
    public ByteBuffer buffer() {
        requireOpen();
        return buffer;
    }

    /** Gibt alle Vergaben des Frames frei. */
    public void reset() {
        used = 0;
    }

    /**
     * Belegte Bytes seit dem letzten {@link #reset()}.
     *
     * @return Bytes
     */
    public int used() {
        return used;
    }

    /**
     * Höchste Belegung seit der Erzeugung.
     *
     * @return Bytes
     */
    public int highWaterMark() {
        return highWaterMark;
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            arena.close();
        } catch (Exception e) {
            throw new IllegalStateException("Arena konnte nicht geschlossen werden", e);
        }
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("ArenaAllocator ist geschlossen");
        }
    }
}
