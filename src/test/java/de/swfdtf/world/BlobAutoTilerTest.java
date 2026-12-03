package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@code #3828}: Alle 256 möglichen 3×3-Nachbarschaften werden gegen die 47 kanonischen
 * Tile-Indizes geprüft (100 % Trefferquote).
 */
class BlobAutoTilerTest {

    /** Unabhängige Referenz: die 47 kanonischen Blob-Masken (N=1, NE=2, E=4, SE=8, S=16, SW=32, W=64, NW=128). */
    private static final int[] REFERENCE = {
        0, 1, 4, 5, 7, 16, 17, 20, 21, 23, 28, 29, 31, 64, 65, 68, 69, 71, 80, 81, 84, 85, 87, 92, 93, 95, 112, 113,
        116, 117, 119, 124, 125, 127, 193, 197, 199, 209, 213, 215, 221, 223, 241, 245, 247, 253, 255
    };

    /** Referenzauflösung ohne Produktivcode: Ecke nur gültig, wenn beide angrenzenden Kanten gesetzt sind. */
    private static int referenceCanonical(int mask) {
        boolean n = (mask & 1) != 0;
        boolean e = (mask & 4) != 0;
        boolean s = (mask & 16) != 0;
        boolean w = (mask & 64) != 0;
        int result = (n ? 1 : 0) | (e ? 4 : 0) | (s ? 16 : 0) | (w ? 64 : 0);
        result |= (mask & 2) != 0 && n && e ? 2 : 0;
        result |= (mask & 8) != 0 && s && e ? 8 : 0;
        result |= (mask & 32) != 0 && s && w ? 32 : 0;
        result |= (mask & 128) != 0 && n && w ? 128 : 0;
        return result;
    }

    @Test
    void all256NeighborhoodsMapToTheCanonicalIndicesWithFullHitRate() {
        assertEquals(47, REFERENCE.length);
        int hits = 0;
        for (int mask = 0; mask < 256; mask++) {
            int expected = Arrays.binarySearch(REFERENCE, referenceCanonical(mask));
            int actual = BlobAutoTiler.tileIndex(mask);
            if (expected >= 0 && expected == actual && BlobAutoTiler.maskOf(actual) == REFERENCE[expected]) {
                hits++;
            }
        }
        assertEquals(256, hits, "Trefferquote muss 100 % sein");
    }

    @Test
    void exactlyFortySevenDistinctTilesAreProduced() {
        boolean[] seen = new boolean[BlobAutoTiler.TILE_COUNT];
        for (int mask = 0; mask < 256; mask++) {
            seen[BlobAutoTiler.tileIndex(mask)] = true;
        }
        for (boolean b : seen) {
            assertEquals(true, b);
        }
        int[] masks = new int[47];
        for (int i = 0; i < 47; i++) {
            masks[i] = BlobAutoTiler.maskOf(i);
        }
        assertArrayEquals(REFERENCE, masks);
    }

    @Test
    void resolveGridAppliesCornerValidationAndTerrainTransitions() {
        // 3x3-Terrain 1 mit Loch (Typ 2) in der Mitte: die Mitte hat 8 Nachbarn, die Kachel oben-links nur 3.
        int[] ids = {1, 1, 1, 1, 2, 1, 1, 1, 1};
        int[] tiles = BlobAutoTiler.resolve(ids, 3, 3, 1, false);
        assertEquals(-1, tiles[4]);
        // oben-links: Nachbarn Ost (1) und Süd (1), Südost ist Typ 2 -> nur E+S = 4+16 = 20
        assertEquals(BlobAutoTiler.tileIndex(20), tiles[0]);
        int[] all = new int[9];
        Arrays.fill(all, 1);
        assertEquals(BlobAutoTiler.tileIndex(255), BlobAutoTiler.resolve(all, 3, 3, 1, true)[4]);
        assertEquals(BlobAutoTiler.tileIndex(16 | 4 | 8), BlobAutoTiler.resolve(all, 3, 3, 1, false)[0]);
    }

    @Test
    void invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> BlobAutoTiler.tileIndex(256));
        assertThrows(IllegalArgumentException.class, () -> BlobAutoTiler.tileIndex(-1));
        assertThrows(IllegalArgumentException.class, () -> BlobAutoTiler.resolve(new int[3], 2, 2, 1, false));
    }

    @Test
    void layerOverloadResolvesTileLayers() {
        TileLayer layer = new TileLayer("ground", 4, 4);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                layer.setTile(x, y, 7);
            }
        }
        int[] tiles = BlobAutoTiler.resolve(layer, 7, true);
        assertEquals(BlobAutoTiler.tileIndex(255), tiles[5]);
    }
}
