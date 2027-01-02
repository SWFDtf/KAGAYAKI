package de.swfdtf.state;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Sparse two dimensional grid of tile or fog values for large world maps ({@code #2358}). Chunks of 64×64 are
 * addressed by their Morton code; a chunk takes nothing when empty, one byte when uniform, one bit per tile with
 * two values and one byte per tile otherwise. The value 0 means unexplored.
 */
public final class SparseTileGrid {

    private static final int SIDE = 64;
    private static final int TILES = SIDE * SIDE;
    /** Rough cost of one map entry with key and chunk object. */
    private static final int ENTRY_BYTES = 64;

    private static final class Chunk {
        private byte low;
        private byte high;
        private long[] bits;
        private byte[] full;
        private int highCount;
    }

    private final Map<Long, Chunk> chunks = new HashMap<>();

    /** Creates an empty grid. */
    public SparseTileGrid() {
    }

    /**
     * Value of a tile.
     *
     * @param x column, not negative
     * @param y row, not negative
     * @return value, 0 if never set
     */
    public byte get(int x, int y) {
        Chunk chunk = chunks.get(morton(x / SIDE, y / SIDE));
        if (chunk == null) {
            return 0;
        }
        int index = y % SIDE * SIDE + x % SIDE;
        if (chunk.full != null) {
            return chunk.full[index];
        }
        return chunk.bits != null && (chunk.bits[index / 64] & 1L << index) != 0 ? chunk.high : chunk.low;
    }

    /**
     * Sets a tile.
     *
     * @param x     column, not negative
     * @param y     row, not negative
     * @param value new value
     */
    public void set(int x, int y, byte value) {
        if (x < 0 || y < 0) {
            throw new IllegalArgumentException("negative tile position");
        }
        if (get(x, y) == value) {
            return;
        }
        Chunk chunk = chunks.computeIfAbsent(morton(x / SIDE, y / SIDE), key -> new Chunk());
        int index = y % SIDE * SIDE + x % SIDE;
        if (chunk.full != null) {
            chunk.full[index] = value;
            return;
        }
        if (chunk.bits == null) {
            chunk.bits = new long[TILES / 64];
            chunk.high = value;
            chunk.highCount = 0;
        }
        if (value == chunk.high) {
            chunk.bits[index / 64] |= 1L << index;
            chunk.highCount++;
        } else if (value == chunk.low) {
            chunk.bits[index / 64] &= ~(1L << index);
            chunk.highCount--;
        } else {
            expand(chunk);
            chunk.full[index] = value;
            return;
        }
        if (chunk.highCount == TILES || chunk.highCount == 0) {
            chunk.low = chunk.highCount == 0 ? chunk.low : chunk.high;
            chunk.bits = null;
            if (chunk.low == 0) {
                chunks.remove(morton(x / SIDE, y / SIDE));
            }
        }
    }

    /**
     * Estimated heap use of the content.
     *
     * @return bytes
     */
    public long estimatedBytes() {
        long bytes = 0;
        for (Chunk chunk : chunks.values()) {
            bytes += ENTRY_BYTES + (chunk.bits == null ? 0 : TILES / 8) + (chunk.full == null ? 0 : TILES);
        }
        return bytes;
    }

    private static void expand(Chunk chunk) {
        byte[] full = new byte[TILES];
        Arrays.fill(full, chunk.low);
        for (int i = 0; i < TILES; i++) {
            if ((chunk.bits[i / 64] & 1L << i) != 0) {
                full[i] = chunk.high;
            }
        }
        chunk.full = full;
        chunk.bits = null;
    }

    /** Interleaves the bits of both chunk coordinates. */
    static long morton(int x, int y) {
        long code = 0;
        for (int i = 0; i < 31; i++) {
            code |= (long) (x >>> i & 1) << 2 * i | (long) (y >>> i & 1) << 2 * i + 1;
        }
        return code;
    }
}
