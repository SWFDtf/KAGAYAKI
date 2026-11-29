package de.swfdtf.world;

/**
 * Speicherkompakter 16×16-Tile-Chunk ({@code #3824}): Tile-IDs als {@code short[256]} (ID {@code 0} = leer),
 * Transformationsflags ({@link #FLIP_X}, {@link #FLIP_Y}, {@link #ROT_90}) als erst bei Bedarf angelegtes
 * {@code byte[256]} und ein Dirty-Flag für inkrementelle Neuaufbauten (Mesh/Collider).
 */
public final class TileChunk16x16 {

    /** Kantenlänge in Tiles. */
    public static final int SIZE = 16;

    /** Tiles pro Chunk. */
    public static final int AREA = SIZE * SIZE;

    /** Horizontal gespiegelt. */
    public static final int FLIP_X = 1;

    /** Vertikal gespiegelt. */
    public static final int FLIP_Y = 2;

    /** Um 90° im Uhrzeigersinn gedreht (vor den Spiegelungen angewandt). */
    public static final int ROT_90 = 4;

    /** Maske aller gültigen Flags. */
    public static final int FLAG_MASK = FLIP_X | FLIP_Y | ROT_90;

    /** Größte Tile-ID ({@code short} vorzeichenlos interpretiert). */
    public static final int MAX_TILE_ID = 0xFFFF;

    private final short[] ids = new short[AREA];
    private byte[] flags;
    private int nonEmpty;
    private boolean dirty;

    /**
     * Erzeugt einen leeren, sauberen Chunk.
     */
    public TileChunk16x16() {
    }

    private static int offset(int localX, int localY) {
        if (localX < 0 || localY < 0 || localX >= SIZE || localY >= SIZE) {
            throw new IndexOutOfBoundsException("lokale Koordinate außerhalb: " + localX + "," + localY);
        }
        return localY * SIZE + localX;
    }

    /**
     * Tile-ID an einer lokalen Position.
     *
     * @param localX X in {@code [0, 16)}
     * @param localY Y in {@code [0, 16)}
     * @return ID ({@code 0} = leer)
     */
    public int tileId(int localX, int localY) {
        return Short.toUnsignedInt(ids[offset(localX, localY)]);
    }

    /**
     * Transformationsflags an einer lokalen Position.
     *
     * @param localX X in {@code [0, 16)}
     * @param localY Y in {@code [0, 16)}
     * @return Flags
     */
    public int flags(int localX, int localY) {
        int o = offset(localX, localY);
        return flags == null ? 0 : flags[o];
    }

    /**
     * Setzt ein Tile; markiert den Chunk nur bei tatsächlicher Änderung als dirty. Leere Tiles (ID {@code 0})
     * tragen keine Flags; übergebene Flags werden dann verworfen.
     *
     * @param localX X in {@code [0, 16)}
     * @param localY Y in {@code [0, 16)}
     * @param tileId ID in {@code [0, 65535]}
     * @param tileFlags Flags (Teilmenge von {@link #FLAG_MASK})
     * @return {@code true}, wenn sich ID oder Flags geändert haben
     * @throws IllegalArgumentException bei ungültiger ID oder Flags
     */
    public boolean set(int localX, int localY, int tileId, int tileFlags) {
        if (tileId < 0 || tileId > MAX_TILE_ID || (tileFlags & ~FLAG_MASK) != 0) {
            throw new IllegalArgumentException("ungültige Tile-ID/Flags: " + tileId + "/" + tileFlags);
        }
        if (tileId == 0) {
            tileFlags = 0;
        }
        int o = offset(localX, localY);
        int oldId = Short.toUnsignedInt(ids[o]);
        int oldFlags = flags == null ? 0 : flags[o];
        if (oldId == tileId && oldFlags == tileFlags) {
            return false;
        }
        ids[o] = (short) tileId;
        if (tileFlags != 0 && flags == null) {
            flags = new byte[AREA];
        }
        if (flags != null) {
            flags[o] = (byte) tileFlags;
        }
        if (oldId == 0 && tileId != 0) {
            nonEmpty++;
        } else if (oldId != 0 && tileId == 0) {
            nonEmpty--;
        }
        dirty = true;
        return true;
    }

    /**
     * Ob seit dem letzten {@link #clearDirty()} eine Änderung erfolgte.
     *
     * @return Dirty-Flag
     */
    public boolean isDirty() {
        return dirty;
    }

    /**
     * Setzt das Dirty-Flag zurück (nach dem Neuaufbau).
     */
    public void clearDirty() {
        dirty = false;
    }

    /**
     * Ob kein Tile belegt ist.
     *
     * @return {@code true} bei leerem Chunk
     */
    public boolean isEmpty() {
        return nonEmpty == 0;
    }

    /**
     * Anzahl belegter Tiles.
     *
     * @return Anzahl
     */
    public int nonEmptyCount() {
        return nonEmpty;
    }

    /**
     * Geschätzte Heap-Belegung (Objektkopf, Felder, Arrays mit 16-Byte-Kopf, 8-Byte-Ausrichtung).
     *
     * @return Bytes
     */
    public long estimatedBytes() {
        long bytes = 32 + 16 + AREA * 2L;
        if (flags != null) {
            bytes += 16 + AREA;
        }
        return bytes;
    }

    /**
     * FNV-1a über IDs und Flags.
     *
     * @param seed Startwert
     * @return Hash
     */
    long hash(long seed) {
        long h = seed;
        for (int i = 0; i < AREA; i++) {
            h = (h ^ (ids[i] & 0xFFFF)) * 0x100000001B3L;
            h = (h ^ (flags == null ? 0 : flags[i])) * 0x100000001B3L;
        }
        return h;
    }
}
