package de.swfdtf.world;

import java.util.Arrays;
import java.util.Objects;

/**
 * Eine Tilemap-Ebene aus {@link TileChunk16x16}-Chunks ({@code #3824}). Chunks werden erst beim ersten Schreiben
 * angelegt; eine leere Ebene belegt nur das Referenz-Array der Chunks. Geänderte Chunks werden in Reihenfolge ihrer
 * ersten Änderung in einer Dirty-Liste geführt und per {@link #rebuildDirty(ChunkRebuilder)} inkrementell neu
 * aufgebaut.
 */
public final class TileLayer {

    /**
     * Rückruf für den inkrementellen Neuaufbau eines geänderten Chunks.
     */
    @FunctionalInterface
    public interface ChunkRebuilder {
        /**
         * Baut einen Chunk neu auf (Mesh, Collider …).
         *
         * @param chunkX Chunk-Koordinate X
         * @param chunkY Chunk-Koordinate Y
         * @param chunk  Chunk
         */
        void rebuild(int chunkX, int chunkY, TileChunk16x16 chunk);
    }

    private final String name;
    private final int width;
    private final int height;
    private final int chunksX;
    private final int chunksY;
    private final TileChunk16x16[] chunks;
    private int[] dirtyChunks = new int[16];
    private int dirtyCount;
    private int allocated;

