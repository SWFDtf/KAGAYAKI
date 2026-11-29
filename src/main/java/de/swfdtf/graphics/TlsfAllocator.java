package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Two-Level-Segregated-Fit-Suballokator über einen linearen Adressbereich ({@code #4625}).
 *
 * <p>Freie Blöcke liegen in {@code 64 × 16} Freilisten (erste Ebene: Zweierpotenz, zweite Ebene: 16 lineare
 * Unterteilungen); zwei Bitmaps finden die passende nicht leere Liste mit {@code numberOfTrailingZeros} in O(1).
 * Gesucht wird „good fit“ (Anfrage auf die nächste Listengrenze aufgerundet), freigegebene Blöcke verschmelzen
 * sofort mit freien physischen Nachbarn. Blockdaten stehen in parallelen Arrays, Block-IDs werden recycelt — im
 * eingeschwungenen Zustand ist der Allokator allokationsfrei.</p>
 */
public final class TlsfAllocator {

    private static final int SL_LOG = 4;
    private static final int SL_COUNT = 1 << SL_LOG;
    private static final int FL_COUNT = 64;
    private static final int NONE = -1;
    private static final int SCAN_LIMIT = 8;

    private final long capacity;
    private final long granularity;
    private long[] offsets = new long[64];
    private long[] sizes = new long[64];
    private long[] requested = new long[64];
    private int[] prevPhys = new int[64];
    private int[] nextPhys = new int[64];
    private int[] prevFree = new int[64];
    private int[] nextFree = new int[64];
    private boolean[] free = new boolean[64];
    private int blockTop;
    private int[] recycled = new int[64];
    private int recycledTop;
    private long flBitmap;
    private final int[] slBitmap = new int[FL_COUNT];
    private final int[] heads = new int[FL_COUNT * SL_COUNT];
    private long freeBytes;
    private int liveAllocations;
    private long requestedBytes;
    private int lastBlock;

    /**
     * Erzeugt einen Allokator über {@code [0, capacity)}.
     *
     * @param capacity    Größe in Bytes (Vielfaches von {@code granularity})
     * @param granularity Mindestgröße/-ausrichtung jedes Blocks (Zweierpotenz ≥ 16)
     */
    public TlsfAllocator(long capacity, long granularity) {
        if (granularity < 16 || Long.bitCount(granularity) != 1) {
            throw new IllegalArgumentException("granularity muss Zweierpotenz >= 16 sein: " + granularity);
        }
        if (capacity < granularity || capacity % granularity != 0) {
            throw new IllegalArgumentException("capacity muss Vielfaches von granularity sein: " + capacity);
        }
        this.capacity = capacity;
        this.granularity = granularity;
        Arrays.fill(heads, NONE);
        int b = newBlock(0, capacity);
        prevPhys[b] = NONE;
        nextPhys[b] = NONE;
        insertFree(b);
        lastBlock = b;
        freeBytes = capacity;
    }

    /**
     * Belegt einen Block.
     *
     * @param size      Größe in Bytes (> 0, wird auf die Granularität aufgerundet)
     * @param alignment Ausrichtung (Zweierpotenz)
     * @return Block-ID oder {@code -1}, wenn kein passender freier Block existiert
     * @throws IllegalArgumentException bei {@code size <= 0} oder ungültiger Ausrichtung
     */
    public int allocate(long size, long alignment) {
        if (size <= 0 || size > capacity) {
            return size <= 0 ? fail("size <= 0") : NONE;
        }
        if (alignment <= 0 || Long.bitCount(alignment) != 1) {
            return fail("alignment muss Zweierpotenz sein: " + alignment);
        }
        // Größenklassen-Rundung auf die Listengrenze (≤ 1/16 interner Verschnitt): freigegebene Blöcke passen
        // exakt auf spätere Anfragen derselben Klasse und zerfallen nicht in unbrauchbare Reste.
        long rounded = (size + granularity - 1) & -granularity;
        long step = 1L << (63 - Long.numberOfLeadingZeros(rounded) - SL_LOG);
        rounded = (rounded + step - 1) & -step;
        long align = Math.max(alignment, granularity);
        long request = rounded + (align - granularity);
        int b = findFree(request);
        if (b == NONE) {
            return NONE;
        }
        removeFree(b);
        long aligned = (offsets[b] + align - 1) & -align;
        long pad = aligned - offsets[b];
        if (pad > 0) {
            int front = newBlock(offsets[b], pad);
            prevPhys[front] = prevPhys[b];
            nextPhys[front] = b;
            if (prevPhys[b] != NONE) {
                nextPhys[prevPhys[b]] = front;
            }
            prevPhys[b] = front;
            offsets[b] = aligned;
            sizes[b] -= pad;
            insertFree(front);
        }
        long rest = sizes[b] - rounded;
        if (rest >= granularity) {
            int tail = newBlock(offsets[b] + rounded, rest);
            if (b == lastBlock) {
                lastBlock = tail;
            }
            nextPhys[tail] = nextPhys[b];
            prevPhys[tail] = b;
            if (nextPhys[b] != NONE) {
                prevPhys[nextPhys[b]] = tail;
            }
            nextPhys[b] = tail;
            sizes[b] = rounded;
            insertFree(tail);
        }
        free[b] = false;
        freeBytes -= sizes[b];
        requested[b] = size;
        requestedBytes += size;
        liveAllocations++;
        return b;
    }

    /**
     * Gibt einen Block frei und verschmilzt ihn mit freien Nachbarn.
     *
     * @param block Block-ID aus {@link #allocate}
     * @throws IllegalArgumentException bei unbekanntem oder bereits freiem Block
     */
    public void free(int block) {
        if (block < 0 || block >= blockTop || free[block] || sizes[block] == 0) {
            throw new IllegalArgumentException("Ungültiger oder bereits freier Block: " + block);
        }
        free[block] = true;
        freeBytes += sizes[block];
        requestedBytes -= requested[block];
        liveAllocations--;
        int b = block;
        int next = nextPhys[b];
        if (next != NONE && free[next]) {
            removeFree(next);
            if (next == lastBlock) {
                lastBlock = b;
            }
            sizes[b] += sizes[next];
            nextPhys[b] = nextPhys[next];
            if (nextPhys[next] != NONE) {
                prevPhys[nextPhys[next]] = b;
            }
            releaseBlock(next);
        }
        int prev = prevPhys[b];
        if (prev != NONE && free[prev]) {
            removeFree(prev);
            if (b == lastBlock) {
                lastBlock = prev;
            }
            sizes[prev] += sizes[b];
            nextPhys[prev] = nextPhys[b];
            if (nextPhys[b] != NONE) {
                prevPhys[nextPhys[b]] = prev;
            }
            releaseBlock(b);
            b = prev;
        }
        insertFree(b);
    }

    /**
     * Offset eines belegten Blocks.
     *
     * @param block Block-ID
     * @return Offset in Bytes
     */
    public long offset(int block) {
        return offsets[block];
    }

    /**
     * Größe eines Blocks (aufgerundet).
     *
     * @param block Block-ID
     * @return Größe in Bytes
     */
    public long size(int block) {
        return sizes[block];
    }

    /**
     * Gesamtgröße.
     *
     * @return Bytes
     */
    public long capacity() {
        return capacity;
    }

    /**
     * Freie Bytes.
     *
     * @return Bytes
     */
    public long freeBytes() {
        return freeBytes;
    }

    /**
     * Belegte Bytes.
     *
     * @return Bytes
     */
    public long usedBytes() {
        return capacity - freeBytes;
    }

    /**
     * Summe der ursprünglich angefragten Bytes aller lebenden Allokationen (ohne Rundung/Ausrichtung).
     *
     * @return Bytes
     */
    public long requestedBytes() {
        return requestedBytes;
    }

    /**
     * Anzahl lebender Allokationen.
     *
     * @return Anzahl
     */
    public int liveAllocations() {
        return liveAllocations;
    }

    /**
     * Größter freier Block.
     *
     * @return Bytes ({@code 0}, wenn voll)
     */
    public long largestFreeBlock() {
        if (flBitmap == 0) {
            return 0;
        }
        int fl = 63 - Long.numberOfLeadingZeros(flBitmap);
        int sl = 31 - Integer.numberOfLeadingZeros(slBitmap[fl]);
        long max = 0;
        for (int b = heads[fl * SL_COUNT + sl]; b != NONE; b = nextFree[b]) {
            max = Math.max(max, sizes[b]);
        }
        return max;
    }

    /**
     * Belegte Spanne: Ende des höchsten belegten Blocks (alles darüber ist ein zusammenhängender freier Rest).
     *
     * @return Bytes
     */
    public long spanBytes() {
        return free[lastBlock] ? offsets[lastBlock] : capacity;
    }

    /**
     * Verschnitt innerhalb der belegten Spanne {@code 1 − belegte Bytes / Spanne} (Fragmentierungsmaß nach
     * Masmano et al., TLSF).
     *
     * @return Anteil {@code 0..1} ({@code 0} ohne Belegung)
     */
    public double spanWaste() {
        long span = spanBytes();
        return span == 0 ? 0.0 : 1.0 - (double) usedBytes() / span;
    }

    /**
     * Externe Fragmentierung {@code 1 − größter freier Block / freie Bytes}.
     *
     * @return Anteil {@code 0..1} ({@code 0} ohne freien Speicher)
     */
    public double fragmentation() {
        return freeBytes == 0 ? 0.0 : 1.0 - (double) largestFreeBlock() / freeBytes;
    }

    private int fail(String message) {
        throw new IllegalArgumentException(message);
    }

    private int findFree(long request) {
        long size = request;
        int fl = 63 - Long.numberOfLeadingZeros(size);
        long roundUp = (1L << (fl - SL_LOG)) - 1;
        if (size + roundUp > 0) {
            size += roundUp;
        }
        fl = 63 - Long.numberOfLeadingZeros(size);
        int sl = (int) ((size >>> (fl - SL_LOG)) & (SL_COUNT - 1));
        int slMap = slBitmap[fl] & (-1 << sl);
        if (slMap == 0) {
            long flMap = fl + 1 >= FL_COUNT ? 0 : flBitmap & (-1L << (fl + 1));
            if (flMap == 0) {
                return NONE;
            }
            fl = Long.numberOfTrailingZeros(flMap);
            slMap = slBitmap[fl];
        }
        sl = Integer.numberOfTrailingZeros(slMap);
        // Begrenzte Adresspräferenz: unter den ersten SCAN_LIMIT Blöcken der Liste den niedrigsten Offset wählen.
        // Hält die belegte Spanne kompakt, die Suche bleibt O(1).
        int best = heads[fl * SL_COUNT + sl];
        int b = nextFree[best];
        for (int i = 1; i < SCAN_LIMIT && b != NONE; i++, b = nextFree[b]) {
            if (offsets[b] < offsets[best]) {
                best = b;
            }
        }
        return best;
    }

    private void insertFree(int b) {
        free[b] = true;
        long size = sizes[b];
        int fl = 63 - Long.numberOfLeadingZeros(size);
        int sl = (int) ((size >>> (fl - SL_LOG)) & (SL_COUNT - 1));
        int list = fl * SL_COUNT + sl;
        int head = heads[list];
        prevFree[b] = NONE;
        nextFree[b] = head;
        if (head != NONE) {
            prevFree[head] = b;
        }
        heads[list] = b;
        flBitmap |= 1L << fl;
        slBitmap[fl] |= 1 << sl;
    }

    private void removeFree(int b) {
        long size = sizes[b];
        int fl = 63 - Long.numberOfLeadingZeros(size);
        int sl = (int) ((size >>> (fl - SL_LOG)) & (SL_COUNT - 1));
        int list = fl * SL_COUNT + sl;
        if (prevFree[b] != NONE) {
            nextFree[prevFree[b]] = nextFree[b];
        } else {
            heads[list] = nextFree[b];
        }
        if (nextFree[b] != NONE) {
            prevFree[nextFree[b]] = prevFree[b];
        }
        if (heads[list] == NONE) {
            slBitmap[fl] &= ~(1 << sl);
            if (slBitmap[fl] == 0) {
                flBitmap &= ~(1L << fl);
            }
        }
    }

    private int newBlock(long offset, long size) {
        int b;
        if (recycledTop > 0) {
            b = recycled[--recycledTop];
        } else {
            if (blockTop == offsets.length) {
                growBlocks();
            }
            b = blockTop++;
        }
        offsets[b] = offset;
        sizes[b] = size;
        free[b] = false;
        return b;
    }

    private void releaseBlock(int b) {
        sizes[b] = 0;
        free[b] = false;
        if (recycledTop == recycled.length) {
            recycled = Arrays.copyOf(recycled, recycled.length * 2);
        }
        recycled[recycledTop++] = b;
    }

    private void growBlocks() {
        int n = offsets.length * 2;
        offsets = Arrays.copyOf(offsets, n);
        sizes = Arrays.copyOf(sizes, n);
        requested = Arrays.copyOf(requested, n);
        prevPhys = Arrays.copyOf(prevPhys, n);
        nextPhys = Arrays.copyOf(nextPhys, n);
        prevFree = Arrays.copyOf(prevFree, n);
        nextFree = Arrays.copyOf(nextFree, n);
        free = Arrays.copyOf(free, n);
    }
}
