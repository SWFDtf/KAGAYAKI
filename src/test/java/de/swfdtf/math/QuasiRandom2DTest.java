package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link QuasiRandom2D} (Ziel {@code #1585}). */
class QuasiRandom2DTest {

    private static final int N = 1024;

    @Test
    void haltonAndSobolDiscrepancyIsAtLeastFourTimesBelowPseudoRandom() {
        Random rnd = new Random(1585L);
        double[] prng = new double[2 * N];
        for (int i = 0; i < prng.length; i++) {
            prng[i] = rnd.nextDouble();
        }
        double prngD = QuasiRandom2D.starDiscrepancy(prng);
        double haltonD = QuasiRandom2D.starDiscrepancy(QuasiRandom2D.sample(QuasiRandom2D.Kind.HALTON, N, null));
        double sobolD = QuasiRandom2D.starDiscrepancy(QuasiRandom2D.sample(QuasiRandom2D.Kind.SOBOL, N, null));
        assertTrue(haltonD * 4 <= prngD, "Halton " + haltonD + " vs PRNG " + prngD);
        assertTrue(sobolD * 4 <= prngD, "Sobol " + sobolD + " vs PRNG " + prngD);
    }

    @Test
    void samplesStayInUnitSquareAndMatchUnderlyingSequence() {
        double[] pts = QuasiRandom2D.sample(QuasiRandom2D.Kind.HALTON, 64, null);
        assertEquals(128, pts.length);
        for (int i = 0; i < 64; i++) {
            double[] ref = LowDiscrepancy2D.halton2d(i);
            assertEquals(ref[0], pts[2 * i], 0.0);
            assertEquals(ref[1], pts[2 * i + 1], 0.0);
            assertTrue(pts[2 * i] >= 0 && pts[2 * i] < 1 && pts[2 * i + 1] >= 0 && pts[2 * i + 1] < 1);
        }
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> QuasiRandom2D.sample(QuasiRandom2D.Kind.SOBOL, -1, null));
        assertThrows(IllegalArgumentException.class,
                () -> QuasiRandom2D.sample(QuasiRandom2D.Kind.SOBOL, 4, new double[3]));
        assertThrows(IllegalArgumentException.class, () -> QuasiRandom2D.starDiscrepancy(new double[0]));
    }
}
