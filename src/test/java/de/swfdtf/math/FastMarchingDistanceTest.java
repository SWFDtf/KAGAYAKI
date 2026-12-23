package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regressionsgrenze für {@code #1219}. Die Akzeptanz (Distanzkonturen weichen unter 0,5 % von exakten Kreisen ab)
 * ist mit diesem Verfahren erster Ordnung NICHT erfüllt: gemessen wurden maximal ca. 2,8 %, im Mittel ca. 1,5 %.
 * Der Test sichert nur die gemessene Obergrenze gegen Verschlechterung.
 */
class FastMarchingDistanceTest {

    private static final int SIZE = 201;
    private static final int C = 100;

    @Test
    void firstOrderErrorStaysWithinMeasuredRegressionBound() {
        double[] t = FastMarchingDistance.distances(SIZE, SIZE, new int[] {C * SIZE + C});
        assertEquals(0.0, t[C * SIZE + C], 0.0);
        double worst = 0.0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double exact = Math.hypot(x - C, y - C);
                if (exact < 40.0 || exact > 60.0) {
                    continue;
                }
                worst = Math.max(worst, Math.abs(t[y * SIZE + x] - exact) / exact);
            }
        }
        assertTrue(worst < 0.035, "relative error " + worst);
    }

    @Test
    void rejectsSourcesOutsideGrid() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> FastMarchingDistance.distances(4, 4, new int[] {99}));
    }
}
