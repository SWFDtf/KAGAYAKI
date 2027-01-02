package de.swfdtf.ecs;

import de.swfdtf.core.OffHeapBlockPool;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Archetype: eindeutige Komponenten-Kombination samt SoA-Chunk-Layout und Chunk-Liste ({@code #3423}).
 *
 * <p>Alle Chunks bis auf den letzten sind stets voll belegt (dichtes Packen per Swap-Remove mit der letzten
 * Entity des Archetypes); leere Chunks gehen sofort an den {@link OffHeapBlockPool} zurück. Heap-Float-Spalten
 * ({@link ComponentType#floatColumn()}) zählen zum 16-KiB-Budget der Chunk-Kapazität, belegen aber keinen
 * Off-Heap-Spaltenbereich.</p>
 *
 * <p>Archetype-Graph ({@code #3429}): Jeder Archetype hält je Komponenten-Bit eine direkte, vorberechnete Add- und
 * Remove-Kante ({@link ArchetypeEdge}) zum Ziel-Archetype. Die erste Transition über eine Kante löst das Ziel
 * einmalig über die Masken-Map der Welt auf und cached es beidseitig; jede weitere Transition über dieselbe Kante
 * ist ein direkter Array-Zugriff mit vorberechneten Spalten-Offsets ohne Hash-Lookup und ohne Allokation.</p>
 *
 * <p>Relationen ({@code #3450}) und Shared-Components ({@code #3455}): Neben der Komponenten-Maske gehören eine
 * sortierte Menge von {@code (RelationType, TargetEntity)}-Paaren ({@link RelationType#pair(long)}) sowie
 * unveränderliche Shared-Components (als Chunk-Metadaten für Instancing-Gruppierung) zum Archetype-Schlüssel.</p>
 */
public final class Archetype {

    static final int SLOT_CHUNK_SHIFT = 16;
    static final int SLOT_ROW_MASK = 0xFFFF;

    private static final long[] NO_PAIRS = new long[0];
    private static final SharedComponentType<?>[] NO_SHARED_TYPES = new SharedComponentType<?>[0];
    private static final Object[] NO_SHARED_VALUES = new Object[0];

    private final long mask;
    private final long[] pairs;
    private final SharedComponentType<?>[] sharedTypes;
    private final Object[] sharedValues;
    private final int sharedHash;
    private final List<ComponentType> types;
    private final ComponentType[] typeArray;
    private final ArchetypeEdge[] addEdges = new ArchetypeEdge[ComponentType.MAX_COMPONENT_TYPES];
    private final ArchetypeEdge[] removeEdges = new ArchetypeEdge[ComponentType.MAX_COMPONENT_TYPES];
    private final EcsWorld world;
    private final int[] columnOffsets = new int[ComponentType.MAX_COMPONENT_TYPES];
    private final int chunkCapacity;
    private final OffHeapBlockPool pool;
    private ArchetypeChunk[] chunks = new ArchetypeChunk[4];
    private int chunkCount;

    Archetype(long mask, List<ComponentType> sortedTypes, EcsWorld world) {
        this(mask, NO_PAIRS, NO_SHARED_TYPES, NO_SHARED_VALUES, sortedTypes, world);
    }

    Archetype(long mask, long[] sortedPairs, SharedComponentType<?>[] sortedSharedTypes, Object[] sortedSharedValues,
              List<ComponentType> sortedTypes, EcsWorld world) {
        this.mask = mask;
        this.pairs = sortedPairs.length == 0 ? NO_PAIRS : sortedPairs.clone();
        this.sharedTypes = sortedSharedTypes.length == 0 ? NO_SHARED_TYPES : sortedSharedTypes.clone();
        this.sharedValues = sortedSharedValues.length == 0 ? NO_SHARED_VALUES : sortedSharedValues.clone();
        this.sharedHash = computeSharedHash(this.sharedTypes, this.sharedValues);
        this.types = List.copyOf(sortedTypes);
        this.typeArray = types.toArray(new ComponentType[0]);
        this.world = world;
        this.pool = world.chunkPool();
        Arrays.fill(columnOffsets, -1);
        this.chunkCapacity = computeLayout(types, columnOffsets);
    }

    static int packSlot(int chunkIndex, int row) {
        return (chunkIndex << SLOT_CHUNK_SHIFT) | row;
    }

    static int slotChunk(int packedSlot) {
        return packedSlot >>> SLOT_CHUNK_SHIFT;
    }

    static int slotRow(int packedSlot) {
        return packedSlot & SLOT_ROW_MASK;
    }

    /**
     * Liefert die Komponenten-Bitmaske.
     *
     * @return Maske
     */
    public long mask() {
        return mask;
    }

    /**
     * Liefert die Anzahl der Relations-Paare dieses Archetypes ({@code #3450}).
     *
     * @return Paar-Anzahl
     */
    public int pairCount() {
        return pairs.length;
    }

    /**
     * Liefert ein Relations-Paar (aufsteigend sortiert, {@code #3450}).
     *
     * @param index Paar-Index
     * @return Paar-ID ({@link RelationType#pair(long)})
     */
    public long pair(int index) {
        return pairs[index];
    }

    /**
     * Prüft, ob der Archetype ein Relations-Paar enthält ({@code #3450}).
     *
     * @param pair Paar-ID ({@link RelationType#pair(long)})
     * @return {@code true}, wenn enthalten
     */
    public boolean hasPair(long pair) {
        return Arrays.binarySearch(pairs, pair) >= 0;
    }

    /**
     * Liefert die Anzahl der Shared-Components dieses Archetypes ({@code #3455}).
     *
     * @return Anzahl Shared-Components
     */
    public int sharedComponentCount() {
        return sharedTypes.length;
    }

    /**
     * Liefert den deterministischen Hash aller Shared-Components dieses Archetypes ({@code #3455}).
     *
     * @return Shared-Component-Hash ({@code 0} ohne Shared-Components)
     */
    public int sharedComponentHash() {
        return sharedHash;
    }

    /**
     * Prüft, ob der Archetype eine Shared-Component des angegebenen Typs besitzt ({@code #3455}).
     *
     * @param type Shared-Component-Typ
     * @return {@code true}, wenn gesetzt
     */
    public boolean hasSharedComponent(SharedComponentType<?> type) {
        return sharedIndexOf(type.id()) >= 0;
    }

    /**
     * Liefert den Wert einer Shared-Component ({@code #3455}).
     *
     * @param <T>  Werttyp
     * @param type Shared-Component-Typ
     * @return Wert oder {@code null}, wenn nicht gesetzt
     */
    public <T> T sharedComponent(SharedComponentType<T> type) {
        int idx = sharedIndexOf(type.id());
        return idx < 0 ? null : type.valueType().cast(sharedValues[idx]);
    }

    /**
     * Liefert alle Shared-Components dieses Archetypes als unveränderliche Map ({@code #3455}).
     *
     * @return Map von Typ zu unveränderlichem Wert
     */
    public Map<SharedComponentType<?>, Object> sharedComponents() {
        if (sharedTypes.length == 0) {
            return Map.of();
        }
        Map<SharedComponentType<?>, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < sharedTypes.length; i++) {
            map.put(sharedTypes[i], sharedValues[i]);
        }
        return Collections.unmodifiableMap(map);
    }

    /**
     * Liefert die enthaltenen Komponententypen (nach {@link ComponentType#id()} sortiert).
     *
     * @return unveränderliche Typliste
     */
    public List<ComponentType> types() {
        return types;
    }

    /**
     * Prüft, ob der Archetype einen Typ enthält.
     *
     * @param type Komponententyp
     * @return {@code true}, wenn enthalten
     */
    public boolean contains(ComponentType type) {
        return (mask & type.bit()) != 0;
    }

    /**
     * Liefert die Entity-Kapazität eines Chunks dieses Archetypes.
     *
     * @return Zeilen pro Chunk
     */
    public int chunkCapacity() {
        return chunkCapacity;
    }

    /**
     * Liefert die Anzahl der Chunks.
     *
     * @return Chunk-Anzahl
     */
    public int chunkCount() {
        return chunkCount;
    }

    /**
     * Liefert einen Chunk.
     *
     * @param index Chunk-Index
     * @return Chunk
     */
    public ArchetypeChunk chunk(int index) {
        if (index < 0 || index >= chunkCount) {
            throw new IndexOutOfBoundsException("chunk index " + index + " outside [0, " + chunkCount + ")");
        }
        return chunks[index];
    }

    /**
     * Liefert die Anzahl der Entities dieses Archetypes.
     *
     * @return Entity-Anzahl
     */
    public int entityCount() {
        int n = chunkCount;
        return n == 0 ? 0 : (n - 1) * chunkCapacity + chunks[n - 1].size();
    }

    /**
     * Liefert den Spaltenanfang eines Typs in jedem Chunk.
     *
     * @param type Komponententyp
     * @return Byte-Offset
     * @throws IllegalArgumentException wenn der Typ nicht enthalten ist oder in einer Heap-Float-Spalte liegt
     */
    public int columnOffset(ComponentType type) {
        int offset = columnOffsets[type.id()];
        if (offset < 0 || !contains(type)) {
            throw new IllegalArgumentException(type.floatColumn() && contains(type)
                    ? type.name() + " is stored in a heap float column" : "archetype does not contain " + type.name());
        }
        return offset;
    }

    /**
     * Zählt Lücken der Chunk-Belegung ({@code #3438}): freie Zeilen in allen Chunks außer dem letzten sowie belegte
     * Zeilen, deren Entity tot ist oder deren Eintrag in der Entity-Location-Tabelle nicht auf genau diese Zeile
     * zeigt. Durch Swap-and-Pop-Entfernung ist das Ergebnis stets {@code 0}; die Methode dient der Verifikation.
     *
     * @return Anzahl Lücken
     */
    public int gapCount() {
        int gaps = 0;
        int count = chunkCount;
        for (int c = 0; c < count; c++) {
            ArchetypeChunk chunk = chunks[c];
            if (c < count - 1) {
                gaps += chunkCapacity - chunk.size();
            }
            for (int row = 0; row < chunk.size(); row++) {
                if (!world.locatedAt(chunk.rawEntity(row), this, packSlot(c, row))) {
                    gaps++;
                }
            }
        }
        return gaps;
    }

    EcsWorld world() {
        return world;
    }

    long[] pairArray() {
        return pairs;
    }

    SharedComponentType<?>[] sharedTypeArray() {
        return sharedTypes;
    }

    Object[] sharedValueArray() {
        return sharedValues;
    }

    ComponentType[] typeArray() {
        return typeArray;
    }

    ArchetypeChunk[] chunkArray() {
        return chunks;
    }

    /**
     * Liefert die gecachte Add-Kante für ein Komponenten-Bit oder {@code null}, wenn noch nicht aufgelöst.
     *
     * @param typeId Komponenten-ID
     * @return Ziel-Archetype oder {@code null}
     */
    Archetype addEdge(int typeId) {
        ArchetypeEdge edge = addEdges[typeId];
        return edge == null ? null : edge.target;
    }

    /**
     * Liefert die gecachte Remove-Kante für ein Komponenten-Bit oder {@code null}, wenn noch nicht aufgelöst.
     *
     * @param typeId Komponenten-ID
     * @return Ziel-Archetype oder {@code null}
     */
    Archetype removeEdge(int typeId) {
        ArchetypeEdge edge = removeEdges[typeId];
        return edge == null ? null : edge.target;
    }

    ArchetypeEdge addEdgeInfo(int typeId) {
        return addEdges[typeId];
    }

    ArchetypeEdge removeEdgeInfo(int typeId) {
        return removeEdges[typeId];
    }

    /**
     * Verknüpft {@code this --add(type)--> target} und die Gegenkante {@code target --remove(type)--> this}
     * samt vorberechneten Kopier-Offsets ({@code #3429}).
     *
     * @param type   hinzugefügter Komponententyp
     * @param target Archetype mit zusätzlichem Bit
     * @return erzeugte Add-Kante
     */
    ArchetypeEdge linkAdd(ComponentType type, Archetype target) {
        int typeId = type.id();
        ArchetypeEdge add = new ArchetypeEdge(this, target, type);
        ArchetypeEdge remove = new ArchetypeEdge(target, this, null);
        addEdges[typeId] = add;
        target.removeEdges[typeId] = remove;
        return add;
    }

    int append(long handle) {
        int slot = appendUninitialized(handle);
        ArchetypeChunk last = chunks[chunkCount - 1];
        int row = slot & SLOT_ROW_MASK;
        for (int t = 0; t < typeArray.length; t++) {
            last.clearComponent(typeArray[t], row);
        }
        return slot;
    }

    /**
     * Hängt eine Zeile an, ohne die Komponentenspalten zu nullen (der Aufrufer beschreibt jede Spalte selbst).
     *
     * @param handle Entity-Handle
     * @return gepackte Zeile ({@code (chunkIndex << 16) | row})
     */
    int appendUninitialized(long handle) {
        int count = chunkCount;
        ArchetypeChunk last = count == 0 ? null : chunks[count - 1];
        if (last == null || last.isFull()) {
            last = new ArchetypeChunk(this, pool.acquire());
            if (count == chunks.length) {
                chunks = Arrays.copyOf(chunks, count * 2);
            }
            chunks[count++] = last;
            chunkCount = count;
        }
        return ((count - 1) << SLOT_CHUNK_SHIFT) | last.appendRow(handle);
    }

    /**
     * Reserviert einen frischen Chunk fester Zeilenanzahl für Bulk-Snapshot-Wiederherstellung ({@code #3452}).
     *
     * @param rows Zeilenanzahl ({@code 0..chunkCapacity})
     * @return neu angehängter Chunk
     */
    ArchetypeChunk appendChunkFromPool(int rows) {
        if (rows < 0 || rows > chunkCapacity) {
            throw new IllegalArgumentException("rows " + rows + " outside [0, " + chunkCapacity + "]");
        }
        ArchetypeChunk chunk = new ArchetypeChunk(this, pool.acquire());
        chunk.setSizeUnchecked(rows);
        if (chunkCount == chunks.length) {
            chunks = Arrays.copyOf(chunks, chunkCount * 2);
        }
        chunks[chunkCount++] = chunk;
        return chunk;
    }

    /**
     * Entfernt die Zeile {@code slot} per Swap-Remove mit der letzten Entity.
     *
     * @param slot gepackte Zeile ({@code (chunkIndex << 16) | row})
     * @return Handle der verschobenen Entity oder {@link EntityHandle#NULL}, wenn nichts verschoben wurde
     */
    long removeSwapBack(int slot) {
        int lastChunkIndex = chunkCount - 1;
        ArchetypeChunk lastChunk = chunks[lastChunkIndex];
        int lastRow = lastChunk.size() - 1;
        int lastSlot = (lastChunkIndex << SLOT_CHUNK_SHIFT) | lastRow;
        long moved = EntityHandle.NULL;
        if (slot != lastSlot) {
            ArchetypeChunk target = chunks[slot >>> SLOT_CHUNK_SHIFT];
            int targetRow = slot & SLOT_ROW_MASK;
            for (int t = 0; t < typeArray.length; t++) {
                lastChunk.copyComponent(typeArray[t], lastRow, target, targetRow);
            }
            moved = lastChunk.rawEntity(lastRow);
            target.setEntity(targetRow, moved);
        }
        lastChunk.truncateLastRow();
        if (lastChunk.size() == 0) {
            chunks[lastChunkIndex] = null;
            chunkCount = lastChunkIndex;
            pool.release(lastChunk.memory());
        }
        return moved;
    }

    ArchetypeChunk chunkOfSlot(int packedSlot) {
        return chunks[packedSlot >>> SLOT_CHUNK_SHIFT];
    }

    void releaseAll() {
        for (int i = 0; i < chunkCount; i++) {
            pool.release(chunks[i].memory());
            chunks[i] = null;
        }
        chunkCount = 0;
    }

    private int sharedIndexOf(int typeId) {
        int lo = 0;
        int hi = sharedTypes.length - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int midId = sharedTypes[mid].id();
            if (midId < typeId) {
                lo = mid + 1;
            } else if (midId > typeId) {
                hi = mid - 1;
            } else {
                return mid;
            }
        }
        return -1;
    }

    private static int computeSharedHash(SharedComponentType<?>[] types, Object[] values) {
        if (types.length == 0) {
            return 0;
        }
        int h = 1;
        for (int i = 0; i < types.length; i++) {
            h = 31 * h + types[i].id();
            h = 31 * h + values[i].hashCode();
        }
        return h;
    }

    private static int computeLayout(List<ComponentType> types, int[] offsets) {
        int perEntity = Long.BYTES;
        for (ComponentType type : types) {
            perEntity += type.sizeBytes();
        }
        int capacity = ArchetypeChunk.CHUNK_BYTES / perEntity;
        while (capacity > 0) {
            int offset = align(capacity * Long.BYTES);
            boolean fits = true;
            for (ComponentType type : types) {
                if (type.floatColumn()) {
                    continue;
                }
                offsets[type.id()] = offset;
                offset = align(offset + capacity * type.sizeBytes());
                if (offset > ArchetypeChunk.CHUNK_BYTES) {
                    fits = false;
                    break;
                }
            }
            if (fits) {
                return capacity;
            }
            capacity--;
        }
        throw new IllegalArgumentException("component set too large for a 16 KiB chunk");
    }

    private static int align(int value) {
        int mask = ArchetypeChunk.COLUMN_ALIGNMENT - 1;
        return (value + mask) & ~mask;
    }
}
