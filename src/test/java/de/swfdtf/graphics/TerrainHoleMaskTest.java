package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der Terrain-Lochmaske ({@code #3839}): Bit-Layout der {@code R32UI}-Textur, Zellzuordnung und Grenzfälle.
 */
class TerrainHoleMaskTest {

    @Test
    void bitsLandInTheExpectedTextureWords() {
        TerrainHoleMask mask = new TerrainHoleMask(70, 3);
        assertEquals(3, mask.wordsX());
        mask.setHole(0, 0, true);
        mask.setHole(31, 0, true);
        mask.setHole(32, 1, true);
        mask.setHole(69, 2, true);
        int[] w = mask.words();
        assertEquals(9, w.length);
        assertEquals(1 | (1 << 31), w[0]);
        assertEquals(1, w[3 + 1]);
        assertEquals(1 << (69 - 64), w[6 + 2]);
        assertEquals(4, mask.holeCount());
        mask.setHole(0, 0, false);
        mask.setHole(0, 0, false);
        assertEquals(3, mask.holeCount());
        assertFalse(mask.isHole(0, 0));
    }

    @Test
    void worldPositionsMapToCellsAndOutsideIsNeverAHole() {
        TerrainHoleMask mask = new TerrainHoleMask(8, 8);
        mask.fillRect(2, 3, 2, 1, true);
        assertTrue(mask.isHoleAt(2.0, 3.0, 1.0));
        assertTrue(mask.isHoleAt(3.999, 3.999, 1.0));
        assertFalse(mask.isHoleAt(4.0, 3.5, 1.0));
        assertFalse(mask.isHoleAt(1.999, 3.5, 1.0));
        assertTrue(mask.isHoleAt(5.0, 7.0, 2.0));
        assertFalse(mask.isHoleAt(-0.5, 3.5, 1.0));
        assertFalse(mask.isHole(99, 99));
        int version = mask.version();
        mask.setHole(7, 7, true);
        assertTrue(mask.version() > version);
        assertThrows(IndexOutOfBoundsException.class, () -> mask.setHole(8, 0, true));
        assertThrows(IllegalArgumentException.class, () -> new TerrainHoleMask(0, 4));
    }
}
