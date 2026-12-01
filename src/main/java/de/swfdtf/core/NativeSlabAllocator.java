package de.swfdtf.core;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Größenklassen-basierter Off-Heap-Slab-Allocator für Puffer von {@code 64 B} bis {@code 4 MiB} ({@code #3439}).
 *
 * <p>Eliminiert {@code malloc}-Fragmentierung und Heap-Allokationen auf dem Hot-Path durch:</p>
 * <ul>
 *     <li><b>249 Größenklassen</b> (8-Byte-Schritte bis 128 B, danach 16 Unterteilungen je Zweierpotenz-Oktave
 *     bis 4 MiB; mittlerer Klassen-Verschnitt ~2,0 %),</li>
 *     <li><b>8-MiB-DirectBuffer-Chunks</b>, intern verwaltet über 4-KiB-Seitenläufe mit O(1)-Coalescing
 *     und 60-Bin-Segregated-Free-List (kleine/mittlere Klassen {@code <= 64 KiB} nutzen Multi-Slot-Slabs,
 *     große Klassen {@code > 64 KiB} direkt 4-KiB-alignierte Seitenläufe),</li>
 *     <li><b>primitive {@code long}-Handles</b> ohne Objektallokation pro {@link #alloc(int)}/{@link #free(long)}
 *     mit 26-Bit-Generation-Tag zur sofortigen Erkennung veralteter Handles und Double-Frees.</li>
 * </ul>
 */
public final class NativeSlabAllocator implements AutoCloseable {

    /** Kleinste unterstützte Allokationsklasse (64 Byte). */
    public static final int MIN_ALLOCATION_BYTES = 64;

    /** Größte unterstützte Allokationsklasse (4 MiB). */
    public static final int MAX_ALLOCATION_BYTES = 4 * 1024 * 1024;

    /** Anzahl der Größenklassen von 64 B bis einschließlich 4 MiB. */
    public static final int SIZE_CLASS_COUNT = 249;

    /** Ungültiges Handle (entspricht {@code null} / Fehlerfall). */
    public static final long INVALID_HANDLE = 0L;

    private static final int PAGE_SHIFT = 12;
    private static final int PAGE_SIZE = 1 << PAGE_SHIFT;
    private static final int PAGES_PER_CHUNK = 2048; // 8 MiB je Chunk
    private static final int CHUNK_BYTES = PAGES_PER_CHUNK * PAGE_SIZE;
    private static final int LAST_SLAB_CLASS = 152; // 64 KiB
    private static final int PAGE_BIN_COUNT = 60;
    private static final int MAX_CACHED_EMPTY_CHUNKS = 1;

    private static final long SLOT_OR_PAGE_MASK = 0x7FFL; // 11 Bit (bis 2048 Seiten/Chunk)
    private static final int ID_SHIFT = 11;
    private static final long ID_MASK = 0x3FFFFL; // 18 Bit
    private static final int CLASS_SHIFT = 29;
    private static final long CLASS_MASK = 0x1FFL; // 9 Bit
    private static final int GEN_SHIFT = 38;
    private static final int MAX_GEN = (1 << 26) - 1;

    private static final int[] CLASS_SIZES = buildClassSizes();

    /**
     * Thread-Sicherheitsmodell des Allocators.
     */
    public enum Mode {
        /** Nur für den erzeugenden Thread (ohne Lock-Overhead). */
        CONFINED,
        /** Thread-sicher über internen {@link ReentrantLock}. */
        SHARED
    }

    private static final class Slab {

        private final int slabId;
        private int generation;
        private int classIndex;
        private int blockSize;
        private int slotCount;
        private int chunkId;
        private int startPage;
        private int pages;
        private int chunkOffset;
        private Chunk chunk;
        private int[] freeSlots = new int[64];
        private int[] requestedSizes = new int[64];
        private int freeTop;
        private long allocatedMask;
        private Slab prevPartial;
        private Slab nextPartial;
        private boolean active;

        private Slab(int slabId) {
            this.slabId = slabId;
            this.generation = 1;
        }
    }

    private static final class Chunk {

        private final int chunkId;
        private final ByteBuffer buffer;
        private final int[] state = new int[PAGES_PER_CHUNK];
        private final int[] nextInBin = new int[PAGES_PER_CHUNK];
        private final int[] prevInBin = new int[PAGES_PER_CHUNK];
        private final int[] pageGen = new int[PAGES_PER_CHUNK];
        private final int[] allocRequested = new int[PAGES_PER_CHUNK];
        private final short[] allocClass = new short[PAGES_PER_CHUNK];
        private int freePages;
        private int nextGen = 1;
        private boolean active = true;

        private Chunk(int chunkId) {
            this.chunkId = chunkId;
            this.buffer = ByteBuffer.allocateDirect(CHUNK_BYTES + MIN_ALLOCATION_BYTES)
                    .alignedSlice(MIN_ALLOCATION_BYTES)
                    .limit(CHUNK_BYTES)
                    .slice()
                    .order(ByteOrder.nativeOrder());
            Arrays.fill(nextInBin, -1);
            Arrays.fill(prevInBin, -1);
            this.freePages = PAGES_PER_CHUNK;
            this.state[0] = PAGES_PER_CHUNK;
            this.state[PAGES_PER_CHUNK - 1] = PAGES_PER_CHUNK;
        }
    }

    private final Mode mode;
    private final Thread ownerThread;
    private final ReentrantLock lock;

    private final Slab[] partialHeads = new Slab[LAST_SLAB_CLASS + 1];
    private final int[] freeBinHeads = new int[PAGE_BIN_COUNT];
    private long freeBinMask;

    private Chunk[] chunks = new Chunk[16];
    private int chunkCount;
    private int[] freeChunkIds = new int[16];
    private int freeChunkTop;
    private int activeChunkCount;
    private int emptyChunkCount;

    private Slab[] slabs = new Slab[128];
    private int slabCount;
    private int[] freeSlabIds = new int[128];
    private int freeSlabTop;
    private int activeSlabCount;

    private long reservedBytes;
    private long liveRequestedBytes;
    private long peakLiveRequestedBytes;
    private long liveAllocatedBytes;
    private long liveAllocationCount;
    private long totalAllocations;
    private long totalFrees;
    private boolean closed;

    private NativeSlabAllocator(Mode mode) {
        this.mode = mode;
        this.ownerThread = Thread.currentThread();
        this.lock = mode == Mode.SHARED ? new ReentrantLock() : null;
        Arrays.fill(freeBinHeads, -1);
    }

    /**
     * Erzeugt einen thread-gebundenen Slab-Allocator ohne Lock-Overhead.
     *
     * @return neuer {@link Mode#CONFINED}-Allocator
     */
    public static NativeSlabAllocator ofConfined() {
        return new NativeSlabAllocator(Mode.CONFINED);
    }

    /**
     * Erzeugt einen thread-sicheren Slab-Allocator für den Zugriff durch mehrere Threads.
     *
     * @return neuer {@link Mode#SHARED}-Allocator
     */
    public static NativeSlabAllocator ofShared() {
        return new NativeSlabAllocator(Mode.SHARED);
    }

    /**
     * Bestimmt die Größenklassen-Nummer ({@code 0 .. SIZE_CLASS_COUNT - 1}) in O(1).
     *
     * @param requestedBytes angeforderte Größe in {@code [1, MAX_ALLOCATION_BYTES]}
     * @return Klassenindex
     * @throws IllegalArgumentException wenn {@code requestedBytes <= 0} oder {@code > MAX_ALLOCATION_BYTES}
     */
    public static int sizeClassFor(int requestedBytes) {
        if (requestedBytes <= 0 || requestedBytes > MAX_ALLOCATION_BYTES) {
            throw new IllegalArgumentException(
                    "requestedBytes must be in [1, " + MAX_ALLOCATION_BYTES + "], got " + requestedBytes);
        }
        if (requestedBytes <= MIN_ALLOCATION_BYTES) {
            return 0;
        }
        if (requestedBytes <= 128) {
            return (requestedBytes - MIN_ALLOCATION_BYTES + 7) >>> 3;
        }
        int x = requestedBytes - 1;
        int floorLog2 = 31 - Integer.numberOfLeadingZeros(x);
        int oct = floorLog2 - 7;
        int offset = x - (128 << oct);
        int sub = (offset >>> (oct + 3)) + 1;
        return 8 + (oct << 4) + sub;
    }

    /**
     * Liefert die Blockgröße einer Größenklasse in Bytes.
     *
     * @param classIndex Klassenindex in {@code [0, SIZE_CLASS_COUNT - 1]}
     * @return Blockgröße in Bytes
     */
    public static int classSize(int classIndex) {
        return CLASS_SIZES[classIndex];
    }

    /**
     * Alloziert einen Off-Heap-Puffer für mindestens {@code requestedBytes} Bytes.
     *
     * @param requestedBytes gewünschte Nutzgröße in {@code [1, MAX_ALLOCATION_BYTES]}
     * @return primitives Allokations-Handle
     * @throws IllegalArgumentException bei ungültiger Größe
     * @throws IllegalStateException    wenn der Allocator geschlossen ist oder ein Fremd-Thread auf
     *                                  einen {@link Mode#CONFINED}-Allocator zugreift
     */
    public long alloc(int requestedBytes) {
        int classIndex = sizeClassFor(requestedBytes);
        if (lock != null) {
            lock.lock();
            try {
                return allocInternal(requestedBytes, classIndex);
            } finally {
                lock.unlock();
            }
        }
        checkConfinedAccess();
        return allocInternal(requestedBytes, classIndex);
    }

    /**
     * Gibt ein zuvor per {@link #alloc(int)} erhaltenes Handle wieder frei.
     *
     * @param handle Allokations-Handle
     * @throws IllegalArgumentException bei ungültigem, veraltetem oder bereits freigegebenem Handle
     * @throws IllegalStateException    wenn der Allocator geschlossen ist oder ein Fremd-Thread auf
     *                                  einen {@link Mode#CONFINED}-Allocator zugreift
     */
    public void free(long handle) {
        if (handle == INVALID_HANDLE) {
            throw new IllegalArgumentException("Invalid handle: 0");
        }
        if (lock != null) {
            lock.lock();
            try {
                freeInternal(handle);
            } finally {
                lock.unlock();
            }
            return;
        }
        checkConfinedAccess();
        freeInternal(handle);
    }

    /**
     * Liefert den zugrundeliegenden direkten {@link ByteBuffer} für dieses Handle (zur Null-Allokations-Nutzung
     * zusammen mit {@link #byteOffset(long)}).
     *
     * @param handle gültiges Allokations-Handle
     * @return zugrundeliegender direkter {@link ByteBuffer} in nativer Byte-Order
     */
    public ByteBuffer slabBuffer(long handle) {
        if (lock != null) {
            lock.lock();
            try {
                return resolveBuffer(handle);
            } finally {
                lock.unlock();
            }
        }
        checkConfinedAccess();
        return resolveBuffer(handle);
    }

    /**
     * Liefert den Byte-Offset dieser Allokation innerhalb von {@link #slabBuffer(long)}.
     *
     * @param handle gültiges Allokations-Handle
     * @return Byte-Offset (mindestens 8-Byte-aligniert, ab 1 KiB mindestens 64-Byte-aligniert)
     */
    public int byteOffset(long handle) {
        if (lock != null) {
            lock.lock();
            try {
                return resolveOffset(handle);
            } finally {
                lock.unlock();
            }
        }
        checkConfinedAccess();
        return resolveOffset(handle);
    }

    /**
     * Liefert die ursprünglich angeforderte Nutzgröße in Bytes.
     *
     * @param handle gültiges Allokations-Handle
     * @return angeforderte Größe
     */
    public int requestedSize(long handle) {
        if (lock != null) {
            lock.lock();
            try {
                return resolveRequestedSize(handle);
            } finally {
                lock.unlock();
            }
        }
        checkConfinedAccess();
        return resolveRequestedSize(handle);
    }

    /**
     * Liefert die tatsächliche Klassen-Blockgröße dieses Handles in Bytes.
     *
     * @param handle gültiges Allokations-Handle
     * @return Blockkapazität in Bytes
     */
    public int blockCapacity(long handle) {
        if (lock != null) {
            lock.lock();
            try {
                validateHandle(handle);
                return CLASS_SIZES[unpackClass(handle)];
            } finally {
                lock.unlock();
            }
        }
        checkConfinedAccess();
        validateHandle(handle);
        return CLASS_SIZES[unpackClass(handle)];
    }

    /**
     * Erzeugt einen direkten {@link ByteBuffer}-Slice exakt über die angeforderte Nutzlänge des Handles.
     *
     * @param handle gültiges Allokations-Handle
     * @return Slice der Länge {@link #requestedSize(long)}
     */
    public ByteBuffer slice(long handle) {
        if (lock != null) {
            lock.lock();
            try {
                return sliceInternal(handle);
            } finally {
                lock.unlock();
            }
        }
        checkConfinedAccess();
        return sliceInternal(handle);
    }

    /**
     * Summe aller aktuell aktiv angeforderten Nutzbytes.
     *
     * @return aktive Nutzbytes
     */
    public long liveRequestedBytes() {
        if (lock != null) {
            lock.lock();
            try {
                return liveRequestedBytes;
            } finally {
                lock.unlock();
            }
        }
        return liveRequestedBytes;
    }

    /**
     * Summe der belegten Klassen-Blockgrößen aller aktiven Allokationen.
     *
     * @return belegte Blockbytes
     */
    public long liveAllocatedBytes() {
        if (lock != null) {
            lock.lock();
            try {
                return liveAllocatedBytes;
            } finally {
                lock.unlock();
            }
        }
        return liveAllocatedBytes;
    }

    /**
     * Aktuell insgesamt vom OS/DirectBuffer-Pool reservierte Off-Heap-Bytes.
     *
     * @return reservierte Bytes
     */
    public long reservedBytes() {
        if (lock != null) {
            lock.lock();
            try {
                return reservedBytes;
            } finally {
                lock.unlock();
            }
        }
        return reservedBytes;
    }

    /**
     * Relativer interner Klassen-Verschnitt {@code (liveAllocatedBytes - liveRequestedBytes) / liveRequestedBytes}.
     *
     * @return interner Overhead-Anteil (&gt;= 0)
     */
    public double internalOverheadRatio() {
        if (lock != null) {
            lock.lock();
            try {
                return computeOverhead(liveAllocatedBytes, liveRequestedBytes);
            } finally {
                lock.unlock();
            }
        }
        return computeOverhead(liveAllocatedBytes, liveRequestedBytes);
    }

    /**
     * Relativer Gesamt-Speicher-Overhead {@code (reservedBytes - liveRequestedBytes) / liveRequestedBytes}.
     *
     * @return Gesamt-Overhead-Anteil (&gt;= 0)
     */
    public double totalOverheadRatio() {
        if (lock != null) {
            lock.lock();
            try {
                return computeOverhead(reservedBytes, liveRequestedBytes);
            } finally {
                lock.unlock();
            }
        }
        return computeOverhead(reservedBytes, liveRequestedBytes);
    }

    /**
     * Höchststand der gleichzeitig aktiv angeforderten Nutzbytes über die Lebensdauer (bis {@link #close()}).
     *
     * @return maximal gleichzeitig belegte Nutzbytes
     */
    public long peakLiveRequestedBytes() {
        if (lock != null) {
            lock.lock();
            try {
                return peakLiveRequestedBytes;
            } finally {
                lock.unlock();
            }
        }
        return peakLiveRequestedBytes;
    }

    /**
     * Relativer Speicher-Overhead bezogen auf den Höchststand der angeforderten Nutzbytes
     * {@code (reservedBytes - peakLiveRequestedBytes) / peakLiveRequestedBytes}.
     *
     * @return Spitzen-Overhead-Anteil (&gt;= 0)
     */
    public double peakOverheadRatio() {
        if (lock != null) {
            lock.lock();
            try {
                return computeOverhead(reservedBytes, peakLiveRequestedBytes);
            } finally {
                lock.unlock();
            }
        }
        return computeOverhead(reservedBytes, peakLiveRequestedBytes);
    }

    /**
     * Anzahl aktuell aktiver Allokationen.
     *
     * @return aktive Allokationen
     */
    public long liveAllocationCount() {
        if (lock != null) {
            lock.lock();
            try {
                return liveAllocationCount;
            } finally {
                lock.unlock();
            }
        }
        return liveAllocationCount;
    }

    /**
     * Anzahl aktuell aktiver Multi-Slot-Slabs ({@code <= 64 KiB}).
     *
     * @return aktive Slabs
     */
    public int activeSlabCount() {
        if (lock != null) {
            lock.lock();
            try {
                return activeSlabCount;
            } finally {
                lock.unlock();
            }
        }
        return activeSlabCount;
    }

    /**
     * Gesamtzahl bisher durchgeführter {@link #alloc(int)}-Aufrufe.
     *
     * @return Allokationszähler
     */
    public long totalAllocations() {
        if (lock != null) {
            lock.lock();
            try {
                return totalAllocations;
            } finally {
                lock.unlock();
            }
        }
        return totalAllocations;
    }

    /**
     * Gesamtzahl bisher durchgeführter {@link #free(long)}-Aufrufe.
     *
     * @return Freigabezähler
     */
    public long totalFrees() {
        if (lock != null) {
            lock.lock();
            try {
                return totalFrees;
            } finally {
                lock.unlock();
            }
        }
        return totalFrees;
    }

    /**
     * Gibt alle vollständig leeren Chunks im Warm-Cache sofort frei.
     *
     * @return Anzahl freigegebener Bytes
     */
    public long trimEmptySlabs() {
        if (lock != null) {
            lock.lock();
            try {
                return trimEmptyChunksInternal();
            } finally {
                lock.unlock();
            }
        }
        checkConfinedAccess();
        return trimEmptyChunksInternal();
    }

    /**
     * Schließt den Allocator und verwirft alle internen Chunk- und Slab-Referenzen.
     */
    @Override
    public void close() {
        if (lock != null) {
            lock.lock();
            try {
                closeInternal();
            } finally {
                lock.unlock();
            }
            return;
        }
        closeInternal();
    }

    private long allocInternal(int requestedBytes, int classIndex) {
        ensureOpen();
        int blockSize = CLASS_SIZES[classIndex];
        if (classIndex <= LAST_SLAB_CLASS) {
            Slab slab = partialHeads[classIndex];
            if (slab == null) {
                slab = allocateSlab(classIndex, blockSize);
                linkPartialSlab(slab);
            }
            int slot = slab.freeSlots[--slab.freeTop];
            slab.allocatedMask |= (1L << slot);
            slab.requestedSizes[slot] = requestedBytes;
            if (slab.freeTop == 0) {
                unlinkPartialSlab(slab);
            }
            liveRequestedBytes += requestedBytes;
            if (liveRequestedBytes > peakLiveRequestedBytes) {
                peakLiveRequestedBytes = liveRequestedBytes;
            }
            liveAllocatedBytes += blockSize;
            liveAllocationCount++;
            totalAllocations++;
            return packHandle(slab.generation, classIndex, slab.slabId, slot);
        }

        int neededPages = blockSize >>> PAGE_SHIFT;
        long packedRun = allocatePages(neededPages);
        int chunkId = (int) (packedRun >>> 16);
        int pageIdx = (int) (packedRun & 0xFFFF);
        Chunk chunk = chunks[chunkId];
        int gen = chunk.nextGen;
        chunk.nextGen = gen >= MAX_GEN ? 1 : gen + 1;
        chunk.pageGen[pageIdx] = gen;
        chunk.allocRequested[pageIdx] = requestedBytes;
        chunk.allocClass[pageIdx] = (short) classIndex;

        liveRequestedBytes += requestedBytes;
        if (liveRequestedBytes > peakLiveRequestedBytes) {
            peakLiveRequestedBytes = liveRequestedBytes;
        }
        liveAllocatedBytes += blockSize;
        liveAllocationCount++;
        totalAllocations++;
        return packHandle(gen, classIndex, chunkId, pageIdx);
    }

    private void freeInternal(long handle) {
        ensureOpen();
        int generation = unpackGeneration(handle);
        int classIndex = unpackClass(handle);
        int id = unpackId(handle);
        int slotOrPage = unpackSlotOrPage(handle);
        if (generation == 0 || classIndex >= SIZE_CLASS_COUNT) {
            throw new IllegalArgumentException("Invalid handle: " + handle);
        }

        if (classIndex <= LAST_SLAB_CLASS) {
            if (id >= slabCount) {
                throw new IllegalArgumentException("Unknown slab handle: " + handle);
            }
            Slab slab = slabs[id];
            if (slab == null || !slab.active || slab.generation != generation
                    || slab.classIndex != classIndex || slotOrPage >= slab.slotCount) {
                throw new IllegalArgumentException("Stale or invalid slab handle: " + handle);
            }
            long bit = 1L << slotOrPage;
            if ((slab.allocatedMask & bit) == 0L) {
                throw new IllegalArgumentException("Double free on slab handle: " + handle);
            }
            slab.allocatedMask &= ~bit;
            int req = slab.requestedSizes[slotOrPage];
            boolean wasFull = slab.freeTop == 0;
            slab.freeSlots[slab.freeTop++] = slotOrPage;

            liveRequestedBytes -= req;
            liveAllocatedBytes -= slab.blockSize;
            liveAllocationCount--;
            totalFrees++;

            if (slab.freeTop == slab.slotCount) {
                if (!wasFull) {
                    unlinkPartialSlab(slab);
                }
                releaseSlab(slab);
            } else if (wasFull) {
                linkPartialSlab(slab);
            }
            return;
        }

        if (id >= chunkCount) {
            throw new IllegalArgumentException("Unknown large handle: " + handle);
        }
        Chunk chunk = chunks[id];
        if (chunk == null || !chunk.active || slotOrPage >= PAGES_PER_CHUNK
                || chunk.pageGen[slotOrPage] != generation
                || (chunk.allocClass[slotOrPage] & 0xFFFF) != classIndex
                || chunk.state[slotOrPage] >= 0) {
            throw new IllegalArgumentException("Stale or double-freed large handle: " + handle);
        }
        int pages = -chunk.state[slotOrPage];
        int req = chunk.allocRequested[slotOrPage];
        chunk.pageGen[slotOrPage] = 0;

        liveRequestedBytes -= req;
        liveAllocatedBytes -= CLASS_SIZES[classIndex];
        liveAllocationCount--;
        totalFrees++;

        freePages(chunk, slotOrPage, pages);
    }

    private ByteBuffer resolveBuffer(long handle) {
        ensureOpen();
        validateHandle(handle);
        int classIndex = unpackClass(handle);
        int id = unpackId(handle);
        return classIndex <= LAST_SLAB_CLASS ? slabs[id].chunk.buffer : chunks[id].buffer;
    }

    private int resolveOffset(long handle) {
        ensureOpen();
        validateHandle(handle);
        int classIndex = unpackClass(handle);
        int id = unpackId(handle);
        int slotOrPage = unpackSlotOrPage(handle);
        if (classIndex <= LAST_SLAB_CLASS) {
            Slab slab = slabs[id];
            return slab.chunkOffset + slotOrPage * slab.blockSize;
        }
        return slotOrPage << PAGE_SHIFT;
    }

    private int resolveRequestedSize(long handle) {
        ensureOpen();
        validateHandle(handle);
        int classIndex = unpackClass(handle);
        int id = unpackId(handle);
        int slotOrPage = unpackSlotOrPage(handle);
        return classIndex <= LAST_SLAB_CLASS
                ? slabs[id].requestedSizes[slotOrPage]
                : chunks[id].allocRequested[slotOrPage];
    }

    private ByteBuffer sliceInternal(long handle) {
        ensureOpen();
        validateHandle(handle);
        int classIndex = unpackClass(handle);
        int id = unpackId(handle);
        int slotOrPage = unpackSlotOrPage(handle);
        if (classIndex <= LAST_SLAB_CLASS) {
            Slab slab = slabs[id];
            int offset = slab.chunkOffset + slotOrPage * slab.blockSize;
            return slab.chunk.buffer.slice(offset, slab.requestedSizes[slotOrPage])
                    .order(ByteOrder.nativeOrder());
        }
        Chunk chunk = chunks[id];
        return chunk.buffer.slice(slotOrPage << PAGE_SHIFT, chunk.allocRequested[slotOrPage])
                .order(ByteOrder.nativeOrder());
    }

    private void validateHandle(long handle) {
        if (handle == INVALID_HANDLE) {
            throw new IllegalArgumentException("Invalid handle: 0");
        }
        int generation = unpackGeneration(handle);
        int classIndex = unpackClass(handle);
        int id = unpackId(handle);
        int slotOrPage = unpackSlotOrPage(handle);
        if (generation == 0 || classIndex >= SIZE_CLASS_COUNT) {
            throw new IllegalArgumentException("Invalid handle: " + handle);
        }
        if (classIndex <= LAST_SLAB_CLASS) {
            if (id >= slabCount) {
                throw new IllegalArgumentException("Unknown slab handle: " + handle);
            }
            Slab slab = slabs[id];
            if (slab == null || !slab.active || slab.generation != generation
                    || slab.classIndex != classIndex || slotOrPage >= slab.slotCount
                    || (slab.allocatedMask & (1L << slotOrPage)) == 0L) {
                throw new IllegalArgumentException("Invalid or freed slab handle: " + handle);
            }
            return;
        }
        if (id >= chunkCount) {
            throw new IllegalArgumentException("Unknown large handle: " + handle);
        }
        Chunk chunk = chunks[id];
        if (chunk == null || !chunk.active || slotOrPage >= PAGES_PER_CHUNK
                || chunk.pageGen[slotOrPage] != generation
                || (chunk.allocClass[slotOrPage] & 0xFFFF) != classIndex
                || chunk.state[slotOrPage] >= 0) {
            throw new IllegalArgumentException("Invalid or freed large handle: " + handle);
        }
    }

    private Slab allocateSlab(int classIndex, int blockSize) {
        int pages = pagesForSlabClass(blockSize);
        int slotCount = (pages << PAGE_SHIFT) / blockSize;
        long packedRun = allocatePages(pages);
        int chunkId = (int) (packedRun >>> 16);
        int startPage = (int) (packedRun & 0xFFFF);

        Slab slab;
        if (freeSlabTop > 0) {
            int id = freeSlabIds[--freeSlabTop];
            slab = slabs[id];
        } else {
            int id = slabCount++;
            if (id == slabs.length) {
                slabs = Arrays.copyOf(slabs, slabs.length << 1);
            }
            slab = new Slab(id);
            slabs[id] = slab;
        }

        slab.classIndex = classIndex;
        slab.blockSize = blockSize;
        slab.slotCount = slotCount;
        slab.chunkId = chunkId;
        slab.startPage = startPage;
        slab.pages = pages;
        slab.chunkOffset = startPage << PAGE_SHIFT;
        slab.chunk = chunks[chunkId];
        slab.allocatedMask = 0L;
        slab.prevPartial = null;
        slab.nextPartial = null;
        slab.active = true;
        for (int i = 0; i < slotCount; i++) {
            slab.freeSlots[i] = slotCount - 1 - i;
        }
        slab.freeTop = slotCount;
        activeSlabCount++;
        return slab;
    }

    private void releaseSlab(Slab slab) {
        slab.active = false;
        slab.generation = slab.generation >= MAX_GEN ? 1 : slab.generation + 1;
        int chunkId = slab.chunkId;
        int startPage = slab.startPage;
        int pages = slab.pages;
        slab.chunk = null;
        activeSlabCount--;

        if (freeSlabTop == freeSlabIds.length) {
            freeSlabIds = Arrays.copyOf(freeSlabIds, freeSlabIds.length << 1);
        }
        freeSlabIds[freeSlabTop++] = slab.slabId;

        freePages(chunks[chunkId], startPage, pages);
    }

    private void linkPartialSlab(Slab slab) {
        Slab head = partialHeads[slab.classIndex];
        slab.prevPartial = null;
        slab.nextPartial = head;
        if (head != null) {
            head.prevPartial = slab;
        }
        partialHeads[slab.classIndex] = slab;
    }

    private void unlinkPartialSlab(Slab slab) {
        Slab prev = slab.prevPartial;
        Slab next = slab.nextPartial;
        if (prev != null) {
            prev.nextPartial = next;
        } else if (partialHeads[slab.classIndex] == slab) {
            partialHeads[slab.classIndex] = next;
        }
        if (next != null) {
            next.prevPartial = prev;
        }
        slab.prevPartial = null;
        slab.nextPartial = null;
    }

    private long allocatePages(int neededPages) {
        int candidateNode = findFittingFreeRun(neededPages);
        if (candidateNode == -1) {
            Chunk newChunk = allocateChunk();
            linkFreeRun(newChunk, 0, PAGES_PER_CHUNK);
            candidateNode = (newChunk.chunkId << 12);
        }
        int chunkId = candidateNode >>> 12;
        int startPage = candidateNode & 0xFFF;
        Chunk chunk = chunks[chunkId];
        int runLen = chunk.state[startPage];
        unlinkFreeRun(chunk, startPage, runLen);

        boolean wasEmpty = chunk.freePages == PAGES_PER_CHUNK;
        chunk.freePages -= neededPages;
        if (wasEmpty) {
            emptyChunkCount--;
        }

        chunk.state[startPage] = -neededPages;
        chunk.state[startPage + neededPages - 1] = -neededPages;

        int remainder = runLen - neededPages;
        if (remainder > 0) {
            int remStart = startPage + neededPages;
            chunk.state[remStart] = remainder;
            chunk.state[remStart + remainder - 1] = remainder;
            linkFreeRun(chunk, remStart, remainder);
        }
        return ((long) chunkId << 16) | startPage;
    }

    private void freePages(Chunk chunk, int startPage, int pages) {
        int newStart = startPage;
        int newLen = pages;
        chunk.freePages += pages;

        if (newStart > 0 && chunk.state[newStart - 1] > 0) {
            int leftLen = chunk.state[newStart - 1];
            int leftStart = newStart - leftLen;
            unlinkFreeRun(chunk, leftStart, leftLen);
            newStart = leftStart;
            newLen += leftLen;
        }
        if (newStart + newLen < PAGES_PER_CHUNK && chunk.state[newStart + newLen] > 0) {
            int rightStart = newStart + newLen;
            int rightLen = chunk.state[rightStart];
            unlinkFreeRun(chunk, rightStart, rightLen);
            newLen += rightLen;
        }

        chunk.state[newStart] = newLen;
        chunk.state[newStart + newLen - 1] = newLen;

        if (newLen == PAGES_PER_CHUNK) {
            if (emptyChunkCount >= MAX_CACHED_EMPTY_CHUNKS) {
                destroyChunk(chunk);
                return;
            }
            emptyChunkCount++;
        }
        linkFreeRun(chunk, newStart, newLen);
    }

    private int findFittingFreeRun(int neededPages) {
        int exactOrFloorBin = binForPagesRoundDown(neededPages);
        int minGuaranteeBin = binForPagesRoundUp(neededPages);
        long highMask = freeBinMask & (~0L << minGuaranteeBin);
        if (highMask != 0L) {
            int bin = Long.numberOfTrailingZeros(highMask);
            return freeBinHeads[bin];
        }
        if (minGuaranteeBin > exactOrFloorBin && ((freeBinMask >>> exactOrFloorBin) & 1L) != 0L) {
            int node = freeBinHeads[exactOrFloorBin];
            while (node != -1) {
                Chunk chunk = chunks[node >>> 12];
                int page = node & 0xFFF;
                if (chunk.state[page] >= neededPages) {
                    return node;
                }
                node = chunk.nextInBin[page];
            }
        }
        return -1;
    }

    private void linkFreeRun(Chunk chunk, int startPage, int runLen) {
        int bin = binForPagesRoundDown(runLen);
        int node = (chunk.chunkId << 12) | startPage;
        int head = freeBinHeads[bin];
        chunk.prevInBin[startPage] = -1;
        chunk.nextInBin[startPage] = head;
        if (head != -1) {
            chunks[head >>> 12].prevInBin[head & 0xFFF] = node;
        }
        freeBinHeads[bin] = node;
        freeBinMask |= (1L << bin);
    }

    private void unlinkFreeRun(Chunk chunk, int startPage, int runLen) {
        int bin = binForPagesRoundDown(runLen);
        int prev = chunk.prevInBin[startPage];
        int next = chunk.nextInBin[startPage];
        if (prev != -1) {
            chunks[prev >>> 12].nextInBin[prev & 0xFFF] = next;
        } else {
            freeBinHeads[bin] = next;
            if (next == -1) {
                freeBinMask &= ~(1L << bin);
            }
        }
        if (next != -1) {
            chunks[next >>> 12].prevInBin[next & 0xFFF] = prev;
        }
        chunk.prevInBin[startPage] = -1;
        chunk.nextInBin[startPage] = -1;
    }

    private Chunk allocateChunk() {
        int chunkId;
        if (freeChunkTop > 0) {
            chunkId = freeChunkIds[--freeChunkTop];
        } else {
            chunkId = chunkCount++;
            if (chunkId == chunks.length) {
                chunks = Arrays.copyOf(chunks, chunks.length << 1);
            }
        }
        Chunk chunk = new Chunk(chunkId);
        chunks[chunkId] = chunk;
        reservedBytes += CHUNK_BYTES;
        activeChunkCount++;
        emptyChunkCount++;
        return chunk;
    }

    private void destroyChunk(Chunk chunk) {
        chunk.active = false;
        chunks[chunk.chunkId] = null;
        reservedBytes -= CHUNK_BYTES;
        activeChunkCount--;
        if (freeChunkTop == freeChunkIds.length) {
            freeChunkIds = Arrays.copyOf(freeChunkIds, freeChunkIds.length << 1);
        }
        freeChunkIds[freeChunkTop++] = chunk.chunkId;
    }

    private long trimEmptyChunksInternal() {
        ensureOpen();
        long trimmed = 0L;
        int fullBin = PAGE_BIN_COUNT - 1;
        int node = freeBinHeads[fullBin];
        while (node != -1) {
            Chunk chunk = chunks[node >>> 12];
            int next = chunk.nextInBin[node & 0xFFF];
            if (chunk.freePages == PAGES_PER_CHUNK) {
                unlinkFreeRun(chunk, 0, PAGES_PER_CHUNK);
                emptyChunkCount--;
                destroyChunk(chunk);
                trimmed += CHUNK_BYTES;
            }
            node = next;
        }
        return trimmed;
    }

    private void closeInternal() {
        if (closed) {
            return;
        }
        closed = true;
        Arrays.fill(partialHeads, null);
        Arrays.fill(freeBinHeads, -1);
        freeBinMask = 0L;
        for (int i = 0; i < slabCount; i++) {
            if (slabs[i] != null) {
                slabs[i].active = false;
                slabs[i].chunk = null;
                slabs[i] = null;
            }
        }
        for (int i = 0; i < chunkCount; i++) {
            if (chunks[i] != null) {
                chunks[i].active = false;
                chunks[i] = null;
            }
        }
        activeSlabCount = 0;
        activeChunkCount = 0;
        emptyChunkCount = 0;
        reservedBytes = 0L;
        liveRequestedBytes = 0L;
        peakLiveRequestedBytes = 0L;
        liveAllocatedBytes = 0L;
        liveAllocationCount = 0L;
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("NativeSlabAllocator is closed");
        }
    }

    private void checkConfinedAccess() {
        if (mode == Mode.CONFINED && Thread.currentThread() != ownerThread) {
            throw new IllegalStateException("Confined NativeSlabAllocator accessed from foreign thread");
        }
    }

    private static int pagesForSlabClass(int blockSize) {
        if (blockSize <= 512) {
            return 1;
        }
        if (blockSize <= 2048) {
            return 2;
        }
        if (blockSize <= 4096) {
            return 4;
        }
        if (blockSize <= 16_384) {
            return 8;
        }
        if (blockSize <= 32_768) {
            return 16;
        }
        return (blockSize * 2) >>> PAGE_SHIFT;
    }

    private static int binForPagesRoundDown(int pages) {
        if (pages <= 31) {
            return pages - 1;
        }
        if (pages >= PAGES_PER_CHUNK) {
            return PAGE_BIN_COUNT - 1;
        }
        int oct = (31 - Integer.numberOfLeadingZeros(pages)) - 5;
        int sub = (pages - (32 << oct)) >>> (oct + 3);
        return 31 + (oct << 2) + sub;
    }

    private static int binForPagesRoundUp(int neededPages) {
        if (neededPages <= 31) {
            return neededPages - 1;
        }
        if (neededPages >= PAGES_PER_CHUNK) {
            return PAGE_BIN_COUNT - 1;
        }
        int bin = binForPagesRoundDown(neededPages);
        int rel = bin - 31;
        int oct = rel >>> 2;
        int sub = rel & 3;
        int minPagesInBin = (32 << oct) + (sub << (oct + 3));
        return minPagesInBin >= neededPages ? bin : bin + 1;
    }

    private static int[] buildClassSizes() {
        int[] sizes = new int[SIZE_CLASS_COUNT];
        for (int c = 0; c <= 8; c++) {
            sizes[c] = MIN_ALLOCATION_BYTES + (c << 3);
        }
        for (int c = 9; c < SIZE_CLASS_COUNT; c++) {
            int rel = c - 9;
            int oct = rel >>> 4;
            int sub = (rel & 15) + 1;
            sizes[c] = (128 << oct) + sub * (8 << oct);
        }
        return sizes;
    }

    private static long packHandle(int generation, int classIndex, int id, int slotOrPage) {
        return (((long) generation) << GEN_SHIFT)
                | (((long) classIndex) << CLASS_SHIFT)
                | (((long) id) << ID_SHIFT)
                | (slotOrPage & SLOT_OR_PAGE_MASK);
    }

    private static int unpackGeneration(long handle) {
        return (int) (handle >>> GEN_SHIFT);
    }

    private static int unpackClass(long handle) {
        return (int) ((handle >>> CLASS_SHIFT) & CLASS_MASK);
    }

    private static int unpackId(long handle) {
        return (int) ((handle >>> ID_SHIFT) & ID_MASK);
    }

    private static int unpackSlotOrPage(long handle) {
        return (int) (handle & SLOT_OR_PAGE_MASK);
    }

    private static double computeOverhead(long total, long requested) {
        if (requested <= 0L) {
            return 0.0;
        }
        return Math.max(0.0, (total - requested) / (double) requested);
    }
}
