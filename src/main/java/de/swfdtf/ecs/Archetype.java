package de.swfdtf.ecs;

import de.swfdtf.core.OffHeapBlockPool;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Archetype: eindeutige Komponenten-Kombination samt SoA-Chunk-Layout und Chunk-Liste ({@code #3423}).
 *
 * <p>Alle Chunks bis auf den letzten sind stets voll belegt (dichtes Packen per Swap-Remove mit der letzten
 * Entity des Archetypes); leere Chunks gehen sofort an den {@link OffHeapBlockPool} zurück. Heap-Float-Spalten
 * ({@link ComponentType#floatColumn()}) zählen zum 16-KiB-Budget der Chunk-Kapazität, belegen aber keinen
 * Off-Heap-Spaltenbereich.</p>
 *
 * <p>Archetype-Graph ({@code #3429}): Jeder Archetype hält je Komponenten-Bit eine direkte Add- und eine
 * Remove-Kante zum Ziel-Archetype. Die erste Transition über eine Kante löst das Ziel einmalig über die
 * Masken-Map der Welt auf und cached es beidseitig; jede weitere Transition über dieselbe Kante ist ein
 * Array-Zugriff ohne Hash-Lookup und ohne Allokation.</p>
 *
 * <p>Relationen ({@code #3450}): Neben der Komponenten-Maske gehört eine sortierte Menge von
 * {@code (RelationType, TargetEntity)}-Paaren ({@link RelationType#pair(long)}) zum Archetype-Schlüssel.</p>
 */
public final class Archetype {

    private static final long[] NO_PAIRS = new long[0];

    private final long mask;
    private final long[] pairs;
    private final List<ComponentType> types;
    private final ComponentType[] typeArray;
    private final Archetype[] addEdges = new Archetype[ComponentType.MAX_COMPONENT_TYPES];
    private final Archetype[] removeEdges = new Archetype[ComponentType.MAX_COMPONENT_TYPES];
    private final EcsWorld world;
    private final int[] columnOffsets = new int[ComponentType.MAX_COMPONENT_TYPES];
    private final int chunkCapacity;
    private final OffHeapBlockPool pool;
    private final List<ArchetypeChunk> chunks = new ArrayList<>();

    Archetype(long mask, List<ComponentType> sortedTypes, EcsWorld world) {
        this(mask, NO_PAIRS, sortedTypes, world);
    }

    Archetype(long mask, long[] sortedPairs, List<ComponentType> sortedTypes, EcsWorld world) {
        this.mask = mask;
        this.pairs = sortedPairs.length == 0 ? NO_PAIRS : sortedPairs.clone();
        this.types = List.copyOf(sortedTypes);
        this.typeArray = types.toArray(new ComponentType[0]);
        this.world = world;
        this.pool = world.chunkPool();
        Arrays.fill(columnOffsets, -1);
        this.chunkCapacity = computeLayout(types, columnOffsets);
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
        return chunks.size();
    }

    /**
     * Liefert einen Chunk.
     *
     * @param index Chunk-Index
     * @return Chunk
     */
    public ArchetypeChunk chunk(int index) {
        return chunks.get(index);
    }

    /**
     * Liefert die Anzahl der Entities dieses Archetypes.
     *
     * @return Entity-Anzahl
     */
    public int entityCount() {
        int n = chunks.size();
        return n == 0 ? 0 : (n - 1) * chunkCapacity + chunks.get(n - 1).size();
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
        int count = chunks.size();
        for (int c = 0; c < count; c++) {
            ArchetypeChunk chunk = chunks.get(c);
            if (c < count - 1) {
                gaps += chunkCapacity - chunk.size();
            }
            for (int row = 0; row < chunk.size(); row++) {
                if (!world.locatedAt(chunk.rawEntity(row), this, c * chunkCapacity + row)) {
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

    ComponentType[] typeArray() {
        return typeArray;
    }

    /**
     * Liefert die gecachte Add-Kante für ein Komponenten-Bit oder {@code null}, wenn noch nicht aufgelöst.
     *
     * @param typeId Komponenten-ID
     * @return Ziel-Archetype oder {@code null}
     */
    Archetype addEdge(int typeId) {
        return addEdges[typeId];
    }

    /**
     * Liefert die gecachte Remove-Kante für ein Komponenten-Bit oder {@code null}, wenn noch nicht aufgelöst.
     *
     * @param typeId Komponenten-ID
     * @return Ziel-Archetype oder {@code null}
     */
    Archetype removeEdge(int typeId) {
        return removeEdges[typeId];
    }

    /**
     * Verknüpft {@code this --add(typeId)--> target} und die Gegenkante {@code target --remove(typeId)--> this}.
     *
     * @param typeId Komponenten-ID
     * @param target Archetype mit zusätzlichem Bit
     */
    void linkAdd(int typeId, Archetype target) {
        addEdges[typeId] = target;
        target.removeEdges[typeId] = this;
    }

    int append(long handle) {
        int slot = appendUninitialized(handle);
        ArchetypeChunk last = chunks.get(chunks.size() - 1);
        int row = slot % chunkCapacity;
        for (int t = 0; t < typeArray.length; t++) {
            last.clearComponent(typeArray[t], row);
        }
        return slot;
    }

    /**
     * Hängt eine Zeile an, ohne die Komponentenspalten zu nullen (der Aufrufer beschreibt jede Spalte selbst).
     *
     * @param handle Entity-Handle
     * @return globale Zeile ({@code chunkIndex * chunkCapacity + row})
     */
    int appendUninitialized(long handle) {
        int count = chunks.size();
        ArchetypeChunk last = count == 0 ? null : chunks.get(count - 1);
        if (last == null || last.isFull()) {
            last = new ArchetypeChunk(this, pool.acquire());
            chunks.add(last);
            count++;
        }
        return (count - 1) * chunkCapacity + last.appendRow(handle);
    }

    /**
     * Entfernt die Zeile {@code slot} per Swap-Remove mit der letzten Entity.
     *
     * @param slot globale Zeile ({@code chunkIndex * chunkCapacity + row})
     * @return Handle der verschobenen Entity oder {@link EntityHandle#NULL}, wenn nichts verschoben wurde
     */
    long removeSwapBack(int slot) {
        int lastChunkIndex = chunks.size() - 1;
        ArchetypeChunk lastChunk = chunks.get(lastChunkIndex);
        int lastRow = lastChunk.size() - 1;
        int lastSlot = lastChunkIndex * chunkCapacity + lastRow;
        long moved = EntityHandle.NULL;
        if (slot != lastSlot) {
            ArchetypeChunk target = chunks.get(slot / chunkCapacity);
            int targetRow = slot % chunkCapacity;
            for (int t = 0; t < typeArray.length; t++) {
                lastChunk.copyComponent(typeArray[t], lastRow, target, targetRow);
            }
            moved = lastChunk.entity(lastRow);
            target.setEntity(targetRow, moved);
        }
        lastChunk.truncateLastRow();
        if (lastChunk.size() == 0) {
            chunks.remove(lastChunkIndex);
            pool.release(lastChunk.memory());
        }
        return moved;
    }

    ArchetypeChunk chunkOfSlot(int slot) {
        return chunks.get(slot / chunkCapacity);
    }

    void releaseAll() {
        for (ArchetypeChunk chunk : chunks) {
            pool.release(chunk.memory());
        }
        chunks.clear();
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
