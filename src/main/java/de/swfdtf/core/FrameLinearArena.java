package de.swfdtf.core;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Zero-GC-Bump-Allocator für frame-lokale Temporärdaten im Off-Heap-Speicher ({@code #3426}).
 *
 * <p>Die Arena reserviert einmalig einen nativen Speicherblock (Direct-{@link ByteBuffer}, nativer
 * Byte-Order, 64-Byte-aligniert). {@link #allocate(int, int)} verschiebt nur einen Zeiger und liefert einen
 * Byte-Offset in {@link #memory()} zurück — es entsteht pro Allokation <b>kein</b> Heap-Objekt.
 * {@link #endFrame()} setzt den Zeiger am Tick-Ende zurück; {@link EngineApplication#registerFrameArena}
 * erledigt das automatisch nach jedem Fixed-Step.</p>
 *
 * <p>Die Semantik folgt Panamas {@code Arena.ofConfined()}/{@code Arena.ofShared()}: eine
 * {@link Mode#CONFINED}-Arena darf nur vom erzeugenden Thread benutzt werden, eine {@link Mode#SHARED}-Arena
 * von beliebigen Threads (CAS-Bump). Hinweis: {@code java.lang.foreign} ist in Java 21 noch Preview-API;
 * deshalb nutzt die Referenz-Implementierung Direct-Buffer und lässt sich unter Java 22+ ohne API-Bruch auf
 * {@code MemorySegment} umstellen.</p>
 */
public final class FrameLinearArena implements AutoCloseable {

    /** Basis-Alignment des reservierten Speicherblocks in Bytes. */
    public static final int BASE_ALIGNMENT = 64;

    /**
     * Thread-Modell der Arena.
     */
    public enum Mode {
        /** Nur der erzeugende Thread darf allozieren und zurücksetzen. */
        CONFINED,
        /** Beliebige Threads dürfen allozieren (lock-freier CAS-Bump). */
        SHARED
    }

    private final Mode mode;
    private final Thread ownerThread;
    private final ByteBuffer memory;
    private final int capacity;
    private final AtomicInteger sharedOffset = new AtomicInteger();
    private int confinedOffset;
    private int highWaterMark;
    private long frameIndex;
    private boolean closed;

    private FrameLinearArena(Mode mode, int capacityBytes) {
        if (capacityBytes <= 0) {
            throw new IllegalArgumentException("capacityBytes must be > 0");
        }
        this.mode = mode;
        this.ownerThread = Thread.currentThread();
        this.capacity = capacityBytes;
        // alignedSlice rundet auch das Ende ab: daher auf ein Vielfaches der Ausrichtung auffüllen (#3227).
        int padded = Math.multiplyExact((capacityBytes + BASE_ALIGNMENT - 1) / BASE_ALIGNMENT, BASE_ALIGNMENT);
        this.memory = ByteBuffer.allocateDirect(Math.addExact(padded, BASE_ALIGNMENT))
                .alignedSlice(BASE_ALIGNMENT)
                .limit(capacityBytes)
                .slice()
                .order(ByteOrder.nativeOrder());
    }

    /**
     * Erzeugt eine thread-gebundene Arena (Gegenstück zu {@code Arena.ofConfined()}).
     *
     * @param capacityBytes Kapazität pro Frame in Bytes
     * @return neue Arena
     * @throws IllegalArgumentException wenn {@code capacityBytes <= 0}
     */
    public static FrameLinearArena ofConfined(int capacityBytes) {
        return new FrameLinearArena(Mode.CONFINED, capacityBytes);
    }

    /**
     * Erzeugt eine zwischen Threads geteilte Arena (Gegenstück zu {@code Arena.ofShared()}).
     *
     * @param capacityBytes Kapazität pro Frame in Bytes
     * @return neue Arena
     * @throws IllegalArgumentException wenn {@code capacityBytes <= 0}
     */
    public static FrameLinearArena ofShared(int capacityBytes) {
        return new FrameLinearArena(Mode.SHARED, capacityBytes);
    }

    /**
     * Alloziert {@code bytes} Bytes mit 8-Byte-Alignment.
     *
     * @param bytes Anzahl Bytes
     * @return Byte-Offset der Allokation in {@link #memory()}
     * @throws IllegalStateException bei Überlauf, Fremd-Thread-Zugriff (confined) oder geschlossener Arena
     */
    public int allocate(int bytes) {
        return allocate(bytes, Long.BYTES);
    }

    /**
     * Alloziert {@code bytes} Bytes mit dem angegebenen Alignment (Zweierpotenz, maximal
     * {@link #BASE_ALIGNMENT}).
     *
     * @param bytes     Anzahl Bytes (nicht negativ)
     * @param alignment Alignment in Bytes
     * @return Byte-Offset der Allokation in {@link #memory()}
     * @throws IllegalArgumentException bei ungültiger Größe oder ungültigem Alignment
     * @throws IllegalStateException    bei Überlauf, Fremd-Thread-Zugriff (confined) oder geschlossener Arena
     */
    public int allocate(int bytes, int alignment) {
        if (bytes < 0) {
            throw new IllegalArgumentException("bytes must be >= 0");
        }
        if (alignment <= 0 || Integer.bitCount(alignment) != 1 || alignment > BASE_ALIGNMENT) {
            throw new IllegalArgumentException("alignment must be a power of two <= " + BASE_ALIGNMENT);
        }
        checkAccess();
        int mask = alignment - 1;
        if (mode == Mode.CONFINED) {
            int start = (confinedOffset + mask) & ~mask;
            int end = checkedEnd(start, bytes);
            confinedOffset = end;
            if (end > highWaterMark) {
                highWaterMark = end;
            }
            return start;
        }
        while (true) {
            int current = sharedOffset.get();
            int start = (current + mask) & ~mask;
            int end = checkedEnd(start, bytes);
            if (sharedOffset.compareAndSet(current, end)) {
                return start;
            }
        }
    }

    /**
     * Setzt die Arena am Tick-Ende zurück; alle Offsets des vergangenen Frames werden ungültig.
     *
     * @throws IllegalStateException bei Fremd-Thread-Zugriff (confined) oder geschlossener Arena
     */
    public void endFrame() {
        checkAccess();
        int used = usedBytes();
        if (used > highWaterMark) {
            highWaterMark = used;
        }
        confinedOffset = 0;
        sharedOffset.set(0);
        frameIndex++;
    }

    /**
     * Liefert den gemeinsamen Off-Heap-Speicher (absolute Zugriffe über die Offsets aus {@link #allocate}).
     *
     * @return nativer Speicherblock in nativer Byte-Order
     */
    public ByteBuffer memory() {
        return memory;
    }

    /**
     * Liefert das Thread-Modell.
     *
     * @return Modus
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Liefert die im aktuellen Frame belegten Bytes.
     *
     * @return belegte Bytes
     */
    public int usedBytes() {
        return mode == Mode.CONFINED ? confinedOffset : sharedOffset.get();
    }

    /**
     * Liefert die Kapazität pro Frame.
     *
     * @return Kapazität in Bytes
     */
    public int capacityBytes() {
        return capacity;
    }

    /**
     * Liefert die maximale Belegung über alle bisherigen Frames (nur bis zum letzten {@link #endFrame()} exakt
     * für geteilte Arenen).
     *
     * @return Höchststand in Bytes
     */
    public int highWaterMark() {
        return Math.max(highWaterMark, usedBytes());
    }

    /**
     * Liefert die Anzahl abgeschlossener Frames.
     *
     * @return Frame-Zähler
     */
    public long frameIndex() {
        return frameIndex;
    }

    /**
     * Prüft, ob die Arena geschlossen ist.
     *
     * @return {@code true} nach {@link #close()}
     */
    public boolean isClosed() {
        return closed;
    }

    /**
     * Schließt die Arena; weitere Allokationen schlagen fehl. Der native Block wird mit dem Buffer freigegeben.
     */
    @Override
    public void close() {
        closed = true;
    }

    private int checkedEnd(int start, int bytes) {
        long end = (long) start + bytes;
        if (end > capacity) {
            throw new IllegalStateException("FrameLinearArena overflow: requested " + bytes
                    + " bytes, capacity " + capacity);
        }
        return (int) end;
    }

    private void checkAccess() {
        if (closed) {
            throw new IllegalStateException("FrameLinearArena is closed");
        }
        if (mode == Mode.CONFINED && Thread.currentThread() != ownerThread) {
            throw new IllegalStateException("confined FrameLinearArena accessed from foreign thread");
        }
    }
}
