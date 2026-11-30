package de.swfdtf.state;

import java.nio.ByteBuffer;

/**
 * Rollback-Snapshot-Ringpuffer ({@code #5024}): hält die serialisierten Spielzustände der letzten {@code N} Ticks in
 * einem einzigen Off-Heap-Puffer ({@link ByteBuffer#allocateDirect(int)}). Jeder Zustand wird in Seiten fester Größe
 * („Komponenten“) zerlegt; Seiten, die sich gegenüber dem vorherigen Snapshot nicht geändert haben, werden per
 * Referenzzähler geteilt (Copy-on-Write) statt kopiert. Speichern und Laden arbeiten mit absoluten Bulk-Kopien und
 * allokieren nach der Konstruktion nichts mehr.
 *
 * <p>Wird ein Tick gespeichert, der kleiner oder gleich dem neuesten gespeicherten Tick ist (Resimulation nach einem
 * Rollback), verwirft der Ring zuvor alle Snapshots ab diesem Tick. Ist der Ring voll, wird der älteste verdrängt.</p>
 */
public final class RollbackStateRing {

    /** Standard-Seitengröße in Bytes. */
    public static final int DEFAULT_PAGE_SIZE = 4096;

    private final int capacity;
    private final int maxStateBytes;
    private final int pageSize;
    private final int pagesPerState;
    private final ByteBuffer pool;
    private final int[] refCounts;
    private final int[] freeStack;
    private int freeCount;
    private final long[] ticks;
    private final int[] lengths;
    private final int[][] pageTables;
    private int head;
    private int count;
    private long pagesCopied;
    private long pagesShared;
    private int lastSaveCopied;

    /**
     * Erzeugt einen Ring mit Standard-Seitengröße.
     *
     * @param capacity      Anzahl gehaltener Ticks
     * @param maxStateBytes maximale Zustandsgröße in Bytes
     */
    public RollbackStateRing(int capacity, int maxStateBytes) {
        this(capacity, maxStateBytes, DEFAULT_PAGE_SIZE);
    }

    /**
     * Erzeugt einen Ring.
     *
     * @param capacity      Anzahl gehaltener Ticks (mindestens 1)
     * @param maxStateBytes maximale Zustandsgröße in Bytes (mindestens 1)
     * @param pageSize      Seitengröße in Bytes (Vielfaches von 8)
     * @throws IllegalArgumentException bei ungültigen Parametern oder zu großem Pool
     */
    public RollbackStateRing(int capacity, int maxStateBytes, int pageSize) {
        if (capacity < 1 || maxStateBytes < 1 || pageSize < 8 || pageSize % 8 != 0) {
            throw new IllegalArgumentException("Ungültige Ring-Parameter");
        }
        this.capacity = capacity;
        this.maxStateBytes = maxStateBytes;
        this.pageSize = pageSize;
        this.pagesPerState = (maxStateBytes + pageSize - 1) / pageSize;
        long poolBytes = (long) capacity * pagesPerState * pageSize;
        if (poolBytes > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Pool zu groß: " + poolBytes);
        }
        int totalPages = capacity * pagesPerState;
        this.pool = ByteBuffer.allocateDirect((int) poolBytes);
        this.refCounts = new int[totalPages];
        this.freeStack = new int[totalPages];
        for (int i = 0; i < totalPages; i++) {
            freeStack[i] = totalPages - 1 - i;
        }
        this.freeCount = totalPages;
        this.ticks = new long[capacity];
        this.lengths = new int[capacity];
        this.pageTables = new int[capacity][pagesPerState];
    }

    /**
     * Speichert den Zustand eines Ticks aus {@code [position, limit)} von {@code state}; die Position bleibt
     * unverändert.
     *
     * @param tick  Tick
     * @param state Quellpuffer (heap oder direct)
     * @throws IllegalArgumentException wenn der Zustand größer als {@code maxStateBytes} ist
     */
    public void save(long tick, ByteBuffer state) {
        int length = state.remaining();
        if (length > maxStateBytes) {
            throw new IllegalArgumentException("Zustand zu groß: " + length + " > " + maxStateBytes);
        }
        while (count > 0 && ticks[slot(count - 1)] >= tick) {
            releaseEntry(slot(count - 1));
            count--;
        }
        if (count == capacity) {
            releaseEntry(head);
            head = (head + 1) % capacity;
            count--;
        }
        int prev = count > 0 ? slot(count - 1) : -1;
        int target = slot(count);
        int base = state.position();
        int pages = pageCount(length);
        int copied = 0;
        int[] table = pageTables[target];
        for (int p = 0; p < pages; p++) {
            int offset = p * pageSize;
            int pageLength = Math.min(pageSize, length - offset);
            if (prev >= 0 && samePage(prev, p, pageLength, state, base + offset)) {
                int shared = pageTables[prev][p];
                refCounts[shared]++;
                table[p] = shared;
                pagesShared++;
            } else {
                int page = freeStack[--freeCount];
                refCounts[page] = 1;
                pool.put(page * pageSize, state, base + offset, pageLength);
                table[p] = page;
                copied++;
            }
        }
        pagesCopied += copied;
        lastSaveCopied = copied;
        ticks[target] = tick;
        lengths[target] = length;
        count++;
    }

