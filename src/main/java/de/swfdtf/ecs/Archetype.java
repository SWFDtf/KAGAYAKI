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
 */
public final class Archetype {

    private final long mask;
    private final List<ComponentType> types;
    private final int[] columnOffsets = new int[ComponentType.MAX_COMPONENT_TYPES];
    private final int chunkCapacity;
    private final OffHeapBlockPool pool;
    private final List<ArchetypeChunk> chunks = new ArrayList<>();

    Archetype(long mask, List<ComponentType> sortedTypes, OffHeapBlockPool pool) {
        this.mask = mask;
        this.types = List.copyOf(sortedTypes);
        this.pool = pool;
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

    int append(long handle) {
        ArchetypeChunk last = chunks.isEmpty() ? null : chunks.get(chunks.size() - 1);
        if (last == null || last.isFull()) {
            last = new ArchetypeChunk(this, pool.acquire());
            chunks.add(last);
        }
        int row = last.appendRow(handle);
        for (ComponentType type : types) {
            last.clearComponent(type, row);
        }
        return (chunks.size() - 1) * chunkCapacity + row;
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
            for (ComponentType type : types) {
                lastChunk.copyComponent(type, lastRow, target, targetRow);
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