    /**
     * Erzeugt eine leere Ebene.
     *
     * @param name   Ebenenname
     * @param width  Breite in Tiles ({@code >= 1})
     * @param height Höhe in Tiles ({@code >= 1})
     * @throws IllegalArgumentException bei ungültigen Maßen
     */
    public TileLayer(String name, int width, int height) {
        this.name = Objects.requireNonNull(name, "name");
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("ungültige Ebenengröße");
        }
        this.width = width;
        this.height = height;
        this.chunksX = (width + TileChunk16x16.SIZE - 1) / TileChunk16x16.SIZE;
        this.chunksY = (height + TileChunk16x16.SIZE - 1) / TileChunk16x16.SIZE;
        this.chunks = new TileChunk16x16[chunksX * chunksY];
    }

    /**
     * Ebenenname.
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Breite in Tiles.
     *
     * @return Breite
     */
    public int width() {
        return width;
    }

    /**
     * Höhe in Tiles.
     *
     * @return Höhe
     */
    public int height() {
        return height;
    }

    /**
     * Chunks entlang X.
     *
     * @return Anzahl
     */
    public int chunksX() {
        return chunksX;
    }

    /**
     * Chunks entlang Y.
     *
     * @return Anzahl
     */
    public int chunksY() {
        return chunksY;
    }

    private void check(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            throw new IndexOutOfBoundsException("Tile außerhalb: " + x + "," + y);
        }
    }

    /**
     * Tile-ID an einer Position.
     *
     * @param x Tile X
     * @param y Tile Y
     * @return ID ({@code 0} = leer)
     */
    public int tileId(int x, int y) {
        check(x, y);
        TileChunk16x16 c = chunks[(y >> 4) * chunksX + (x >> 4)];
        return c == null ? 0 : c.tileId(x & 15, y & 15);
    }

    /**
     * Transformationsflags an einer Position.
     *
     * @param x Tile X
     * @param y Tile Y
     * @return Flags
     */
    public int tileFlags(int x, int y) {
        check(x, y);
        TileChunk16x16 c = chunks[(y >> 4) * chunksX + (x >> 4)];
        return c == null ? 0 : c.flags(x & 15, y & 15);
    }

    /**
     * Setzt ein Tile ohne Flags.
     *
     * @param x      Tile X
     * @param y      Tile Y
     * @param tileId ID
     * @return {@code true} bei Änderung
     */
    public boolean setTile(int x, int y, int tileId) {
        return setTile(x, y, tileId, 0);
    }

    /**
     * Setzt ein Tile; markiert genau den betroffenen Chunk als dirty, wenn sich etwas ändert.
     *
     * @param x         Tile X
     * @param y         Tile Y
     * @param tileId    ID
     * @param tileFlags Transformationsflags
     * @return {@code true} bei Änderung
     */
    public boolean setTile(int x, int y, int tileId, int tileFlags) {
        check(x, y);
        int ci = (y >> 4) * chunksX + (x >> 4);
        TileChunk16x16 c = chunks[ci];
        if (c == null) {
            if (tileId == 0) {
                return false;
            }
            c = new TileChunk16x16();
            chunks[ci] = c;
            allocated++;
        }
        boolean wasDirty = c.isDirty();
        boolean changed = c.set(x & 15, y & 15, tileId, tileFlags);
        if (changed && !wasDirty) {
            if (dirtyCount == dirtyChunks.length) {
                dirtyChunks = Arrays.copyOf(dirtyChunks, dirtyCount * 2);
            }
            dirtyChunks[dirtyCount++] = ci;
        }
        return changed;
    }

    /**
     * Chunk an einer Chunk-Koordinate.
     *
     * @param chunkX Chunk X
     * @param chunkY Chunk Y
     * @return Chunk oder {@code null}, wenn nie beschrieben
     */
    public TileChunk16x16 chunk(int chunkX, int chunkY) {
        if (chunkX < 0 || chunkY < 0 || chunkX >= chunksX || chunkY >= chunksY) {
            throw new IndexOutOfBoundsException("Chunk außerhalb: " + chunkX + "," + chunkY);
        }
        return chunks[chunkY * chunksX + chunkX];
    }

    /**
     * Anzahl angelegter Chunks.
     *
     * @return Anzahl
     */
    public int allocatedChunkCount() {
        return allocated;
    }

    /**
     * Anzahl als dirty markierter Chunks.
     *
     * @return Anzahl
     */
    public int dirtyChunkCount() {
        return dirtyCount;
    }

    /**
     * Ob ein Chunk dirty ist.
     *
     * @param chunkX Chunk X
     * @param chunkY Chunk Y
     * @return Dirty-Flag
     */
    public boolean isChunkDirty(int chunkX, int chunkY) {
        TileChunk16x16 c = chunk(chunkX, chunkY);
        return c != null && c.isDirty();
    }

    /**
     * Baut alle dirty Chunks in Reihenfolge ihrer ersten Änderung neu auf und setzt ihr Flag zurück.
     *
     * @param rebuilder Rückruf
     * @return Anzahl neu aufgebauter Chunks
     */
    public int rebuildDirty(ChunkRebuilder rebuilder) {
        Objects.requireNonNull(rebuilder, "rebuilder");
        int n = dirtyCount;
        for (int i = 0; i < n; i++) {
            int ci = dirtyChunks[i];
            TileChunk16x16 c = chunks[ci];
            rebuilder.rebuild(ci % chunksX, ci / chunksX, c);
            c.clearDirty();
        }
        dirtyCount = 0;
        return n;
    }

    /**
     * Liest ein Rechteck zeilenweise in Puffer der Länge {@code w * h}.
     *
     * @param x     Start X
     * @param y     Start Y
     * @param w     Breite
     * @param h     Höhe
     * @param ids   Ziel für IDs
     * @param flags Ziel für Flags
     */
    public void readRegion(int x, int y, int w, int h, short[] ids, byte[] flags) {
        checkRegion(x, y, w, h, ids.length, flags.length);
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                int o = j * w + i;
                ids[o] = (short) tileId(x + i, y + j);
                flags[o] = (byte) tileFlags(x + i, y + j);
            }
        }
    }

    /**
     * Schreibt ein Rechteck aus zeilenweisen Puffern der Länge {@code w * h}.
     *
     * @param x     Start X
     * @param y     Start Y
     * @param w     Breite
     * @param h     Höhe
     * @param ids   IDs
     * @param flags Flags
     */
    public void writeRegion(int x, int y, int w, int h, short[] ids, byte[] flags) {
        checkRegion(x, y, w, h, ids.length, flags.length);
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                int o = j * w + i;
                setTile(x + i, y + j, Short.toUnsignedInt(ids[o]), flags[o]);
            }
        }
    }

    private void checkRegion(int x, int y, int w, int h, int idsLength, int flagsLength) {
        if (w < 0 || h < 0 || x < 0 || y < 0 || x + w > width || y + h > height) {
            throw new IndexOutOfBoundsException("Region außerhalb: " + x + "," + y + " " + w + "x" + h);
        }
        if (idsLength < w * h || flagsLength < w * h) {
            throw new IllegalArgumentException("Puffer zu klein");
        }
    }

    /**
     * Geschätzte Heap-Belegung der Ebene (Referenz-Array mit 4-Byte-Referenzen, angelegte Chunks, Dirty-Liste).
     *
     * @return Bytes
     */
    public long estimatedBytes() {
        long bytes = 48 + 16 + chunks.length * 4L + 16 + dirtyChunks.length * 4L;
        for (TileChunk16x16 c : chunks) {
            if (c != null) {
                bytes += c.estimatedBytes();
            }
        }
        return bytes;
    }

    /**
     * Inhalts-Hash (FNV-1a) über alle nicht leeren Chunks samt Position; unabhängig davon, ob leere Chunks angelegt
     * sind.
     *
     * @return Hash
     */
    public long contentHash() {
        long h = 0xCBF29CE484222325L;
        h = (h ^ width) * 0x100000001B3L;
        h = (h ^ height) * 0x100000001B3L;
        for (int i = 0; i < chunks.length; i++) {
            TileChunk16x16 c = chunks[i];
            if (c != null && !c.isEmpty()) {
                h = (h ^ i) * 0x100000001B3L;
                h = c.hash(h);
            }
        }
        return h;
    }
}