    /**
     * Lädt den Zustand eines Ticks an die aktuelle Position von {@code dst} und rückt diese um die Länge vor.
     *
     * @param tick Tick
     * @param dst  Zielpuffer mit ausreichend freiem Platz
     * @return Länge in Bytes oder {@code -1}, wenn der Tick nicht (mehr) gespeichert ist
     */
    public int load(long tick, ByteBuffer dst) {
        int entry = find(tick);
        if (entry < 0) {
            return -1;
        }
        int length = lengths[entry];
        int base = dst.position();
        int[] table = pageTables[entry];
        int pages = pageCount(length);
        for (int p = 0; p < pages; p++) {
            int offset = p * pageSize;
            dst.put(base + offset, pool, table[p] * pageSize, Math.min(pageSize, length - offset));
        }
        dst.position(base + length);
        return length;
    }

    /**
     * Prüft, ob ein Tick gespeichert ist.
     *
     * @param tick Tick
     * @return {@code true}, wenn vorhanden
     */
    public boolean contains(long tick) {
        return find(tick) >= 0;
    }

    /**
     * Länge des gespeicherten Zustands eines Ticks.
     *
     * @param tick Tick
     * @return Länge oder {@code -1}
     */
    public int length(long tick) {
        int entry = find(tick);
        return entry < 0 ? -1 : lengths[entry];
    }

    /**
     * Ältester gespeicherter Tick.
     *
     * @return Tick oder {@link Long#MIN_VALUE}, wenn leer
     */
    public long oldestTick() {
        return count == 0 ? Long.MIN_VALUE : ticks[head];
    }

    /**
     * Neuester gespeicherter Tick.
     *
     * @return Tick oder {@link Long#MIN_VALUE}, wenn leer
     */
    public long newestTick() {
        return count == 0 ? Long.MIN_VALUE : ticks[slot(count - 1)];
    }

    /**
     * Verwirft alle Snapshots.
     */
    public void clear() {
        while (count > 0) {
            releaseEntry(slot(count - 1));
            count--;
        }
        head = 0;
    }

    /**
     * Anzahl gespeicherter Ticks.
     *
     * @return Anzahl
     */
    public int size() {
        return count;
    }

    /**
     * Maximale Anzahl gespeicherter Ticks.
     *
     * @return Kapazität
     */
    public int capacity() {
        return capacity;
    }

    /**
     * Seitengröße in Bytes.
     *
     * @return Seitengröße
     */
    public int pageSize() {
        return pageSize;
    }

    /**
     * Anzahl freier Seiten im Off-Heap-Pool.
     *
     * @return freie Seiten
     */
    public int freePages() {
        return freeCount;
    }

    /**
     * Gesamtgröße des Off-Heap-Pools in Bytes.
     *
     * @return Bytes
     */
    public int poolBytes() {
        return pool.capacity();
    }

    /**
     * Seiten, die beim letzten {@link #save(long, ByteBuffer)} kopiert wurden.
     *
     * @return kopierte Seiten
     */
    public int lastSaveCopiedPages() {
        return lastSaveCopied;
    }

    /**
     * Insgesamt kopierte Seiten.
     *
     * @return Anzahl
     */
    public long pagesCopied() {
        return pagesCopied;
    }

    /**
     * Insgesamt per Copy-on-Write geteilte Seiten.
     *
     * @return Anzahl
     */
    public long pagesShared() {
        return pagesShared;
    }

    private boolean samePage(int prevEntry, int page, int pageLength, ByteBuffer state, int stateIndex) {
        int prevLength = lengths[prevEntry];
        if (page >= pageCount(prevLength) || Math.min(pageSize, prevLength - page * pageSize) != pageLength) {
            return false;
        }
        int poolIndex = pageTables[prevEntry][page] * pageSize;
        int i = 0;
        for (; i + 8 <= pageLength; i += 8) {
            if (pool.getLong(poolIndex + i) != state.getLong(stateIndex + i)) {
                return false;
            }
        }
        for (; i < pageLength; i++) {
            if (pool.get(poolIndex + i) != state.get(stateIndex + i)) {
                return false;
            }
        }
        return true;
    }

    private void releaseEntry(int entry) {
        int[] table = pageTables[entry];
        int pages = pageCount(lengths[entry]);
        for (int p = 0; p < pages; p++) {
            int page = table[p];
            if (--refCounts[page] == 0) {
                freeStack[freeCount++] = page;
            }
        }
    }

    private int find(long tick) {
        for (int i = count - 1; i >= 0; i--) {
            int s = slot(i);
            if (ticks[s] == tick) {
                return s;
            }
            if (ticks[s] < tick) {
                return -1;
            }
        }
        return -1;
    }

    private int pageCount(int length) {
        return (length + pageSize - 1) / pageSize;
    }

    private int slot(int index) {
        return (head + index) % capacity;
    }
}
