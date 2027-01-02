package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4930}: Fuß auf Treppenkante zeigt weder Durchdringung noch Schweben über 1 cm.
 */
class FootRollPlanterTest {

    @Test
    void alignsToSlopeAndStairEdgeWithoutPenetrationOrHoverAboveOneCentimeter() {
        FootRollPlanter planter = new FootRollPlanter();

        // 1. Ebener Boden
        FootRollPlanter.Placement flat = planter.solve(0f, 0f, 0f, 1f, (x, z) -> 0f);
        assertEquals(0f, flat.pitchRad(), 1e-5f);
        assertEquals(0f, flat.maxPenetration(), 1e-5f);
        assertEquals(0f, flat.minContactGap(), 1e-5f);

        // 2. Glatte 15°-Schräge
        float slopeRad = (float) Math.toRadians(15.0);
        float tan = (float) Math.tan(slopeRad);
        FootRollPlanter.Placement slope = planter.solve(0f, 0f, 0f, 1f, (x, z) -> z * tan);
        assertEquals(slopeRad, slope.pitchRad(), 1e-3f);
        assertTrue(slope.maxPenetration() < 0.001f);
        assertTrue(slope.minContactGap() < 0.001f);

        // 3. Scharfe Treppenkante (Stufenhöhe 16 cm bei z = 0)
        FootRollPlanter.HeightQuery stair = (x, z) -> z >= 0f ? 0.16f : 0f;
        FootRollPlanter.Placement edge = planter.solve(0f, 0f, 0f, 1f, stair);
        assertTrue(edge.maxPenetration() < 0.01f, "Durchdringung: " + edge.maxPenetration() + " m");
        assertTrue(edge.minContactGap() < 0.01f, "Schweben: " + edge.minContactGap() + " m");
        assertEquals(0.16f, edge.toeHeightY(), 1e-4f);
    }
}
