package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1194}: L2-Diskrepanz von 512 Sobol-Punkten ist höchstens halb so groß wie bei Pseudozufall. */
class LowDiscrepancy2DTest {

    private static final int N = 512;

    @Test
    void sobolDiscrepancyIsAtMostHalfOfPseudoRandomForFiveHundredTwelvePoints() {
        double[][] sobol = new double[N][];
        for (int i = 0; i < N; i++) {
            sobol[i] = LowDiscrepancy2D.sobol2d(i);
        }
        Pcg32 rng = new Pcg32(77L, 3L);
        double[][] random = new double[N][2];
        for (int i = 0; i < N; i++) {
            random[i][0] = rng.nextFloat();
            random[i][1] = rng.nextFloat();
        }
        double dSobol = warnockL2(sobol);
        double dRandom = warnockL2(random);
        assertTrue(dSobol <= 0.5 * dRandom, "sobol " + dSobol + " random " + dRandom);
    }

    @Test
    void haltonAndSobolMatchKnownLeadingValues() {
        assertEquals(0.5, LowDiscrepancy2D.halton(1, 2), 0.0);
        assertEquals(0.25, LowDiscrepancy2D.halton(2, 2), 0.0);
        assertEquals(0.75, LowDiscrepancy2D.halton(3, 2), 0.0);
        assertEquals(1.0 / 3.0, LowDiscrepancy2D.halton(1, 3), 1e-15);
        assertArrayEquals(new double[] {0.0, 0.0}, LowDiscrepancy2D.sobol2d(0), 0.0);
        assertArrayEquals(new double[] {0.5, 0.5}, LowDiscrepancy2D.sobol2d(1), 0.0);
        assertArrayEquals(new double[] {0.75, 0.25}, LowDiscrepancy2D.sobol2d(2), 0.0);
        assertArrayEquals(new double[] {0.25, 0.75}, LowDiscrepancy2D.sobol2d(3), 0.0);
        assertThrows(IllegalArgumentException.class, () -> LowDiscrepancy2D.halton(1, 1));
    }

    /** Warnock-Formel für den quadratischen L2-Sterndiskrepanz in d = 2. */
    private static double warnockL2(double[][] p) {
        int n = p.length;
        double term1 = 1.0 / 9.0;
        double term2 = 0.0;
        for (double[] a : p) {
            term2 += (1.0 - a[0] * a[0]) * (1.0 - a[1] * a[1]);
        }
        term2 *= 0.5 / n;
        double term3 = 0.0;
        for (double[] a : p) {
            for (double[] b : p) {
                term3 += (1.0 - Math.max(a[0], b[0])) * (1.0 - Math.max(a[1], b[1]));
            }
        }
        term3 /= (double) n * n;
        return Math.sqrt(term1 - term2 + term3);
    }
}
