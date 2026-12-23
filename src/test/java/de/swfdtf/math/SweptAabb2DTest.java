package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Akzeptanz {@code #1103}: Projektil mit 5000 px/s trifft die 2-px-Wand bei dt = 1/60 mit exaktem t_hit. */
class SweptAabb2DTest {

    @Test
    void projectileHitsThinWallAtExactParameter() {
        double dx = 5000.0 / 60.0;
        SweptAabb2D.Hit hit = SweptAabb2D.sweep(0, 0, 0, 0, dx, 0, 50, 0, 1, 10);
        assertNotNull(hit);
        assertEquals(49.0 / dx, hit.t(), 1e-12);
        assertEquals(-1.0, hit.nx(), 0.0);
        assertEquals(0.0, hit.ny(), 0.0);
        assertEquals(0.588, hit.t(), 1e-12);
    }

    @Test
    void missingWallAndStepShorterThanContactReturnNull() {
        double dx = 5000.0 / 60.0;
        assertNull(SweptAabb2D.sweep(0, 20, 0, 0, dx, 0, 50, 0, 1, 10));
        assertNull(SweptAabb2D.sweep(0, 0, 0, 0, 40, 0, 50, 0, 1, 10));
    }
}
