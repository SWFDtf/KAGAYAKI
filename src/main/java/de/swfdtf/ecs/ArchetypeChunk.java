package de.swfdtf.ecs;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

/**
 * 16-KiB-alignierter Off-Heap-Chunk im Structure-of-Arrays-Layout ({@code #3423}).
 *
 * <p>Ein Chunk speichert bis zu {@link #capacity()} Entities eines {@link Archetype}s: zuerst eine Spalte mit
 * den 64-Bit-Handles, danach je Komponententyp eine zusammenhängende Spalte (16-Byte-aligniert). Für
 * allokationsfreie Hot-Loops liefert {@link #memory()} den nativen Puffer und {@link #columnOffset(ComponentType)}
 * den Spaltenanfang; Feldzugriffe erfolgen dann absolut, z. B.
 * {@code memory.getFloat(posColumn + row * 12 + 4)}.</p>
 *
 * <p>Komponenten mit {@link ComponentType#floatColumn()} liegen stattdessen in einer je Chunk einmalig angelegten
 * Heap-{@code float[]}-Spalte ({@link #floatColumn(ComponentType)}, Feld {@code f} der Zeile {@code r} an Index
 * {@code r * floatCount + f}). Schleifen über solche Spalten sind bounds-check-freundlich, werden von C2
 * vektorisiert und allokieren nichts (P0-Welle 9b: 1 Mio. Position/Velocity-Entities ≈ 0,5 ms statt ≈ 1,9 ms).</p>
 *
 * <p>Change-Detection ({@code #3431}): Jede Komponentenspalte trägt einen Versionsstempel
 * ({@link #columnVersion(ComponentType)}) mit dem globalen Change-Tick der Welt ({@link EcsWorld#changeTick()})
 * zum Zeitpunkt der letzten Schreiboperation. {@link #setFloat}/{@link #setInt}, strukturelle Änderungen (neue oder
 * verschobene Zeilen) und {@link #floatColumnForWrite(ComponentType)} stempeln automatisch; wer über
 * {@link #memory()} oder {@link #floatColumn(ComponentType)} direkt schreibt, ruft {@link #markChanged(ComponentType)}
 * auf. Ein {@code Changed<T>}-Filter vergleicht nur diesen Stempel und berührt keine Entity-Spalte.</p>
 *
 * <p>Shared-Components ({@code #3455}): Unveränderliche Gruppierungskomponenten liegen als Chunk-Metadaten am
 * besitzenden {@link Archetype} ({@link #sharedComponent(SharedComponentType)}, {@link #sharedComponentHash()}).</p>
 */
public final class ArchetypeChunk {

    /** Größe eines Chunks in Bytes (16 KiB). */
    public static final int CHUNK_BYTES = 16 * 1024;

    /** Alignment der Chunk-Basisadresse in Bytes. */
    public static final int CHUNK_ALIGNMENT = CHUNK_BYTES;

    /** Alignment jeder Spalte innerhalb des Chunks in Bytes. */
    public static final int COLUMN_ALIGNMENT = 16;

    private static final int SMALL_COPY_BYTES = 64;

    private final Archetype archetype;
    private final ByteBuffer memory;
    private final float[][] floatColumns = new float[ComponentType.MAX_COMPONENT_TYPES][];
    private final long[] columnVersions = new long[ComponentType.MAX_COMPONENT_TYPES];
    private int size;
    private long entityReads;

    ArchetypeChunk(Archetype archetype, ByteBuffer memory) {
        this.archetype = archetype;
        this.memory = memory;
        ComponentType[] types = archetype.typeArray();
        for (int i = 0; i < types.length; i++) {
            ComponentType type = types[i];
            if (type.floatColumn()) {
                floatColumns[type.id()] = new float[archetype.chunkCapacity() * type.floatCount()];
            }
        }
    }

    /**
     * Liefert den besitzenden Archetype.
     *
     * @return Archetype
     */
    public Archetype archetype() {
        return archetype;
    }

    /**
     * Liefert den nativen Off-Heap-Speicher des Chunks (native Byte-Order, absolute Zugriffe).
     *
     * @return Chunk-Speicher
     */
    public ByteBuffer memory() {
        return memory;
    }

    /**
     * Liefert die Anzahl belegter Zeilen.
     *
     * @return Zeilenanzahl
     */
    public int size() {
        return size;
    }

