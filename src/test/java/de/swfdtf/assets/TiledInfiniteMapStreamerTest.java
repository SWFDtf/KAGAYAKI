package de.swfdtf.assets;

import de.swfdtf.assets.TiledInfiniteMapStreamer.ChunkKey;
import de.swfdtf.assets.TiledInfiniteMapStreamer.TiledChunk;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link TiledInfiniteMapStreamer} ({@code #5659}). */
class TiledInfiniteMapStreamerTest {

    @TempDir
    Path tempDir;

    /**
     * Akzeptanz: Eine 10.000x10.000-Kachel-Karte streamt Chunks kamerabasiert mit konstant unter 64 MiB
     * Kartenspeicher.
     */
    @Test
    void tenThousandByTenThousandMapStreamsUnderSixtyFourMebibytes() throws IOException {
        int tileSize = 16;
        int chunkTiles = 16;
        long maxBudget = TiledInfiniteMapStreamer.DEFAULT_MAX_RESIDENT_BYTES;
        TiledInfiniteMapStreamer streamer = new TiledInfiniteMapStreamer(
                tempDir.resolve("world"), tileSize, tileSize, chunkTiles, chunkTiles, 1, maxBudget);

        // Repräsentative Chunks über die gesamte 10.000x10.000-Kachel-Fläche (0..624 in Chunk-Koordinaten).
        int[] samplePositions = {0, 1, 100, 312, 623, 624};
        for (int cy : samplePositions) {
            for (int cx : samplePositions) {
                int[] gids = new int[chunkTiles * chunkTiles];
                Arrays.fill(gids, cx * 1000 + cy + 1);
                streamer.storeChunk(new TiledChunk(new ChunkKey("ground", cx, cy), chunkTiles, chunkTiles, gids));
            }
        }

        // Kamerafahrt über Start, Mitte und Ende der 10.000x10.000-Karte.
        streamer.updateCamera(0, 0, 256, 256);
        assertTrue(streamer.residentChunk(new ChunkKey("ground", 0, 0)).isPresent());
        assertEquals(1, streamer.residentChunk(new ChunkKey("ground", 0, 0)).orElseThrow().gids()[0]);
        assertTrue(streamer.residentBytes() < maxBudget);

        double midPx = 312 * chunkTiles * tileSize;
        streamer.updateCamera(midPx, midPx, 256, 256);
        assertTrue(streamer.residentChunk(new ChunkKey("ground", 312, 312)).isPresent());
        assertEquals(312 * 1000 + 312 + 1,
                streamer.residentChunk(new ChunkKey("ground", 312, 312)).orElseThrow().gids()[0]);

        double farPx = 624 * chunkTiles * tileSize;
        streamer.updateCamera(farPx, farPx, 256, 256);
        assertTrue(streamer.residentChunk(new ChunkKey("ground", 624, 624)).isPresent());
        assertTrue(streamer.peakResidentBytes() < maxBudget);
    }

    @Test
    void tightBudgetEvictsLeastRecentlyUsedChunks() throws IOException {
        int chunkTiles = 8;
        long oneChunkBytes = 20L + chunkTiles * chunkTiles * 4L;
        TiledInfiniteMapStreamer streamer = new TiledInfiniteMapStreamer(
                tempDir.resolve("lru"), 8, 8, chunkTiles, chunkTiles, 0, oneChunkBytes * 2);

        for (int cx = 0; cx < 4; cx++) {
            int[] gids = new int[chunkTiles * chunkTiles];
            Arrays.fill(gids, cx + 10);
            streamer.storeChunk(new TiledChunk(new ChunkKey("ground", cx, 0), chunkTiles, chunkTiles, gids));
        }

        streamer.updateCamera(0, 0, 1, 1);
        streamer.updateCamera(64, 0, 1, 1);
        assertEquals(2, streamer.residentCount());

        streamer.updateCamera(128, 0, 1, 1);
        assertEquals(2, streamer.residentCount());
        assertFalse(streamer.residentChunk(new ChunkKey("ground", 0, 0)).isPresent());
        assertTrue(streamer.residentChunk(new ChunkKey("ground", 2, 0)).isPresent());
        assertTrue(streamer.evictionCount() >= 1);
    }

    @Test
    void ingestsInfiniteTmjAndTmxChunks() throws IOException {
        String tmj = """
                {
                  "type": "map",
                  "orientation": "orthogonal",
                  "infinite": true,
                  "tilewidth": 8,
                  "tileheight": 8,
                  "layers": [
                    {
                      "id": 1,
                      "name": "base",
                      "type": "tilelayer",
                      "chunks": [
                        {"x": 0, "y": 0, "width": 2, "height": 2, "data": [1, 2, 3, 4]},
                        {"x": 2, "y": 0, "width": 2, "height": 2, "data": [5, 6, 7, 8]}
                      ]
                    }
                  ]
                }
                """;
        TiledInfiniteMapStreamer jsonStreamer = new TiledInfiniteMapStreamer(
                tempDir.resolve("json"), 8, 8, 2, 2, 0);
        assertEquals(2, jsonStreamer.ingestMap(tmj.getBytes(StandardCharsets.UTF_8)));
        jsonStreamer.updateCamera(16, 0, 8, 8);
        assertEquals(5, jsonStreamer.residentChunk(new ChunkKey("base", 1, 0)).orElseThrow().gids()[0]);

        String tmx = """
                <map orientation="orthogonal" infinite="1" tilewidth="8" tileheight="8">
                  <layer id="1" name="base">
                    <data encoding="csv">
                      <chunk x="0" y="0" width="2" height="2">9,10,11,12</chunk>
                    </data>
                  </layer>
                </map>
                """;
        TiledInfiniteMapStreamer xmlStreamer = new TiledInfiniteMapStreamer(
                tempDir.resolve("xml"), 8, 8, 2, 2, 0);
        assertEquals(1, xmlStreamer.ingestMap(tmx.getBytes(StandardCharsets.UTF_8)));
        xmlStreamer.updateCamera(0, 0, 8, 8);
        assertEquals(9, xmlStreamer.residentChunk(new ChunkKey("base", 0, 0)).orElseThrow().gids()[0]);
    }
}
