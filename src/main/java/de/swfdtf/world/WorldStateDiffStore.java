package de.swfdtf.world;

import java.io.ByteArrayOutputStream;
import java.util.Map;
import java.util.TreeMap;

/**
 * Savegame-Abschnitt mit den Zustands-Deltas aller veränderten Zellen ({@code #3851}).
 *
 * <p>Format: {@code "KWSD"}, Version, {@code varint} Zellzahl, je Zelle {@code varint} Zellindex,
 * {@code varint} Länge und die {@link CellStateDiff}-Bytes. Zellen ohne Abweichung werden nicht gespeichert.</p>
 */
public final class WorldStateDiffStore {

    private static final byte[] MAGIC = {'K', 'W', 'S', 'D'};

    private final Map<Integer, byte[]> cells = new TreeMap<>();

    /** Erzeugt einen leeren Abschnitt. */
    public WorldStateDiffStore() {
    }

    /**
     * Erfasst den Zustand einer Zelle; ohne Abweichung wird ein vorhandenes Delta entfernt.
     *
     * @param cellIndex Zellindex
     * @param initial   Initialzustand
     * @param current   aktueller Zustand
     */
    public void capture(int cellIndex, long[] initial, long[] current) {
        if (java.util.Arrays.equals(initial, current)) {
            cells.remove(cellIndex);
        } else {
            cells.put(cellIndex, CellStateDiff.diff(cellIndex, initial, current));
        }
    }

    /**
     * Stellt den Zustand einer Zelle her.
     *
     * @param cellIndex Zellindex
     * @param initial   Initialzustand
     * @return gespeicherter Zustand oder Kopie des Initialzustands, falls die Zelle unverändert ist
     */
    public long[] restore(int cellIndex, long[] initial) {
        byte[] diff = cells.get(cellIndex);
        return diff == null ? initial.clone() : CellStateDiff.apply(diff, initial);
    }

    /**
     * Anzahl gespeicherter (veränderter) Zellen.
     *
     * @return Zellzahl
     */
    public int cellCount() {
        return cells.size();
    }

    /**
     * Serialisiert den Abschnitt.
     *
     * @return Bytes für das Savegame
     */
    public byte[] toBytes() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(MAGIC, 0, MAGIC.length);
        out.write(CellStateDiff.VERSION);
        CellStateDiff.writeVarint(out, cells.size());
        for (Map.Entry<Integer, byte[]> e : cells.entrySet()) {
            CellStateDiff.writeVarint(out, e.getKey());
            CellStateDiff.writeVarint(out, e.getValue().length);
            out.write(e.getValue(), 0, e.getValue().length);
        }
        return out.toByteArray();
    }

    /**
     * Liest einen Abschnitt.
     *
     * @param data Bytes
     * @return Store
     * @throws IllegalArgumentException bei ungültigem Format
     */
    public static WorldStateDiffStore fromBytes(byte[] data) {
        if (data.length < 6 || data[0] != MAGIC[0] || data[1] != MAGIC[1] || data[2] != MAGIC[2]
                || data[3] != MAGIC[3] || data[4] != CellStateDiff.VERSION) {
            throw new IllegalArgumentException("invalid world state section");
        }
        int[] pos = {5};
        long count = CellStateDiff.readVarint(data, pos);
        WorldStateDiffStore store = new WorldStateDiffStore();
        for (long i = 0; i < count; i++) {
            int index = (int) CellStateDiff.readVarint(data, pos);
            int len = (int) CellStateDiff.readVarint(data, pos);
            if (len < 0 || pos[0] + len > data.length) {
                throw new IllegalArgumentException("truncated world state section");
            }
            store.cells.put(index, java.util.Arrays.copyOfRange(data, pos[0], pos[0] + len));
            pos[0] += len;
        }
        return store;
    }
}
