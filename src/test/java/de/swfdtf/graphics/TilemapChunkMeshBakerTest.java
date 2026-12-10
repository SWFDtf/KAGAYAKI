package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link TilemapChunkMeshBaker} ({@code #3831}): Quad-Reduktion homogener Flächen, exakte
 * Überdeckung ohne Lücken/Überlappung und Half-Texel-Inset der gebackenen UVs.
 */
class TilemapChunkMeshBakerTest {

    private static final int N = 64;
    private static final TilemapChunkMeshBaker.Atlas ATLAS = new TilemapChunkMeshBaker.Atlas(64, 64, 16, 16);

    /** Karte aus großen homogenen Flächen: Gras, See, Mauerring, einzelne Blumen. */
    private static int[] landscape() {
        int[] t = new int[N * N];
        Arrays.fill(t, 0);
        for (int y = 10; y < 40; y++) {
            for (int x = 8; x < 50; x++) {
                t[y * N + x] = 1;
            }
        }
        for (int i = 0; i < N; i++) {
            t[i] = 2;
            t[(N - 1) * N + i] = 2;
            t[i * N] = 2;
            t[i * N + N - 1] = 2;
        }
        Random rnd = new Random(3831);
        for (int i = 0; i < 40; i++) {
            t[(1 + rnd.nextInt(N - 2)) * N + 1 + rnd.nextInt(N - 2)] = 3;
        }
        return t;
    }

    @Test
    void greedyMergingReducesQuadsOfHomogeneousSurfacesByAtLeastSeventyPercent() {
        int[] tiles = landscape();
        TilemapChunkMeshBaker.Mesh merged = TilemapChunkMeshBaker.bake(tiles, N, N, ATLAS, 1.0f, true, true);
        TilemapChunkMeshBaker.Mesh naive = TilemapChunkMeshBaker.bake(tiles, N, N, ATLAS, 1.0f, false, true);
        assertEquals(N * N, naive.quadCount());
        assertTrue(merged.quadReduction() >= 0.70, "Reduktion " + merged.quadReduction());
        assertEquals(merged.quadCount() * 4 * TilemapChunkMeshBaker.FLOATS_PER_VERTEX, merged.vertices().length);
        // Reine Flächen (ohne Einzel-Tiles): reduzieren sogar auf wenige Quads.
        int[] flat = new int[N * N];
        TilemapChunkMeshBaker.Mesh one = TilemapChunkMeshBaker.bake(flat, N, N, ATLAS, 1.0f, true, true);
        assertEquals(1, one.quadCount());
        assertTrue(one.quadReduction() > 0.999);
    }

    @Test
    void mergedQuadsPartitionTheNonEmptyTilesExactly() {
        int[] tiles = landscape();
        tiles[5 * N + 5] = TilemapChunkMeshBaker.EMPTY;
        tiles[20 * N + 20] = TilemapChunkMeshBaker.EMPTY;
        List<TilemapChunkMeshBaker.Quad> quads = TilemapChunkMeshBaker.greedyMerge(tiles, N, N);
        int[] cover = new int[N * N];
        for (TilemapChunkMeshBaker.Quad q : quads) {
            for (int y = q.y(); y < q.y() + q.height(); y++) {
                for (int x = q.x(); x < q.x() + q.width(); x++) {
                    cover[y * N + x]++;
                    assertEquals(tiles[y * N + x], q.tile());
                }
            }
        }
        for (int i = 0; i < tiles.length; i++) {
            assertEquals(tiles[i] == TilemapChunkMeshBaker.EMPTY ? 0 : 1, cover[i], "Feld " + i);
        }
    }

    @Test
    void bakedUvBoxIsInsetByHalfTexelOnAllSides() {
        float[] plain = ATLAS.uvBox(5, false);
        float[] inset = ATLAS.uvBox(5, true);
        assertEquals(plain[0] + 0.5f / 64f, inset[0], 1e-7f);
        assertEquals(plain[1] + 0.5f / 64f, inset[1], 1e-7f);
        assertEquals(plain[2] - 0.5f / 64f, inset[2], 1e-7f);
        assertEquals(plain[3] - 0.5f / 64f, inset[3], 1e-7f);
        TilemapChunkMeshBaker.Mesh mesh = TilemapChunkMeshBaker.bake(new int[] {5, 5}, 2, 1, ATLAS, 2.0f, true, true);
        assertEquals(1, mesh.quadCount());
        float[] v = mesh.vertices();
        for (int c = 0; c < 4; c++) {
            for (int k = 0; k < 4; k++) {
                assertEquals(inset[k], v[c * 8 + 4 + k], 0f);
            }
        }
        // Positionen exakt: Quad (0,0)-(2,1) Tiles bei tileSize 2 → x ∈ {0, 4}, y ∈ {0, 2}; lokal ∈ {0, 2} × {0, 1}.
        assertEquals(4f, v[8], 0f);
        assertEquals(2f, v[8 * 2 + 1], 0f);
        assertEquals(2f, v[8 + 2], 0f);
        assertEquals(1f, v[8 * 2 + 3], 0f);
    }

    @Test
    void invalidInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> TilemapChunkMeshBaker.greedyMerge(new int[3], 2, 2));
        assertThrows(IllegalArgumentException.class, () -> ATLAS.uvBox(16, true));
        assertThrows(IllegalArgumentException.class,
                () -> TilemapChunkMeshBaker.bake(new int[] {0}, 1, 1, ATLAS, 0f, true, true));
    }
}
