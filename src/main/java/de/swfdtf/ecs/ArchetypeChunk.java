package de.swfdtf.ecs;

import java.nio.ByteBuffer;

/**
 * 16-KiB-alignierter Off-Heap-Chunk im Structure-of-Arrays-Layout ({@code #3423}).
 *
 * <p>Ein Chunk speichert bis zu {@link #capacity()} Entities eines {@link Archetype}s: zuerst eine Spalte mit
 * den 64-Bit-Handles, danach je Komponententyp eine zusammenhängende Spalte (16-Byte-aligniert). Für
 * allokationsfreie Hot-Loops liefert {@link #memory()} den nativen Puffer und {@link #columnOffset(ComponentType)}
 * den Spaltenanfang; Feldzugriffe erfolgen dann absolut, z. B.
 * {@code memory.getFloat(posColumn + row * 12 + 4)}.</p>
 */
public final class ArchetypeChunk {

    /** Größe eines Chunks in Bytes (16 KiB). */
    public static final int CHUNK_BYTES = 16 * 1024;

    /** Alignment der Chunk-Basisadresse in Bytes. */
    public static final int CHUNK_ALIGNMENT = CHUNK_BYTES;

    /** Alignment jeder Spalte innerhalb des Chunks in Bytes. */
    public static final int COLUMN_ALIGNMENT = 16;

    private final Archetype archetype;
    private final ByteBuffer memory;
    private int size;

    ArchetypeChunk(Archetype archetype, ByteBuffer memory) {
        this.archetype = archetype;
        this.memory = memory;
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
     * Liest ein {@code float}-Feld einer Komponente.
     *
     * @param type       Komponententyp
     * @param row        Zeile
     * @param floatIndex Index des Floats innerhalb der Komponente
     * @return Wert
     */
    public float getFloat(ComponentType type, int row, int floatIndex) {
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
        memory.putFloat(fieldOffset(type, row, floatIndex * Float.BYTES, Float.BYTES), value);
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
        memory.putInt(fieldOffset(type, row, intIndex * Integer.BYTES, Integer.BYTES), value);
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

    void copyComponent(ComponentType type, int fromRow, ArchetypeChunk target, int targetRow) {
        int bytes = type.sizeBytes();
        int src = archetype.columnOffset(type) + fromRow * bytes;
        int dst = target.archetype.columnOffset(type) + targetRow * bytes;
        target.memory.put(dst, memory, src, bytes);
    }

    void clearComponent(ComponentType type, int row) {
        int bytes = type.sizeBytes();
        int base = archetype.columnOffset(type) + row * bytes;
        for (int i = 0; i < bytes; i++) {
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

    private void checkRow(int row) {
        if (row < 0 || row >= size) {
            throw new IndexOutOfBoundsException("row " + row + " outside [0, " + size + ")");
        }
    }
}
