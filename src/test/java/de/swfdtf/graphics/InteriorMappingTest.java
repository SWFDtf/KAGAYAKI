package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InteriorMappingTest {

    @Test
    void straightViewHitsTheBackWallAtTheSameWindowPoint() {
        InteriorMapping.Hit hit = InteriorMapping.trace(0.3, 0.6, 0.0, 0.0, 1.0, 1.0);
        assertEquals(InteriorMapping.Face.BACK_WALL, hit.face());
        assertEquals(0.3, hit.u(), 1e-12);
        assertEquals(0.6, hit.v(), 1e-12);
        assertEquals(1.0, hit.depth(), 1e-12);
    }

    @Test
    void backWallShiftsOppositelyForOppositeViewerOffsets() {
        InteriorMapping.Hit right = InteriorMapping.trace(0.5, 0.5, 0.1, 0.0, 1.0, 1.0);
        InteriorMapping.Hit left = InteriorMapping.trace(0.5, 0.5, -0.1, 0.0, 1.0, 1.0);
        assertEquals(InteriorMapping.Face.BACK_WALL, right.face());
        assertEquals(InteriorMapping.Face.BACK_WALL, left.face());
        assertEquals(0.6, right.u(), 1e-12);
        assertEquals(0.4, left.u(), 1e-12);
        assertEquals(right.u() - 0.5, 0.5 - left.u(), 1e-12, "Verschiebungen sind gleich groß, entgegengesetzt");
    }

    @Test
    void steepRayHitsTheCeilingBeforeTheBackWall() {
        InteriorMapping.Hit hit = InteriorMapping.trace(0.5, 0.9, 0.0, 0.5, 1.0, 1.0);
        assertEquals(InteriorMapping.Face.CEILING, hit.face());
        assertEquals(1.0, hit.v(), 1e-12);
        assertEquals(0.2, hit.depth(), 1e-12);
    }

    @Test
    void floorAndSideWallsAreHitForMatchingDirections() {
        assertEquals(InteriorMapping.Face.FLOOR, InteriorMapping.trace(0.5, 0.1, 0.0, -0.5, 1.0, 1.0).face());
        assertEquals(InteriorMapping.Face.RIGHT_WALL, InteriorMapping.trace(0.9, 0.5, 0.5, 0.0, 1.0, 1.0).face());
        assertEquals(InteriorMapping.Face.LEFT_WALL, InteriorMapping.trace(0.1, 0.5, -0.5, 0.0, 1.0, 1.0).face());
    }

    @Test
    void nonPositiveDirectionOrDepthIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> InteriorMapping.trace(0.5, 0.5, 0.0, 0.0, 0.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> InteriorMapping.trace(0.5, 0.5, 0.0, 0.0, 1.0, 0.0));
    }
}
