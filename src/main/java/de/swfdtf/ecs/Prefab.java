package de.swfdtf.ecs;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;

/**
 * Prefab-Template eines Entity-Subgraphen mit byteweisem Archetype-Klonen ({@code #3442}).
 *
 * <p>{@link #capture(EcsWorld, long[], ComponentType...)} kopiert die Komponentenzeilen der Template-Entities einmalig
 * in einen zusammenhängenden Direct-Buffer (Off-Heap-Spalten) bzw. {@code float[]} (Heap-Float-Spalten) und merkt
 * sich für jedes Handle-Feld (z. B. {@code Parent}), auf welche Template-Entity es zeigt. {@link #instantiate}
 * reserviert je Template-Entity eine Zeile im vorab aufgelösten Archetype, kopiert die Komponentenbytes per
 * Bulk-{@code ByteBuffer.put} (Java-21-Ersatz für das dort noch als Preview geführte {@code MemorySegment.copy})
 * und schreibt interne Handles auf die neuen Entities um (Entity-ID-Remapping). Handles auf Entities außerhalb des
 * Prefabs bleiben unverändert.</p>
 */
public final class Prefab {

    private final int count;
    private final long[] masks;
    private final ComponentType[][] types;
    private final int[][] byteOffsets;
    private final float[][][] floatRows;
    private final ByteBuffer template;
    /** Je Entity und Handle-Feld: Index der referenzierten Template-Entity oder {@code -1} (extern/kein Feld). */
    private final int[][] internalRefs;
    /** Je Entity und Handle-Feld: Typ-Index des Feldes in {@link #types} oder {@code -1}. */
    private final int[][] handleColumn;
    private EcsWorld cachedWorld;
    private Archetype[] cachedArchetypes;
    private int[][] cachedColumns;

    private Prefab(int count, long[] masks, ComponentType[][] types, int[][] byteOffsets, float[][][] floatRows,
                   ByteBuffer template, int[][] internalRefs, int[][] handleColumn) {
        this.count = count;
        this.masks = masks;
        this.types = types;
        this.byteOffsets = byteOffsets;
        this.floatRows = floatRows;
        this.template = template;
        this.internalRefs = internalRefs;
        this.handleColumn = handleColumn;
    }

    /**
     * Erfasst einen Entity-Subgraphen als Prefab.
     *
     * @param world        Quellwelt
     * @param entities     Template-Entities (Reihenfolge = Reihenfolge der Instanz-Handles)
     * @param handleFields Off-Heap-Komponenten mit genau einem 8-Byte-Entity-Handle (z. B. {@code Parent})
     * @return Prefab
     * @throws IllegalArgumentException bei toten Entities oder ungeeigneten Handle-Feldern
     */
    public static Prefab capture(EcsWorld world, long[] entities, ComponentType... handleFields) {
        for (ComponentType field : handleFields) {
            if (field.floatColumn() || field.sizeBytes() != Long.BYTES) {
                throw new IllegalArgumentException("handle field must be an 8-byte off-heap component: "
                        + field.name());
            }
        }
        int count = entities.length;
        Map<Long, Integer> local = new HashMap<>();
        for (int i = 0; i < count; i++) {
            if (!world.isAlive(entities[i])) {
                throw new IllegalArgumentException("prefab entity not alive: " + EntityHandle.format(entities[i]));
            }
            local.put(entities[i], i);
        }
        long[] masks = new long[count];
        ComponentType[][] types = new ComponentType[count][];
        int[][] byteOffsets = new int[count][];
        float[][][] floatRows = new float[count][][];
        int totalBytes = 0;
        for (int i = 0; i < count; i++) {
            masks[i] = world.archetypeMask(entities[i]);
            types[i] = world.archetype(masks[i]).typeArray();
            for (ComponentType type : types[i]) {
                if (!type.floatColumn()) {
                    totalBytes += type.sizeBytes();
                }
            }
        }
        ByteBuffer template = ByteBuffer.allocateDirect(Math.max(totalBytes, 1)).order(ByteOrder.nativeOrder());
        int[][] refs = new int[count][handleFields.length];
        int[][] handleColumn = new int[count][handleFields.length];
        int cursor = 0;
        for (int i = 0; i < count; i++) {
            ArchetypeChunk chunk = world.chunkOf(entities[i]);
            int row = world.rowOf(entities[i]);
            ComponentType[] ts = types[i];
            byteOffsets[i] = new int[ts.length];
            floatRows[i] = new float[ts.length][];
            for (int t = 0; t < ts.length; t++) {
                ComponentType type = ts[t];
                if (type.floatColumn()) {
                    float[] values = new float[type.floatCount()];
                    System.arraycopy(chunk.floatColumn(type), row * type.floatCount(), values, 0, values.length);
                    floatRows[i][t] = values;
                    byteOffsets[i][t] = -1;
                } else {
                    int bytes = type.sizeBytes();
                    template.put(cursor, chunk.memory(), chunk.columnOffset(type) + row * bytes, bytes);
                    byteOffsets[i][t] = cursor;
                    cursor += bytes;
                }
            }
            for (int f = 0; f < handleFields.length; f++) {
                refs[i][f] = -1;
                int t = indexOf(ts, handleFields[f]);
                handleColumn[i][f] = t;
                if (t >= 0) {
                    Integer target = local.get(template.getLong(byteOffsets[i][t]));
                    refs[i][f] = target == null ? -1 : target;
                }
            }
        }
        return new Prefab(count, masks, types, byteOffsets, floatRows, template, refs, handleColumn);
    }

