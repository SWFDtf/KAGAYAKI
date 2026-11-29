package de.swfdtf.platform;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Begrenzte Lebensdauer für nativen Speicher eines HID-Handles ({@code #2424}), nachgebildet nach
 * {@code java.lang.foreign.Arena} (in Java 21 noch Preview). Segmente liegen in Direct-Buffern außerhalb des Heaps;
 * {@link #close()} gibt alle Segmente gemeinsam frei, danach wirft jeder Zugriff {@link IllegalStateException}.
 *
 * <p>Ein späteres FFM-Backend ersetzt die Direct-Buffer durch {@code MemorySegment}s einer echten {@code Arena};
 * die prozessweite Bilanz {@link #liveBytesGlobal()} erlaubt Leck-Prüfungen in Tests.</p>
 */
public final class HidNativeArena implements AutoCloseable {

    private static final AtomicLong GLOBAL_LIVE_BYTES = new AtomicLong();

    private final List<Segment> segments = new ArrayList<>();
    private long allocatedBytes;
    private boolean alive = true;

    /** Erzeugt eine offene Arena. */
    public HidNativeArena() {
    }

    /**
     * Prozessweit noch nicht freigegebene Bytes aller Arenen.
     *
     * @return Bytes
     */
    public static long liveBytesGlobal() {
        return GLOBAL_LIVE_BYTES.get();
    }

    /**
     * Alloziert ein genulltes Segment.
     *
     * @param byteSize Größe in Bytes ({@code > 0})
     * @return Segment
     * @throws IllegalStateException wenn die Arena geschlossen ist
     */
    public synchronized Segment allocate(int byteSize) {
        ensureAlive();
        if (byteSize <= 0) {
            throw new IllegalArgumentException("byteSize muss > 0 sein: " + byteSize);
        }
        Segment s = new Segment(this, ByteBuffer.allocateDirect(byteSize));
        segments.add(s);
        allocatedBytes += byteSize;
        GLOBAL_LIVE_BYTES.addAndGet(byteSize);
        return s;
    }

    /**
     * Ob die Arena noch offen ist.
     *
     * @return {@code true}, wenn offen
     */
    public synchronized boolean isAlive() {
        return alive;
    }

    /**
     * Aktuell belegte Bytes dieser Arena (0 nach {@link #close()}).
     *
     * @return Bytes
     */
    public synchronized long allocatedBytes() {
        return allocatedBytes;
    }

    /**
     * Anzahl lebender Segmente.
     *
     * @return Anzahl
     */
    public synchronized int segmentCount() {
        return segments.size();
    }

    /** Gibt alle Segmente frei (idempotent). */
    @Override
    public synchronized void close() {
        if (!alive) {
            return;
        }
        alive = false;
        for (Segment s : segments) {
            s.buffer = null;
        }
        segments.clear();
        GLOBAL_LIVE_BYTES.addAndGet(-allocatedBytes);
        allocatedBytes = 0;
    }

    private void ensureAlive() {
        if (!alive) {
            throw new IllegalStateException("Arena bereits geschlossen");
        }
    }

    /** Natives Speichersegment einer {@link HidNativeArena}. */
    public static final class Segment {

        private final HidNativeArena owner;
        private final int byteSize;
        private ByteBuffer buffer;

        private Segment(HidNativeArena owner, ByteBuffer buffer) {
            this.owner = owner;
            this.buffer = buffer;
            this.byteSize = buffer.capacity();
        }

        /**
         * Größe in Bytes.
         *
         * @return Bytes
         */
        public int byteSize() {
            return byteSize;
        }

        /**
         * Ob das Segment noch gültig ist.
         *
         * @return {@code true}, solange die Arena offen ist
         */
        public boolean isAlive() {
            return buffer != null;
        }

        /**
         * Kopiert {@code length} Bytes aus {@code src} an den Segmentanfang.
         *
         * @param src    Quelle
         * @param offset Quell-Offset
         * @param length Länge ({@code <= byteSize()})
         */
        public void copyFrom(byte[] src, int offset, int length) {
            ByteBuffer b = live();
            b.put(0, src, offset, length);
        }

        /**
         * Kopiert {@code length} Bytes vom Segmentanfang nach {@code dst}.
         *
         * @param dst    Ziel
         * @param offset Ziel-Offset
         * @param length Länge ({@code <= byteSize()})
         */
        public void copyTo(byte[] dst, int offset, int length) {
            ByteBuffer b = live();
            b.get(0, dst, offset, length);
        }

        private ByteBuffer live() {
            ByteBuffer b = buffer;
            if (b == null) {
                throw new IllegalStateException("Segment gehört zu geschlossener Arena");
            }
            return b;
        }

        /**
         * Besitzende Arena.
         *
         * @return Arena
         */
        public HidNativeArena owner() {
            return owner;
        }
    }
}
