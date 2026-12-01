package de.swfdtf.ecs;

/**
 * Sparse-Set-Speicher für flüchtige Tag-Komponenten mit hoher Änderungsrate ({@code #3428}).
 *
 * <p>Ein dichtes {@code long[]} hält die getaggten Handles, ein dünnes {@code int[]} (indiziert über
 * {@link EntityHandle#index(long)}) deren Position im dichten Array. Insert, Delete (Swap-Remove) und Lookup sind
 * O(1), allokationsfrei und berühren weder Archetype noch Chunk — es entstehen keine Archetype-Migrationen und
 * keine Chunk-Umkopiervorgänge. Veraltete Einträge im dünnen Array werden nie gelöscht, sondern über den Vergleich
 * mit dem dichten Array (inkl. Generation) verworfen.</p>
 *
 * <p>Nicht thread-sicher; wie strukturelle Weltmutationen auf dem Haupt-Thread bzw. im Sync-Point verwenden.</p>
 */
public final class SparseTagStorage {

    private final String name;
    private final int[] sparse;
    private final long[] dense;
    private int size;

    /**
     * Erzeugt einen leeren Tag-Speicher.
     *
     * @param name     Tag-Name
     * @param capacity maximale Entity-Index-Anzahl
     * @throws IllegalArgumentException wenn {@code capacity < 1}
     */
    public SparseTagStorage(String name, int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be >= 1");
        }
        this.name = name;
        this.sparse = new int[capacity];
        this.dense = new long[capacity];
    }

    /**
     * Liefert den Tag-Namen.
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Prüft in O(1), ob ein Handle getaggt ist (Generation muss übereinstimmen).
     *
     * @param handle Entity-Handle
     * @return {@code true}, wenn getaggt
     */
    public boolean has(long handle) {
        int position = sparse[EntityHandle.index(handle)];
        return position < size && dense[position] == handle;
    }

    /**
     * Taggt ein Handle in O(1).
     *
     * @param handle Entity-Handle (lebendig)
     * @return {@code true}, wenn neu getaggt
     */
    public boolean add(long handle) {
        if (has(handle)) {
            return false;
        }
        sparse[EntityHandle.index(handle)] = size;
        dense[size++] = handle;
        return true;
    }

    /**
     * Entfernt das Tag eines Handles in O(1) per Swap-Remove.
     *
     * @param handle Entity-Handle
     * @return {@code true}, wenn das Handle getaggt war
     */
    public boolean remove(long handle) {
        int index = EntityHandle.index(handle);
        int position = sparse[index];
        if (position >= size || dense[position] != handle) {
            return false;
        }
        long last = dense[--size];
        dense[position] = last;
        sparse[EntityHandle.index(last)] = position;
        return true;
    }

    /**
     * Schaltet das Tag eines Handles um.
     *
     * @param handle Entity-Handle (lebendig)
     * @return neuer Zustand ({@code true} = getaggt)
     */
    public boolean toggle(long handle) {
        int index = EntityHandle.index(handle);
        int position = sparse[index];
        int n = size;
        if (position < n && dense[position] == handle) {
            long last = dense[n - 1];
            dense[position] = last;
            sparse[EntityHandle.index(last)] = position;
            size = n - 1;
            return false;
        }
        sparse[index] = n;
        dense[n] = handle;
        size = n + 1;
        return true;
    }

    /**
     * Liefert die Anzahl getaggter Handles.
     *
     * @return Anzahl
     */
    public int size() {
        return size;
    }

    /**
     * Liefert das getaggte Handle an einer dichten Position (Iteration in {@code [0, size())}).
     *
     * @param denseIndex dichte Position
     * @return Handle
     * @throws IndexOutOfBoundsException bei ungültiger Position
     */
    public long entity(int denseIndex) {
        if (denseIndex < 0 || denseIndex >= size) {
            throw new IndexOutOfBoundsException(denseIndex);
        }
        return dense[denseIndex];
    }

    /**
     * Entfernt alle Tags in O(1).
     */
    public void clear() {
        size = 0;
    }
}
