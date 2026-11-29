package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * GPU-Speicher-Suballokator mit TLSF-Blöcken ({@code #4625}).
 *
 * <p>Je Memory-Type werden {@link #DEFAULT_PAGE_SIZE 256-MiB}-Pages per {@code vkAllocateMemory} angelegt und mit
 * je einem {@link TlsfAllocator} unterteilt. Große Ressourcen (ab {@code dedicatedThreshold}, Standard halbe
 * Page-Größe) oder solche mit {@code prefersDedicatedAllocation} erhalten eine eigene Dedicated-Allocation. Vor jeder
 * neuen Geräteallokation wird das Heap-Budget über {@link DeviceMemory#budget(int)} ({@code VK_EXT_memory_budget})
 * geprüft; beim Überschreiten scheitert die Anfrage mit {@code VK_ERROR_OUT_OF_DEVICE_MEMORY}, statt den Treiber in
 * Paging zu treiben.</p>
 *
 * <p>Der schnelle Pfad {@link #allocateHandle}/{@link #free(long)} arbeitet mit gepackten {@code long}-Handles
 * ({@code type << 48 | page << 32 | block}) und ist im eingeschwungenen Zustand allokationsfrei. Die native
 * Anbindung erfolgt über die SPI {@link DeviceMemory}; mitgeliefert wird {@link SimulatedDeviceMemory}.</p>
 */
public final class VkMemoryAllocator {

    /** Standard-Page-Größe: 256 MiB. */
    public static final long DEFAULT_PAGE_SIZE = 256L << 20;
    /** Standard-Granularität der Suballokationen ({@code bufferImageGranularity}-konservativ). */
    public static final long DEFAULT_GRANULARITY = 256;

    /**
     * Budget eines Heaps laut {@code VkPhysicalDeviceMemoryBudgetPropertiesEXT}.
     *
     * @param budget Bytes, die der Prozess nutzen sollte
     * @param usage  aktuell genutzte Bytes
     */
    public record MemoryBudget(long budget, long usage) {

        /**
         * Noch verfügbare Bytes.
         *
         * @return {@code max(0, budget − usage)}
         */
        public long available() {
            return Math.max(0, budget - usage);
        }
    }

    /** SPI zum Gerätespeicher ({@code vkAllocateMemory}, {@code vkFreeMemory}, Budget-Abfrage). */
    public interface DeviceMemory {

        /**
         * Anzahl Memory-Types.
         *
         * @return Anzahl (≤ 32)
         */
        int memoryTypeCount();

        /**
         * Heap eines Memory-Types.
         *
         * @param memoryType Memory-Type
         * @return Heap-Index
         */
        int heapIndex(int memoryType);

        /**
         * Allokiert Gerätespeicher.
         *
         * @param memoryType Memory-Type
         * @param size       Bytes
         * @return Handle oder {@code -1} bei {@code VK_ERROR_OUT_OF_DEVICE_MEMORY}
         */
        long allocate(int memoryType, long size);

        /**
         * Gibt Gerätespeicher frei.
         *
         * @param memory Handle
         */
        void free(long memory);

        /**
         * Aktuelles Budget eines Heaps.
         *
         * @param heap Heap-Index
         * @return Budget
         */
        MemoryBudget budget(int heap);
    }

    /** Headless Gerätespeicher mit festen Heap-Größen; Budget = Heap-Größe − Fremdnutzung. */
    public static final class SimulatedDeviceMemory implements DeviceMemory {
        private final long[] heapSizes;
        private final int[] typeToHeap;
        private final long[] heapUsage;
        private final long[] externalUsage;
        private final Map<Long, long[]> allocations = new HashMap<>();
        private long nextHandle = 1;
        private int vkAllocateCalls;

        /**
         * Erzeugt den Speicher.
         *
         * @param heapSizes  Heap-Größen in Bytes
         * @param typeToHeap Heap je Memory-Type
         */
        public SimulatedDeviceMemory(long[] heapSizes, int[] typeToHeap) {
            this.heapSizes = heapSizes.clone();
            this.typeToHeap = typeToHeap.clone();
            this.heapUsage = new long[heapSizes.length];
            this.externalUsage = new long[heapSizes.length];
            for (int heap : typeToHeap) {
                if (heap < 0 || heap >= heapSizes.length) {
                    throw new IllegalArgumentException("Ungültiger Heap " + heap);
                }
            }
        }

        @Override
        public int memoryTypeCount() {
            return typeToHeap.length;
        }

        @Override
        public int heapIndex(int memoryType) {
            return typeToHeap[memoryType];
        }

        @Override
        public synchronized long allocate(int memoryType, long size) {
            int heap = typeToHeap[memoryType];
            if (heapUsage[heap] + externalUsage[heap] + size > heapSizes[heap]) {
                return -1;
            }
            heapUsage[heap] += size;
            vkAllocateCalls++;
            long handle = nextHandle++;
            allocations.put(handle, new long[] {heap, size});
            return handle;
        }

        @Override
        public synchronized void free(long memory) {
            long[] a = allocations.remove(memory);
            if (a == null) {
                throw new IllegalArgumentException("Unbekannter Gerätespeicher " + memory);
            }
            heapUsage[(int) a[0]] -= a[1];
        }

        @Override
        public synchronized MemoryBudget budget(int heap) {
            return new MemoryBudget(heapSizes[heap] - externalUsage[heap], heapUsage[heap]);
        }

        /**
         * Simuliert Speicherverbrauch anderer Prozesse (senkt das Budget).
         *
         * @param heap  Heap
         * @param bytes Fremdnutzung
         */
        public synchronized void setExternalUsage(int heap, long bytes) {
            externalUsage[heap] = bytes;
        }

        /**
         * Anzahl erfolgreicher {@code vkAllocateMemory}-Aufrufe.
         *
         * @return Anzahl
         */
        public synchronized int allocateCalls() {
            return vkAllocateCalls;
        }

        /**
         * Anzahl lebender Geräteallokationen.
         *
         * @return Anzahl
         */
        public synchronized int liveAllocations() {
            return allocations.size();
        }
    }

    /**
     * Ergebnis einer Allokation.
     *
     * @param handle       gepacktes Handle (für {@link #free(Allocation)})
     * @param memoryType   Memory-Type
     * @param deviceMemory {@code VkDeviceMemory}-Handle
     * @param offset       Offset in der Geräteallokation
     * @param size         reservierte Bytes
     * @param dedicated    eigene Dedicated-Allocation
     */
    public record Allocation(long handle, int memoryType, long deviceMemory, long offset, long size,
                             boolean dedicated) {
    }

    private static final class Page {
        final TlsfAllocator tlsf;
        final long memory;

        Page(TlsfAllocator tlsf, long memory) {
            this.tlsf = tlsf;
            this.memory = memory;
        }
    }

    private static final long DEDICATED_FLAG = Long.MIN_VALUE;

    private final DeviceMemory memory;
    private final long pageSize;
    private final long granularity;
    private final long dedicatedThreshold;
    private final List<List<Page>> pages = new ArrayList<>();
    private final Map<Long, Allocation> dedicated = new HashMap<>();
    private long nextDedicated = 1;

    /**
     * Erzeugt einen Allokator mit 256-MiB-Pages und Dedicated-Schwelle 128 MiB.
     *
     * @param memory Gerätespeicher-SPI
     */
    public VkMemoryAllocator(DeviceMemory memory) {
        this(memory, DEFAULT_PAGE_SIZE, DEFAULT_GRANULARITY, DEFAULT_PAGE_SIZE / 2);
    }

    /**
     * Erzeugt einen Allokator.
     *
     * @param memory             Gerätespeicher-SPI
     * @param pageSize           Page-Größe
     * @param granularity        Granularität (Zweierpotenz ≥ 16)
     * @param dedicatedThreshold Größe, ab der eine Dedicated-Allocation gewählt wird
     */
    public VkMemoryAllocator(DeviceMemory memory, long pageSize, long granularity, long dedicatedThreshold) {
        this.memory = Objects.requireNonNull(memory, "memory");
        if (memory.memoryTypeCount() < 1 || memory.memoryTypeCount() > 32) {
            throw new IllegalArgumentException("1..32 Memory-Types erwartet");
        }
        if (dedicatedThreshold <= 0 || dedicatedThreshold > pageSize) {
            throw new IllegalArgumentException("dedicatedThreshold muss in (0, pageSize] liegen");
        }
        if (granularity < 16 || Long.bitCount(granularity) != 1 || pageSize % granularity != 0) {
            throw new IllegalArgumentException("Granularität muss Zweierpotenz >= 16 und Teiler der Page sein");
        }
        this.pageSize = pageSize;
        this.granularity = granularity;
        this.dedicatedThreshold = dedicatedThreshold;
        for (int i = 0; i < memory.memoryTypeCount(); i++) {
            pages.add(new ArrayList<>());
        }
    }

    /**
     * Dedicated-Allocation-Heuristik.
     *
     * @param size              Ressourcengröße
     * @param prefersDedicated  {@code VkMemoryDedicatedRequirements::prefersDedicatedAllocation}
     * @return {@code true}, wenn eine eigene Geräteallokation gewählt wird
     */
    public boolean shouldUseDedicated(long size, boolean prefersDedicated) {
        return prefersDedicated || size >= dedicatedThreshold;
    }

    /**
     * Allokiert Speicher für eine Ressource (Suballokation oder Dedicated).
     *
     * @param memoryType       Memory-Type
     * @param size             Bytes
     * @param alignment        Ausrichtung (Zweierpotenz)
     * @param prefersDedicated Treiber-Hinweis auf Dedicated-Allocation
     * @return Allokation
     * @throws IllegalStateException bei überschrittenem Budget ({@code VK_ERROR_OUT_OF_DEVICE_MEMORY})
     */
    public Allocation allocate(int memoryType, long size, long alignment, boolean prefersDedicated) {
        if (shouldUseDedicated(size, prefersDedicated)) {
            long rounded = (size + granularity - 1) & -granularity;
            long mem = allocateDeviceMemory(memoryType, rounded);
            long handle = DEDICATED_FLAG | nextDedicated++;
            Allocation a = new Allocation(handle, memoryType, mem, 0, rounded, true);
            dedicated.put(handle, a);
            return a;
        }
        long handle = allocateHandle(memoryType, size, alignment);
        Page page = page(handle);
        int block = (int) handle;
        return new Allocation(handle, memoryType, page.memory, page.tlsf.offset(block), page.tlsf.size(block), false);
    }

    /**
     * Schneller, allokationsfreier Suballokationspfad.
     *
     * @param memoryType Memory-Type
     * @param size       Bytes (≤ Page-Größe)
     * @param alignment  Ausrichtung (Zweierpotenz)
     * @return gepacktes Handle
     * @throws IllegalStateException bei überschrittenem Budget
     */
    public long allocateHandle(int memoryType, long size, long alignment) {
        if (size <= 0 || size > pageSize) {
            throw new IllegalArgumentException("Größe außerhalb (0, pageSize]: " + size);
        }
        List<Page> list = pages.get(memoryType);
        for (int i = 0; i < list.size(); i++) {
            Page p = list.get(i);
            if (p != null && p.tlsf.freeBytes() >= size) {
                int block = p.tlsf.allocate(size, alignment);
                if (block >= 0) {
                    return pack(memoryType, i, block);
                }
            }
        }
        long mem = allocateDeviceMemory(memoryType, pageSize);
        Page page = new Page(new TlsfAllocator(pageSize, granularity), mem);
        int index = list.indexOf(null);
        if (index < 0) {
            index = list.size();
            list.add(page);
        } else {
            list.set(index, page);
        }
        int block = page.tlsf.allocate(size, alignment);
        if (block < 0) {
            throw new IllegalStateException("Ausrichtung " + alignment + " passt nicht in eine leere Page");
        }
        return pack(memoryType, index, block);
    }

    /**
     * Offset einer Suballokation in ihrer Page.
     *
     * @param handle Handle aus {@link #allocateHandle}
     * @return Offset
     */
    public long offsetOf(long handle) {
        return page(handle).tlsf.offset((int) handle);
    }

    /**
     * Gibt eine Suballokation frei.
     *
     * @param handle Handle aus {@link #allocateHandle}
     */
    public void free(long handle) {
        if (handle < 0) {
            Allocation a = dedicated.remove(handle);
            if (a == null) {
                throw new IllegalArgumentException("Unbekannte Dedicated-Allocation");
            }
            memory.free(a.deviceMemory());
            return;
        }
        page(handle).tlsf.free((int) handle);
    }

    /**
     * Gibt eine Allokation frei.
     *
     * @param allocation Allokation
     */
    public void free(Allocation allocation) {
        free(allocation.handle());
    }

    /**
     * Gibt leere Pages an das Gerät zurück.
     *
     * @return Anzahl freigegebener Pages
     */
    public int trim() {
        int released = 0;
        for (List<Page> list : pages) {
            for (int i = 0; i < list.size(); i++) {
                Page p = list.get(i);
                if (p != null && p.tlsf.liveAllocations() == 0) {
                    memory.free(p.memory);
                    list.set(i, null);
                    released++;
                }
            }
        }
        return released;
    }

    /**
     * Budget des Heaps eines Memory-Types.
     *
     * @param memoryType Memory-Type
     * @return Budget
     */
    public MemoryBudget budget(int memoryType) {
        return memory.budget(memory.heapIndex(memoryType));
    }

    /**
     * Anzahl angelegter Pages eines Memory-Types.
     *
     * @param memoryType Memory-Type
     * @return Anzahl
     */
    public int pageCount(int memoryType) {
        int n = 0;
        for (Page p : pages.get(memoryType)) {
            n += p == null ? 0 : 1;
        }
        return n;
    }

    /**
     * Anzahl lebender Dedicated-Allocations.
     *
     * @return Anzahl
     */
    public int dedicatedCount() {
        return dedicated.size();
    }

    /**
     * In Pages belegte Bytes eines Memory-Types.
     *
     * @param memoryType Memory-Type
     * @return Bytes
     */
    public long usedBytes(int memoryType) {
        long used = 0;
        for (Page p : pages.get(memoryType)) {
            used += p == null ? 0 : p.tlsf.usedBytes();
        }
        return used;
    }

    /**
     * Externe Fragmentierung eines Memory-Types: {@code 1 − Σ größter freier Block / Σ freie Bytes} über alle Pages.
     *
     * @param memoryType Memory-Type
     * @return Anteil {@code 0..1}
     */
    public double fragmentation(int memoryType) {
        long free = 0;
        long largest = 0;
        for (Page p : pages.get(memoryType)) {
            if (p != null) {
                free += p.tlsf.freeBytes();
                largest += p.tlsf.largestFreeBlock();
            }
        }
        return free == 0 ? 0.0 : 1.0 - (double) largest / free;
    }

    /**
     * Verschnitt eines Memory-Types innerhalb der belegten Spannen: {@code 1 − Σ belegte Bytes / Σ Spanne} über alle
     * Pages (Fragmentierungsmaß nach Masmano et al.; siehe {@link TlsfAllocator#spanWaste()}).
     *
     * @param memoryType Memory-Type
     * @return Anteil {@code 0..1}
     */
    public double spanWaste(int memoryType) {
        long used = 0;
        long span = 0;
        for (Page p : pages.get(memoryType)) {
            if (p != null) {
                used += p.tlsf.usedBytes();
                span += p.tlsf.spanBytes();
            }
        }
        return span == 0 ? 0.0 : 1.0 - (double) used / span;
    }

    /**
     * Gesamtverschnitt eines Memory-Types inkl. internem Verschnitt: {@code 1 − Σ angefragte Bytes / Σ Spanne}.
     *
     * @param memoryType Memory-Type
     * @return Anteil {@code 0..1}
     */
    public double totalWaste(int memoryType) {
        long requested = 0;
        long span = 0;
        for (Page p : pages.get(memoryType)) {
            if (p != null) {
                requested += p.tlsf.requestedBytes();
                span += p.tlsf.spanBytes();
            }
        }
        return span == 0 ? 0.0 : 1.0 - (double) requested / span;
    }

    /**
     * Page-Größe.
     *
     * @return Bytes
     */
    public long pageSize() {
        return pageSize;
    }

    private long allocateDeviceMemory(int memoryType, long size) {
        MemoryBudget budget = budget(memoryType);
        if (budget.usage() + size > budget.budget()) {
            throw new IllegalStateException("VK_ERROR_OUT_OF_DEVICE_MEMORY: Budget von Heap "
                    + memory.heapIndex(memoryType) + " überschritten (" + budget + ", angefragt " + size + ")");
        }
        long mem = memory.allocate(memoryType, size);
        if (mem < 0) {
            throw new IllegalStateException("VK_ERROR_OUT_OF_DEVICE_MEMORY: vkAllocateMemory(" + size + ")");
        }
        return mem;
    }

    private static long pack(int memoryType, int page, int block) {
        return ((long) memoryType << 48) | ((long) page << 32) | (block & 0xFFFFFFFFL);
    }

    private Page page(long handle) {
        if (handle < 0) {
            throw new IllegalArgumentException("Dedicated-Handle hat keine Page");
        }
        int type = (int) (handle >>> 48);
        int index = (int) ((handle >>> 32) & 0xFFFF);
        Page p = pages.get(type).get(index);
        if (p == null) {
            throw new IllegalArgumentException("Page bereits freigegeben");
        }
        return p;
    }
}
