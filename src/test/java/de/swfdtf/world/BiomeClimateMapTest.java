package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Whittaker-Biom- und Voronoi-Klimakarte ({@code #4451}).
 */
class BiomeClimateMapTest {

    private static final BiomeClimateMap MAP = new BiomeClimateMap(4451L, 256.0, 0.2, 4096.0);

    @Test
    void blendWeightsSumToOneEverywhereAndAreContinuousAcrossBoundaries() {
        double[] a = new double[BiomeClimateMap.BIOME_COUNT];
        double[] b = new double[BiomeClimateMap.BIOME_COUNT];
        double step = 0.5;
        double maxJump = 0.0;
        int boundaryCrossings = 0;
        Set<BiomeClimateMap.Biome> seen = new HashSet<>();
        for (int line = 0; line < 60; line++) {
            double z = line * 137.3 - 3000.0;
            MAP.weights(-4000.0, z, a);
            BiomeClimateMap.Biome prev = MAP.dominant(-4000.0, z);
            for (double x = -4000.0 + step; x < 4000.0; x += step) {
                MAP.weights(x, z, b);
                double sum = 0.0;
                for (int i = 0; i < b.length; i++) {
                    sum += b[i];
                    maxJump = Math.max(maxJump, Math.abs(b[i] - a[i]));
                    assertTrue(b[i] >= 0.0 && b[i] <= 1.0);
                }
                assertEquals(1.0, sum, 1e-12);
                BiomeClimateMap.Biome now = MAP.dominant(x, z);
                if (now != prev) {
                    boundaryCrossings++;
                }
                seen.add(now);
                prev = now;
                double[] t = a;
                a = b;
                b = t;
            }
        }
        System.out.println("Biome: Grenzübergänge=" + boundaryCrossings + " Biome=" + seen.size()
                + " max. Gewichtssprung pro 0,5 m=" + maxJump);
        assertTrue(boundaryCrossings > 200, "Karte enthält viele Biomgrenzen");
        assertTrue(seen.size() >= 6, "mehrere Biome: " + seen);
        assertTrue(maxJump < 0.05, "abrupte Kante: " + maxJump);
    }

    @Test
    void noSeamsAtTileEdgesAndTransitionsActuallyBlendTwoBiomes() {
        double[] left = new double[BiomeClimateMap.BIOME_COUNT];
        double[] right = new double[BiomeClimateMap.BIOME_COUNT];
        double eps = 1e-6;
        double worst = 0.0;
        for (int tile = -64; tile <= 64; tile++) {
            for (int zi = 0; zi < 40; zi++) {
                double x = tile * 64.0;
                double z = zi * 31.7;
                MAP.weights(x - eps, z, left);
                MAP.weights(x + eps, z, right);
                for (int i = 0; i < left.length; i++) {
                    worst = Math.max(worst, Math.abs(left[i] - right[i]));
                }
                MAP.weights(z, x - eps, left);
                MAP.weights(z, x + eps, right);
                for (int i = 0; i < left.length; i++) {
                    worst = Math.max(worst, Math.abs(left[i] - right[i]));
                }
            }
        }
        assertTrue(worst < 1e-4, "Kachelkante sichtbar: " + worst);
        int blended = 0;
        double[] w = new double[BiomeClimateMap.BIOME_COUNT];
        for (int i = 0; i < 4000; i++) {
            MAP.weights(i * 3.1, i * 1.7, w);
            int significant = 0;
            for (double v : w) {
                if (v > 0.1) {
                    significant++;
                }
            }
            if (significant >= 2) {
                blended++;
            }
        }
        assertTrue(blended > 200, "sanfte Übergänge vorhanden: " + blended);
    }

    @Test
    void climateIsDeterministicAndWithinRange() {
        double[] c1 = MAP.climate(123.4, -567.8);
        double[] c2 = new BiomeClimateMap(4451L, 256.0, 0.2, 4096.0).climate(123.4, -567.8);
        for (int i = 0; i < 3; i++) {
            assertEquals(c1[i], c2[i], 0.0);
            assertTrue(c1[i] >= 0.0 && c1[i] <= 1.0);
        }
    }
}
