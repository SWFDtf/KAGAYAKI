package de.swfdtf.world;

import de.swfdtf.world.BiomeGrid.Biome;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Biom-Lookup-Grid mit trilinearer Parameter-Interpolation ({@code #3843}): alle 6 Parameter ändern sich über die
 * Übergangsbreite stetig, außerhalb des Bandes sind sie konstant.
 */
class BiomeGridTest {

    private static final double[] WIDTHS = {0.1, 0.1, 10.0};
    private static double range;

    private static BiomeGrid grid() {
        Random rnd = new Random(3843);
        Biome[] table = new Biome[3 * 2 * 2];
        double lo = Double.MAX_VALUE;
        double hi = -Double.MAX_VALUE;
        for (int i = 0; i < table.length; i++) {
            double[] p = new double[BiomeGrid.PARAMETER_COUNT];
            for (int k = 0; k < p.length; k++) {
                p[k] = rnd.nextDouble();
                lo = Math.min(lo, p[k]);
                hi = Math.max(hi, p[k]);
            }
            table[i] = new Biome("b" + i, p, i);
        }
        range = hi - lo;
        return new BiomeGrid(new double[] {0.33, 0.66}, new double[] {0.5}, new double[] {100.0}, WIDTHS, table);
    }

    @Test
    void allSixParametersInterpolateAcrossTheTransitionWidthWithoutJumps() {
        BiomeGrid g = grid();
        double[] a = new double[6];
        double[] b = new double[6];
        // pure Werte beidseits der Temperaturgrenze 0.33 (Band 0.28..0.38)
        g.sample(0.2, 0.2, 50.0, a);
        g.sample(0.5, 0.2, 50.0, b);
        double[] mid = new double[6];
        g.sample(0.33, 0.2, 50.0, mid);
        for (int p = 0; p < 6; p++) {
            assertTrue(Math.abs(a[p] - b[p]) > 1e-3, "Parameter " + p + " muss sich unterscheiden");
            assertEquals((a[p] + b[p]) / 2.0, mid[p], 1e-12, "Bandmitte = Mittelwert, Parameter " + p);
        }
        double step = 0.0005;
        double[] prev = new double[6];
        double[] cur = new double[6];
        g.sample(0.0, 0.2, 50.0, prev);
        boolean[] changedInBand = new boolean[6];
        for (double t = step; t <= 1.0; t += step) {
            g.sample(t, 0.2, 50.0, cur);
            boolean inBand = Math.abs(t - 0.33) <= 0.05 + step || Math.abs(t - 0.66) <= 0.05 + step;
            for (int p = 0; p < 6; p++) {
                double d = Math.abs(cur[p] - prev[p]);
                assertTrue(d <= 1.5 * range / WIDTHS[0] * step + 1e-12, "Sprung bei t=" + t + " Parameter " + p);
                if (!inBand) {
                    assertEquals(0.0, d, 1e-12, "außerhalb des Bandes konstant");
                } else if (d > 0.0) {
                    changedInBand[p] = true;
                }
            }
            System.arraycopy(cur, 0, prev, 0, 6);
        }
        for (boolean c : changedInBand) {
            assertTrue(c);
        }
    }

    @Test
    void diagonalWalkThroughAllThreeAxesIsLipschitzContinuous() {
        BiomeGrid g = grid();
        double[] prev = new double[6];
        double[] cur = new double[6];
        int steps = 200000;
        g.sample(0.0, 0.0, 0.0, prev);
        for (int i = 1; i <= steps; i++) {
            double f = (double) i / steps;
            g.sample(f, f, f * 200.0, cur);
            double bound = 1.5 * range * (1.0 / steps / WIDTHS[0] + 1.0 / steps / WIDTHS[1]
                    + 200.0 / steps / WIDTHS[2]) + 1e-12;
            for (int p = 0; p < 6; p++) {
                assertTrue(Math.abs(cur[p] - prev[p]) <= bound, "Sprung bei f=" + f + " Parameter " + p);
            }
            System.arraycopy(cur, 0, prev, 0, 6);
        }
    }

    @Test
    void crossingABiomeBorderInTheWorldInterpolatesSmoothly() {
        BiomeGrid g = grid();
        int n = 11;
        float[] temperature = new float[n * n];
        float[] humidity = new float[n * n];
        for (int z = 0; z < n; z++) {
            for (int x = 0; x < n; x++) {
                temperature[z * n + x] = 0.2f + 0.06f * x;
                humidity[z * n + x] = 0.3f;
            }
        }
        BiomeGrid.ClimateMap map = new BiomeGrid.ClimateMap(n, n, 10.0, temperature, humidity);
        double[] prev = new double[6];
        double[] cur = new double[6];
        g.sampleWorld(map, 0.0, 50.0, 50.0, prev);
        double maxJump = 0.0;
        for (double x = 0.01; x <= 100.0; x += 0.01) {
            g.sampleWorld(map, x, 50.0, 50.0, cur);
            for (int p = 0; p < 6; p++) {
                maxJump = Math.max(maxJump, Math.abs(cur[p] - prev[p]));
            }
            System.arraycopy(cur, 0, prev, 0, 6);
        }
        // Temperaturgradient 0.006/m, Band 0.1 -> 16,7 m Übergang; max Steigung 1,5 * range / 16,7 m
        assertTrue(maxJump <= 1.5 * range / (0.1 / 0.006) * 0.01 + 1e-9, "max. Sprung je 1 cm: " + maxJump);
        assertTrue(maxJump > 0.0);
        double[] pure = new double[6];
        g.sampleWorld(map, 0.0, 50.0, 50.0, cur);
        g.sample(0.2, 0.3, 50.0, pure);
        assertArrayEquals(pure, cur, 1e-12);
    }

    @Test
    void dominantBiomeSwitchesAtTheBandCenter() {
        BiomeGrid g = grid();
        assertEquals(g.dominant(0.2, 0.2, 50.0), g.dominant(0.32, 0.2, 50.0));
        assertTrue(g.dominant(0.2, 0.2, 50.0) != g.dominant(0.34, 0.2, 50.0));
    }
}