    /**
     * Liefert die maximale Zeilenanzahl.
     *
     * @return Kapazität
     */
    public int capacity() {
        return archetype.chunkCapacity();
    }

    /**
     * Prüft, ob der Chunk voll ist.
     *
     * @return {@code true}, wenn {@code size() == capacity()}
     */
    public boolean isFull() {
        return size == archetype.chunkCapacity();
    }

    /**
     * Prüft das 16-KiB-Alignment der nativen Basisadresse.
     *
     * @return {@code true}, wenn der Chunk auf {@link #CHUNK_ALIGNMENT} Bytes aligniert ist
     */
    public boolean isAligned() {
        return memory.alignmentOffset(0, CHUNK_ALIGNMENT) == 0;
    }

    /**
     * Liefert das Handle der Entity in Zeile {@code row}.
     *
     * @param row Zeile
     * @return Entity-Handle
     */
    public long entity(int row) {
        checkRow(row);
        entityReads++;
        return memory.getLong(row * Long.BYTES);
    }

    /**
     * Liefert den Byte-Offset der Spalte eines Komponententyps.
     *
     * @param type Komponententyp
     * @return Spaltenanfang in {@link #memory()}
     * @throws IllegalArgumentException wenn der Archetype den Typ nicht enthält
     */
    public int columnOffset(ComponentType type) {
        return archetype.columnOffset(type);
    }

    /**
     * Liefert den Wert einer Shared-Component-Metadate dieses Chunks ({@code #3455}).
     *
     * @param <T>  Werttyp
     * @param type Shared-Component-Typ
     * @return Wert oder {@code null}, wenn nicht gesetzt
     */
    public <T> T sharedComponent(SharedComponentType<T> type) {
        return archetype.sharedComponent(type);
    }

    /**
     * Liefert den deterministischen Hash aller Shared-Components dieses Chunks ({@code #3455}).
     *
     * @return Shared-Component-Hash ({@code 0} ohne Shared-Components)
     */
    public int sharedComponentHash() {
        return archetype.sharedComponentHash();
    }

    /**
     * Liefert die Heap-{@code float[]}-Spalte einer Float-Spalten-Komponente (Länge
     * {@code capacity() * type.floatCount()}; gültig sind die ersten {@code size() * type.floatCount()} Werte).
     * Das Array ist die Speicherung selbst — Schreibzugriffe wirken direkt.
     *
     * @param type Komponententyp mit {@link ComponentType#floatColumn()}
     * @return Spalte
     * @throws IllegalArgumentException wenn der Archetype den Typ nicht als Float-Spalte enthält
     */
    public float[] floatColumn(ComponentType type) {
        float[] column = floatColumns[type.id()];
        if (column == null) {
            throw new IllegalArgumentException("no heap float column for " + type.name());
        }
        return column;
    }

    /**
     * Liefert die Float-Spalte wie {@link #floatColumn(ComponentType)} und stempelt die Spalte vorab als geändert
     * ({@link #markChanged(ComponentType)}).
     *
     * @param type Komponententyp mit {@link ComponentType#floatColumn()}
     * @return Spalte
     * @throws IllegalArgumentException wenn der Archetype den Typ nicht als Float-Spalte enthält
     */
    public float[] floatColumnForWrite(ComponentType type) {
        float[] column = floatColumn(type);
        markChanged(type);
        return column;
    }

    /**
     * Liefert den Versionsstempel einer Komponentenspalte: den Change-Tick der letzten Schreiboperation
     * ({@code #3431}); {@code 0}, wenn nie geschrieben.
     *
     * @param type Komponententyp
     * @return Versionsstempel
     */
    public long columnVersion(ComponentType type) {
        return columnVersions[type.id()];
    }

    /**
     * Stempelt eine Komponentenspalte mit dem aktuellen Change-Tick der Welt ({@code #3431}).
     *
     * @param type Komponententyp
     * @throws IllegalArgumentException wenn der Archetype den Typ nicht enthält
     */
    public void markChanged(ComponentType type) {
        if (!archetype.contains(type)) {
            throw new IllegalArgumentException("archetype does not contain " + type.name());
        }
        columnVersions[type.id()] = archetype.world().changeTick();
    }

