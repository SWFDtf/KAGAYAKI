package de.swfdtf.graphics;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Globaler Bindless-Descriptor-Heap mit Descriptor-Indexing ({@code #4623}).
 *
 * <p>Modelliert genau ein Descriptor-Set mit drei {@code UPDATE_AFTER_BIND | PARTIALLY_BOUND}-Array-Bindings
 * (Sampled-Images, Storage-Buffer, Sampler) mit je bis zu {@link #MAX_DESCRIPTORS} Einträgen. Das Set wird einmal
 * gebunden; neue Ressourcen werden per Update-after-bind in freie Slots geschrieben, ohne das Set neu zu binden.
 * Shader adressieren Ressourcen über 32-Bit-Handles im Push-Constant-Block:</p>
 * <pre>
 *  31..30  Descriptor-Typ   ({@link DescriptorType#ordinal()})
 *  29..20  Generation       (10 Bit, erkennt veraltete Handles nach Slot-Wiederverwendung)
 *  19..0   Slot-Index       (bis 1 048 575 ≥ {@link #MAX_DESCRIPTORS})
 * </pre>
 * <p>Freigaben werden mit der Frame-Nummer der letzten Nutzung vorgemerkt und erst nach
 * {@link #retireFrames(long)} — wenn die GPU diesen Frame abgeschlossen hat — in die Freiliste übernommen. Ein Slot
 * wird so nie überschrieben, solange ein Frame-in-Flight ihn noch liest. Die Buchführung ist allokationsfrei
 * (Freilisten als {@code int}-Stapel, Freigaben als Ringpuffer).</p>
 */
public final class BindlessDescriptorHeap {

    /** Maximale Einträge je Binding. */
    public static final int MAX_DESCRIPTORS = 500_000;
    /** Ungültiges Handle. */
    public static final int INVALID_HANDLE = -1;

    private static final int INDEX_BITS = 20;
    private static final int INDEX_MASK = (1 << INDEX_BITS) - 1;
    private static final int GENERATION_BITS = 10;
    private static final int GENERATION_MASK = (1 << GENERATION_BITS) - 1;
    private static final int TYPE_SHIFT = INDEX_BITS + GENERATION_BITS;

    /** Descriptor-Typ eines Bindings. */
    public enum DescriptorType {
        /** {@code VK_DESCRIPTOR_TYPE_SAMPLED_IMAGE} (Binding 0). */
        SAMPLED_IMAGE,
        /** {@code VK_DESCRIPTOR_TYPE_STORAGE_BUFFER} (Binding 1). */
        STORAGE_BUFFER,
        /** {@code VK_DESCRIPTOR_TYPE_SAMPLER} (Binding 2). */
        SAMPLER
    }

    /**
     * Binding-Beschreibung des globalen Set-Layouts.
     *
     * @param binding Binding-Nummer
     * @param type    Descriptor-Typ
     * @param count   Array-Größe
     * @param flags   {@code VkDescriptorBindingFlags}
     */
    public record Binding(int binding, DescriptorType type, int count, Set<String> flags) {
    }

    private final int capacity;
    private final Object[][] slots = new Object[DescriptorType.values().length][];
    private final int[][] generations = new int[DescriptorType.values().length][];
    private final int[][] freeStacks = new int[DescriptorType.values().length][];
    private final boolean[][] releasePending = new boolean[DescriptorType.values().length][];
    private final int[] freeTops = new int[DescriptorType.values().length];
    private final int[] highWater = new int[DescriptorType.values().length];
    private final int[] live = new int[DescriptorType.values().length];
    private int[] pendingHandles = new int[1024];
    private long[] pendingFrames = new long[1024];
    private int pendingHead;
    private int pendingSize;
    private long lastReleaseFrame = Long.MIN_VALUE;
    private long descriptorWrites;
    private int setBinds;

    /**
     * Erzeugt einen Heap.
     *
     * @param capacityPerType Einträge je Binding ({@code 1..}{@link #MAX_DESCRIPTORS})
     */
    public BindlessDescriptorHeap(int capacityPerType) {
        if (capacityPerType < 1 || capacityPerType > MAX_DESCRIPTORS) {
            throw new IllegalArgumentException("Kapazität 1.." + MAX_DESCRIPTORS + ": " + capacityPerType);
        }
        this.capacity = capacityPerType;
        for (int t = 0; t < slots.length; t++) {
            slots[t] = new Object[capacityPerType];
            generations[t] = new int[capacityPerType];
            freeStacks[t] = new int[capacityPerType];
            releasePending[t] = new boolean[capacityPerType];
        }
    }

    /**
     * Set-Layout des globalen Sets.
     *
     * @return Bindings 0..2
     */
    public List<Binding> layout() {
        Set<String> flags = Set.of("UPDATE_AFTER_BIND", "PARTIALLY_BOUND", "UPDATE_UNUSED_WHILE_PENDING");
        return List.of(new Binding(0, DescriptorType.SAMPLED_IMAGE, capacity, flags),
                new Binding(1, DescriptorType.STORAGE_BUFFER, capacity, flags),
                new Binding(2, DescriptorType.SAMPLER, capacity, flags));
    }

    /**
     * Vermerkt das (einmalige) Binden des globalen Sets ({@code vkCmdBindDescriptorSets}).
     */
    public void recordSetBind() {
        setBinds++;
    }

    /**
     * Anzahl der bisherigen Set-Bindungen.
     *
     * @return Anzahl
     */
    public int setBindCount() {
        return setBinds;
    }

    /**
     * Belegt einen Slot und schreibt den Descriptor (Update-after-bind).
     *
     * @param type     Descriptor-Typ
     * @param resource Ressource (Image-View, Buffer, Sampler)
     * @return 32-Bit-Handle
     * @throws IllegalStateException wenn das Binding voll ist
     */
    public int allocate(DescriptorType type, Object resource) {
        Objects.requireNonNull(resource, "resource");
        int t = type.ordinal();
        int index;
        if (freeTops[t] > 0) {
            index = freeStacks[t][--freeTops[t]];
        } else if (highWater[t] < capacity) {
            index = highWater[t]++;
        } else {
            throw new IllegalStateException("Binding " + type + " voll (" + capacity + ")");
        }
        slots[t][index] = resource;
        live[t]++;
        descriptorWrites++;
        return (t << TYPE_SHIFT) | (generations[t][index] << INDEX_BITS) | index;
    }

    /**
     * Überschreibt den Descriptor eines gültigen Handles.
     *
     * @param handle   Handle
     * @param resource neue Ressource
     */
    public void update(int handle, Object resource) {
        Objects.requireNonNull(resource, "resource");
        requireValid(handle);
        slots[handle >>> TYPE_SHIFT][handle & INDEX_MASK] = resource;
        descriptorWrites++;
    }

    /**
     * Löst ein Handle wie der Shader auf.
     *
     * @param handle Handle
     * @return Ressource
     * @throws IllegalStateException bei ungültigem oder veraltetem Handle
     */
    public Object resolve(int handle) {
        requireValid(handle);
        return slots[handle >>> TYPE_SHIFT][handle & INDEX_MASK];
    }

    /**
     * Prüft, ob ein Handle gültig (belegt und aktuelle Generation) ist.
     *
     * @param handle Handle
     * @return {@code true}, wenn gültig
     */
    public boolean isValid(int handle) {
        int t = handle >>> TYPE_SHIFT;
        int index = handle & INDEX_MASK;
        if (handle == INVALID_HANDLE || t >= slots.length || index >= capacity) {
            return false;
        }
        return slots[t][index] != null && generations[t][index] == generationOf(handle);
    }

    /**
     * Merkt ein Handle zur Freigabe vor; der Slot bleibt bis {@link #retireFrames(long)} belegt.
     *
     * @param handle          Handle
     * @param lastUsedInFrame Frame-Nummer der letzten GPU-Nutzung (monoton nicht fallend)
     * @throws IllegalStateException bei ungültigem oder bereits vorgemerktem Handle
     */
    public void release(int handle, long lastUsedInFrame) {
        requireValid(handle);
        if (lastUsedInFrame < lastReleaseFrame) {
            throw new IllegalArgumentException("Frame-Nummern der Freigaben müssen monoton sein");
        }
        int t = handle >>> TYPE_SHIFT;
        int index = handle & INDEX_MASK;
        if (releasePending[t][index]) {
            throw new IllegalStateException("Handle bereits zur Freigabe vorgemerkt");
        }
        releasePending[t][index] = true;
        lastReleaseFrame = lastUsedInFrame;
        if (pendingSize == pendingHandles.length) {
            growPending();
        }
        int tail = (pendingHead + pendingSize) % pendingHandles.length;
        pendingHandles[tail] = handle;
        pendingFrames[tail] = lastUsedInFrame;
        pendingSize++;
    }

    /**
     * Übernimmt alle Freigaben, deren Frame die GPU abgeschlossen hat, in die Freilisten.
     *
     * @param completedFrame zuletzt abgeschlossener Frame (z. B. Timeline-Wert)
     * @return Anzahl recycelter Slots
     */
    public int retireFrames(long completedFrame) {
        int recycled = 0;
        while (pendingSize > 0 && pendingFrames[pendingHead] <= completedFrame) {
            int handle = pendingHandles[pendingHead];
            pendingHead = (pendingHead + 1) % pendingHandles.length;
            pendingSize--;
            int t = handle >>> TYPE_SHIFT;
            int index = handle & INDEX_MASK;
            slots[t][index] = null;
            releasePending[t][index] = false;
            generations[t][index] = (generations[t][index] + 1) & GENERATION_MASK;
            freeStacks[t][freeTops[t]++] = index;
            live[t]--;
            recycled++;
        }
        return recycled;
    }

    /**
     * Anzahl belegter Slots (inkl. vorgemerkter Freigaben).
     *
     * @param type Descriptor-Typ
     * @return Anzahl
     */
    public int liveCount(DescriptorType type) {
        return live[type.ordinal()];
    }

    /**
     * Höchster je benutzter Slot + 1 (partiell gebundenes Array: alles darüber ist ungeschrieben).
     *
     * @param type Descriptor-Typ
     * @return High-Water-Mark
     */
    public int highWaterMark(DescriptorType type) {
        return highWater[type.ordinal()];
    }

    /**
     * Anzahl vorgemerkter, noch nicht recycelter Freigaben.
     *
     * @return Anzahl
     */
    public int pendingReleaseCount() {
        return pendingSize;
    }

    /**
     * Anzahl geschriebener Descriptoren ({@code vkUpdateDescriptorSets}-Einträge).
     *
     * @return Anzahl
     */
    public long descriptorWrites() {
        return descriptorWrites;
    }

    /**
     * Kapazität je Binding.
     *
     * @return Kapazität
     */
    public int capacity() {
        return capacity;
    }

    /**
     * Descriptor-Typ eines Handles.
     *
     * @param handle Handle
     * @return Typ
     */
    public static DescriptorType typeOf(int handle) {
        return DescriptorType.values()[handle >>> TYPE_SHIFT];
    }

    /**
     * Slot-Index eines Handles (der Shader indiziert damit das Binding-Array).
     *
     * @param handle Handle
     * @return Index
     */
    public static int indexOf(int handle) {
        return handle & INDEX_MASK;
    }

    /**
     * Generation eines Handles.
     *
     * @param handle Handle
     * @return Generation
     */
    public static int generationOf(int handle) {
        return (handle >>> INDEX_BITS) & GENERATION_MASK;
    }

    private void requireValid(int handle) {
        if (!isValid(handle)) {
            throw new IllegalStateException("Ungültiges oder veraltetes Descriptor-Handle 0x"
                    + Integer.toHexString(handle));
        }
    }

    private void growPending() {
        int n = pendingHandles.length;
        int[] handles = new int[n * 2];
        long[] frames = new long[n * 2];
        for (int i = 0; i < pendingSize; i++) {
            handles[i] = pendingHandles[(pendingHead + i) % n];
            frames[i] = pendingFrames[(pendingHead + i) % n];
        }
        pendingHandles = handles;
        pendingFrames = frames;
        pendingHead = 0;
    }

    @Override
    public String toString() {
        return "BindlessDescriptorHeap" + Arrays.toString(live) + " pending=" + pendingSize;
    }
}
