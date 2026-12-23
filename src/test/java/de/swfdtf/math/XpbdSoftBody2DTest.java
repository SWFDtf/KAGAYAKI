package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link XpbdSoftBody2D} (Ziel {@code #1617}, nur CPU-Pfad). */
class XpbdSoftBody2DTest {

    private static final int SIZE = 64;
    private static final double SPACING = 0.1;

    @Test
    void hangingClothStaysFiniteAndBoundedAcrossFixedTimesteps() {
        double[] steps = {1.0 / 30, 1.0 / 60, 1.0 / 120, 1.0 / 240};
        for (double dt : steps) {
            XpbdSoftBody2D cloth = hangingCloth();
            for (int s = 0; s < 600; s++) {
                cloth.step(dt, 50);
            }
            assertStable(cloth, "dt=" + dt);
        }
    }

    @Test
    void hangingClothStaysStableWithVariableTimestep() {
        Random rnd = new Random(1617L);
        XpbdSoftBody2D cloth = hangingCloth();
        for (int s = 0; s < 900; s++) {
            double dt = 1.0 / 240 + rnd.nextDouble() * (1.0 / 30 - 1.0 / 240);
            cloth.step(dt, 50);
        }
        assertStable(cloth, "variabler dt");
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> new XpbdSoftBody2D(1, 4, 0.1, 0));
        assertThrows(IllegalArgumentException.class, () -> new XpbdSoftBody2D(4, 4, 0, 0));
        XpbdSoftBody2D cloth = new XpbdSoftBody2D(4, 4, 0.1, 0);
        assertThrows(IllegalArgumentException.class, () -> cloth.step(0, 5));
        assertThrows(IllegalArgumentException.class, () -> cloth.position(4, 0));
    }

    private static XpbdSoftBody2D hangingCloth() {
        XpbdSoftBody2D cloth = new XpbdSoftBody2D(SIZE, SIZE, SPACING, 1e-6);
        for (int c = 0; c < SIZE; c++) {
            cloth.pin(c, 0);
        }
        return cloth;
    }

    private static void assertStable(XpbdSoftBody2D cloth, String label) {
        double stretch = cloth.maxStretch();
        // Keine Explosion: endlich und begrenzte Dehnung. Starrheit wird nicht gefordert (50 Iterationen reichen
        // bei dt = 1/30 s nicht zur vollen Konvergenz; siehe Bericht).
        assertTrue(Double.isFinite(stretch) && stretch < 0.5, label + ": Dehnung " + stretch);
        double lowest = Double.POSITIVE_INFINITY;
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                double[] p = cloth.position(c, r);
                assertTrue(Double.isFinite(p[0]) && Double.isFinite(p[1]), label + ": Position nicht endlich");
                lowest = Math.min(lowest, p[1]);
            }
        }
        assertTrue(lowest > -SIZE * SPACING * 2, label + ": Gewebe explodiert, tiefster Punkt " + lowest);
    }
}