    /**
     * Liest ein {@code float}-Feld einer Komponente.
     *
     * @param type       Komponententyp
     * @param row        Zeile
     * @param floatIndex Index des Floats innerhalb der Komponente
     * @return Wert
     */
    public float getFloat(ComponentType type, int row, int floatIndex) {
        if (type.floatColumn()) {
            return floatColumn(type)[heapIndex(type, row, floatIndex)];
        }
        return memory.getFloat(fieldOffset(type, row, floatIndex * Float.BYTES, Float.BYTES));
    }

    /**
     * Schreibt ein {@code float}-Feld einer Komponente.
     *
     * @param type       Komponententyp
     * @param row        Zeile
     * @param floatIndex Index des Floats innerhalb der Komponente
     * @param value      Wert
     */
    public void setFloat(ComponentType type, int row, int floatIndex, float value) {
        if (type.floatColumn()) {
            floatColumn(type)[heapIndex(type, row, floatIndex)] = value;
        } else {
            memory.putFloat(fieldOffset(type, row, floatIndex * Float.BYTES, Float.BYTES), value);
        }
        EcsWorld world = archetype.world();
        columnVersions[type.id()] = world.changeTick();
        world.fireOnSetIfObserved(type, this, row);
    }

    /**
     * Liest ein {@code int}-Feld einer Komponente.
     *
     * @param type     Komponententyp
     * @param row      Zeile
     * @param intIndex Index des Ints innerhalb der Komponente
     * @return Wert
     */
    public int getInt(ComponentType type, int row, int intIndex) {
        if (type.floatColumn()) {
            return Float.floatToRawIntBits(getFloat(type, row, intIndex));
        }
        return memory.getInt(fieldOffset(type, row, intIndex * Integer.BYTES, Integer.BYTES));
    }

    /**
     * Schreibt ein {@code int}-Feld einer Komponente.
     *
     * @param type     Komponententyp
     * @param row      Zeile
     * @param intIndex Index des Ints innerhalb der Komponente
     * @param value    Wert
     */
    public void setInt(ComponentType type, int row, int intIndex, int value) {
        if (type.floatColumn()) {
            setFloat(type, row, intIndex, Float.intBitsToFloat(value));
            return;
        }
        memory.putInt(fieldOffset(type, row, intIndex * Integer.BYTES, Integer.BYTES), value);
        EcsWorld world = archetype.world();
        columnVersions[type.id()] = world.changeTick();
        world.fireOnSetIfObserved(type, this, row);
    }

    /**
     * Liest ein {@code long}-Feld einer Off-Heap-Komponente (z. B. ein Entity-Handle).
     *
     * @param type      Komponententyp (keine Heap-Float-Spalte)
     * @param row       Zeile
     * @param longIndex Index des Longs innerhalb der Komponente
     * @return Wert
     */
    public long getLong(ComponentType type, int row, int longIndex) {
        return memory.getLong(fieldOffset(type, row, longIndex * Long.BYTES, Long.BYTES));
    }

    /**
     * Schreibt ein {@code long}-Feld einer Off-Heap-Komponente (z. B. ein Entity-Handle).
     *
     * @param type      Komponententyp (keine Heap-Float-Spalte)
     * @param row       Zeile
     * @param longIndex Index des Longs innerhalb der Komponente
     * @param value     Wert
     */
    public void setLong(ComponentType type, int row, int longIndex, long value) {
        memory.putLong(fieldOffset(type, row, longIndex * Long.BYTES, Long.BYTES), value);
        EcsWorld world = archetype.world();
        columnVersions[type.id()] = world.changeTick();
        world.fireOnSetIfObserved(type, this, row);
    }

    float[] floatColumnUnchecked(int typeId) {
        return floatColumns[typeId];
    }

    void setColumnVersion(int typeId, long version) {
        columnVersions[typeId] = version;
    }

    void setSizeUnchecked(int newSize) {
        this.size = newSize;
    }

    void readHandlesBytes(int rows, byte[] dst, int dstOffset) {
        if (rows > 0) {
            memory.get(0, dst, dstOffset, rows * Long.BYTES);
        }
    }

    void writeHandlesBytes(int rows, byte[] src, int srcOffset) {
        if (rows > 0) {
            memory.put(0, src, srcOffset, rows * Long.BYTES);
        }
    }

