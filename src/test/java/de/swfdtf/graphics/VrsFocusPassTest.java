package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VrsFocusPassTest {

    @Test
    void centerStaysFineAndCornersAreCoarseIn4k() {
        VrsFocusPass mask = new VrsFocusPass(3840, 2160, 0.6);
        assertFalse(mask.isCoarse(mask.blocksX() / 2, mask.blocksY() / 2));
        assertTrue(mask.isCoarse(0, 0));
        assertTrue(mask.isCoarse(mask.blocksX() - 1, mask.blocksY() - 1));
        double fraction = mask.coarseFraction();
        assertTrue(fraction > 0.3 && fraction < 0.6, "Grobanteil unplausibel: " + fraction);
    }

    @Test
    void rejectsInvalidSizeAndRadius() {
        assertThrows(IllegalArgumentException.class, () -> new VrsFocusPass(0, 10, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new VrsFocusPass(10, 10, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> new VrsFocusPass(4, 4, 0.5).isCoarse(2, 0));
    }

    @Test
    void blockGridRoundsUpForOddSizes() {
        VrsFocusPass mask = new VrsFocusPass(5, 3, 1.0);
        assertEquals(3, mask.blocksX());
        assertEquals(2, mask.blocksY());
    }
}
