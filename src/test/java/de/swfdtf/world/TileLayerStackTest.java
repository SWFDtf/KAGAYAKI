package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tilemap-Chunk-Datenmodell und Layer-Stack ({@code #3824}).
 */
class TileLayerStackTest {

    private static final long EIGHT_MB = 8L * 1024 * 1024;

    @Test
    void emptyTilemapOf4096SquaredStaysBelowEightMegabytes() {
        java.lang.management.ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        com.sun.management.ThreadMXBean hotspot = bean instanceof com.sun.management.ThreadMXBean h ? h : null;
        long threadId = Thread.currentThread().threadId();
        if (hotspot != null) {
            hotspot.setThreadAllocatedMemoryEnabled(true);
        }
        long before = hotspot == null ? 0 : hotspot.getThreadAllocatedBytes(threadId);
        TileLayerStack stack = new TileLayerStack(4096, 4096);
        stack.addLayer("ground");
        stack.addLayer("decor");
        stack.addLayer("collision");
        long allocated = hotspot == null ? -1 : hotspot.getThreadAllocatedBytes(threadId) - before;
        System.out.println("Leere 4096x4096-Tilemap (3 Ebenen): geschätzt " + stack.estimatedBytes()
                + " B, allokiert " + allocated + " B");
        assertTrue(stack.estimatedBytes() < EIGHT_MB, "geschätzt " + stack.estimatedBytes());
        if (hotspot != null) {
            assertTrue(allocated < EIGHT_MB, "tatsächlich allokiert " + allocated);
        }
        for (TileLayer l : stack.layers()) {
            assertEquals(256, l.chunksX());
            assertEquals(0, l.allocatedChunkCount());
            assertEquals(0, l.dirtyChunkCount());
        }
        assertEquals(0, stack.layer(0).tileId(4095, 4095));
    }

    @Test
    void singleSetTileMarksExactlyOneChunkDirty() {
        TileLayerStack stack = new TileLayerStack(4096, 4096);
        TileLayer ground = stack.addLayer("ground");
        stack.addLayer("decor");
        assertTrue(ground.setTile(1000, 2000, 42, TileChunk16x16.FLIP_X | TileChunk16x16.ROT_90));
        assertEquals(1, stack.dirtyChunkCount());
        assertEquals(1, ground.dirtyChunkCount());
        assertTrue(ground.isChunkDirty(1000 / 16, 2000 / 16));
        assertFalse(ground.isChunkDirty(1000 / 16 + 1, 2000 / 16));
        assertEquals(1, ground.allocatedChunkCount());
        assertEquals(42, ground.tileId(1000, 2000));
        assertEquals(TileChunk16x16.FLIP_X | TileChunk16x16.ROT_90, ground.tileFlags(1000, 2000));

        assertTrue(ground.setTile(1001, 2001, 7));
        assertEquals(1, stack.dirtyChunkCount(), "zweites Tile im selben Chunk: weiterhin genau ein Chunk");
        List<int[]> rebuilt = new ArrayList<>();
        assertEquals(1, stack.rebuildDirty((layer, cx, cy, chunk) -> rebuilt.add(new int[] {layer, cx, cy,
                chunk.nonEmptyCount()})));
        assertEquals(1, rebuilt.size());
        assertEquals(0, rebuilt.get(0)[0]);
        assertEquals(62, rebuilt.get(0)[1]);
        assertEquals(125, rebuilt.get(0)[2]);
        assertEquals(2, rebuilt.get(0)[3]);
        assertEquals(0, stack.dirtyChunkCount());

        assertFalse(ground.setTile(1000, 2000, 42, TileChunk16x16.FLIP_X | TileChunk16x16.ROT_90),
                "gleicher Wert ändert nichts");
        assertEquals(0, stack.dirtyChunkCount());
        assertFalse(ground.setTile(0, 0, 0), "Leeren eines nie angelegten Chunks legt nichts an");
        assertEquals(1, ground.allocatedChunkCount());

        assertTrue(stack.layer("decor").setTile(15, 15, 3));
        assertTrue(ground.setTile(16, 15, 4));
        assertEquals(2, stack.dirtyChunkCount(), "Nachbarchunk und andere Ebene getrennt");
        assertEquals(1, stack.topLayerAt(15, 15));
        assertEquals(0, stack.topLayerAt(16, 15));
        assertEquals(-1, stack.topLayerAt(17, 15));
    }

    @Test
    void chunkPacksIdsAndFlagsCompactly() {
        TileChunk16x16 chunk = new TileChunk16x16();
        long empty = chunk.estimatedBytes();
        assertTrue(chunk.set(3, 4, 65_535, 0));
        assertEquals(65_535, chunk.tileId(3, 4));
        assertEquals(empty, chunk.estimatedBytes(), "Flags erst bei Bedarf");
        assertTrue(chunk.set(5, 6, 9, TileChunk16x16.FLIP_Y));
        assertEquals(empty + 16 + 256, chunk.estimatedBytes());
        assertEquals(TileChunk16x16.FLIP_Y, chunk.flags(5, 6));
        assertTrue(chunk.set(5, 6, 0, TileChunk16x16.FLIP_Y));
        assertEquals(0, chunk.flags(5, 6), "leere Tiles tragen keine Flags");
        assertThrows(IllegalArgumentException.class, () -> chunk.set(0, 0, 65_536, 0));
        assertThrows(IllegalArgumentException.class, () -> chunk.set(0, 0, 1, 8));
        assertThrows(IndexOutOfBoundsException.class, () -> chunk.tileId(16, 0));
    }

    @Test
    void regionsRoundTripAndHashIgnoresEmptyAllocatedChunks() {
        TileLayer layer = new TileLayer("l", 100, 70);
        long emptyHash = layer.contentHash();
        assertEquals(7, layer.chunksX());
        assertEquals(5, layer.chunksY());
        short[] ids = new short[12];
        byte[] flags = new byte[12];
        for (int i = 0; i < 12; i++) {
            ids[i] = (short) (i + 1);
            flags[i] = (byte) (i % 8);
        }
        layer.writeRegion(14, 20, 4, 3, ids, flags);
        short[] ids2 = new short[12];
        byte[] flags2 = new byte[12];
        layer.readRegion(14, 20, 4, 3, ids2, flags2);
        assertEquals(Arrays.toString(ids), Arrays.toString(ids2));
        assertEquals(Arrays.toString(flags), Arrays.toString(flags2));
        assertEquals(2, layer.dirtyChunkCount(), "Region überspannt genau zwei Chunks");
        assertNotEquals(emptyHash, layer.contentHash());
        layer.writeRegion(14, 20, 4, 3, new short[12], new byte[12]);
        assertEquals(emptyHash, layer.contentHash());
        assertNull(layer.chunk(0, 0));
    }
}