    void readColumnBytes(ComponentType type, int rows, byte[] dst, int dstOffset) {
        if (rows <= 0) {
            return;
        }
        int bytes = rows * type.sizeBytes();
        if (type.floatColumn()) {
            ByteBuffer.wrap(dst, dstOffset, bytes)
                    .order(ByteOrder.nativeOrder())
                    .asFloatBuffer()
                    .put(floatColumns[type.id()], 0, rows * type.floatCount());
        } else {
            memory.get(archetype.columnOffset(type), dst, dstOffset, bytes);
        }
    }

    void writeColumnBytes(ComponentType type, int rows, byte[] src, int srcOffset) {
        if (rows <= 0) {
            return;
        }
        int bytes = rows * type.sizeBytes();
        if (type.floatColumn()) {
            ByteBuffer.wrap(src, srcOffset, bytes)
                    .order(ByteOrder.nativeOrder())
                    .asFloatBuffer()
                    .get(floatColumns[type.id()], 0, rows * type.floatCount());
        } else {
            memory.put(archetype.columnOffset(type), src, srcOffset, bytes);
        }
    }

    long rawEntity(int row) {
        return memory.getLong(row * Long.BYTES);
    }

    int appendRow(long handle) {
        int row = size++;
        memory.putLong(row * Long.BYTES, handle);
        return row;
    }

    void setEntity(int row, long handle) {
        memory.putLong(row * Long.BYTES, handle);
    }

    void truncateLastRow() {
        size--;
    }

    long entityReads() {
        return entityReads;
    }

    void copyComponent(ComponentType type, int fromRow, ArchetypeChunk target, int targetRow) {
        EcsWorld world = archetype.world();
        world.componentCopies++;
        target.columnVersions[type.id()] = world.changeTick();
        if (type.floatColumn()) {
            int floats = type.floatCount();
            float[] from = floatColumns[type.id()];
            float[] to = target.floatColumns[type.id()];
            int src = fromRow * floats;
            int dst = targetRow * floats;
            if (floats <= SMALL_COPY_BYTES / Float.BYTES) {
                for (int i = 0; i < floats; i++) {
                    to[dst + i] = from[src + i];
                }
            } else {
                System.arraycopy(from, src, to, dst, floats);
            }
            return;
        }
        int bytes = type.sizeBytes();
        int src = archetype.columnOffset(type) + fromRow * bytes;
        int dst = target.archetype.columnOffset(type) + targetRow * bytes;
        if (bytes <= SMALL_COPY_BYTES && (bytes & (Integer.BYTES - 1)) == 0) {
            // Kleine Komponenten: Int-Kopie statt Bulk-Put (spart dessen Prüf- und Aufrufkosten).
            for (int i = 0; i < bytes; i += Integer.BYTES) {
                target.memory.putInt(dst + i, memory.getInt(src + i));
            }
            return;
        }
        target.memory.put(dst, memory, src, bytes);
    }

    void clearComponent(ComponentType type, int row) {
        columnVersions[type.id()] = archetype.world().changeTick();
        if (type.floatColumn()) {
            int floats = type.floatCount();
            Arrays.fill(floatColumns[type.id()], row * floats, row * floats + floats, 0.0f);
            return;
        }
        int bytes = type.sizeBytes();
        int base = archetype.columnOffset(type) + row * bytes;
        int i = 0;
        for (; i + Integer.BYTES <= bytes; i += Integer.BYTES) {
            memory.putInt(base + i, 0);
        }
        for (; i < bytes; i++) {
            memory.put(base + i, (byte) 0);
        }
    }

    private int fieldOffset(ComponentType type, int row, int byteOffset, int width) {
        checkRow(row);
        if (byteOffset < 0 || byteOffset + width > type.sizeBytes()) {
            throw new IndexOutOfBoundsException("field outside component " + type.name());
        }
        return archetype.columnOffset(type) + row * type.sizeBytes() + byteOffset;
    }

    private int heapIndex(ComponentType type, int row, int floatIndex) {
        checkRow(row);
        if (floatIndex < 0 || floatIndex >= type.floatCount()) {
            throw new IndexOutOfBoundsException("field outside component " + type.name());
        }
        return row * type.floatCount() + floatIndex;
    }

    private void checkRow(int row) {
        if (row < 0 || row >= size) {
            throw new IndexOutOfBoundsException("row " + row + " outside [0, " + size + ")");
        }
    }
}