    /**
     * Liefert die Anzahl Entities je Instanz.
     *
     * @return Entity-Anzahl
     */
    public int entityCount() {
        return count;
    }

    /**
     * Instanziiert das Prefab einmal.
     *
     * @param world Zielwelt (muss alle Komponententypen mit denselben IDs kennen, typischerweise die Quellwelt)
     * @return neue Handles in Template-Reihenfolge
     */
    public long[] instantiate(EcsWorld world) {
        long[] out = new long[count];
        instantiate(world, out, 0);
        return out;
    }

    /**
     * Instanziiert das Prefab einmal und schreibt die neuen Handles nach {@code out[offset ...]}.
     *
     * @param world  Zielwelt
     * @param out    Ziel für die neuen Handles
     * @param offset Startposition in {@code out}
     */
    public void instantiate(EcsWorld world, long[] out, int offset) {
        Archetype[] archetypes = archetypesFor(world);
        for (int i = 0; i < count; i++) {
            out[offset + i] = world.spawnUninitialized(archetypes[i]);
        }
        for (int i = 0; i < count; i++) {
            Archetype archetype = archetypes[i];
            int slot = world.slotUnchecked(out[offset + i]);
            ArchetypeChunk chunk = archetype.chunkOfSlot(slot);
            int row = Archetype.slotRow(slot);
            ByteBuffer memory = chunk.memory();
            ComponentType[] ts = types[i];
            int[] offsets = byteOffsets[i];
            int[] columns = cachedColumns[i];
            for (int t = 0; t < ts.length; t++) {
                ComponentType type = ts[t];
                if (offsets[t] < 0) {
                    float[] values = floatRows[i][t];
                    System.arraycopy(values, 0, chunk.floatColumn(type), row * values.length, values.length);
                } else {
                    int bytes = type.sizeBytes();
                    // Byteweise Bulk-Kopie der Template-Zeile in die Chunk-Spalte.
                    memory.put(columns[t] + row * bytes, template, offsets[t], bytes);
                }
                chunk.markChanged(type);
            }
            int[] refs = internalRefs[i];
            for (int f = 0; f < refs.length; f++) {
                if (refs[f] >= 0) {
                    memory.putLong(columns[handleColumn[i][f]] + row * Long.BYTES, out[offset + refs[f]]);
                }
            }
            world.fireOnAddForSpawned(archetype, out[offset + i], chunk, row);
        }
    }

    private Archetype[] archetypesFor(EcsWorld world) {
        if (cachedWorld != world) {
            Archetype[] resolved = new Archetype[count];
            int[][] columns = new int[count][];
            for (int i = 0; i < count; i++) {
                resolved[i] = world.archetype(masks[i]);
                columns[i] = new int[types[i].length];
                for (int t = 0; t < types[i].length; t++) {
                    columns[i][t] = types[i][t].floatColumn() ? -1 : resolved[i].columnOffset(types[i][t]);
                }
            }
            cachedArchetypes = resolved;
            cachedColumns = columns;
            cachedWorld = world;
        }
        return cachedArchetypes;
    }

    private static int indexOf(ComponentType[] types, ComponentType type) {
        for (int t = 0; t < types.length; t++) {
            if (types[t].id() == type.id()) {
                return t;
            }
        }
        return -1;
    }
}
