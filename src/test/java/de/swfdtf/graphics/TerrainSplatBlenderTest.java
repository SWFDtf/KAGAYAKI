package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der Height-Blending-Referenz ({@code #3835}): normierte Gewichte, Höhen-Sortierung und scharfe
 * Stein-auf-Gras-Übergänge im Gegensatz zu linearem Alpha-Blending.
 */
class TerrainSplatBlenderTest {

    private static float[] splat(float... values) {
        float[] s = new float[8];
        System.arraycopy(values, 0, s, 0, values.length);
        return s;
    }

    @Test
    void weightsAreNormalisedAndZeroSplatLayersNeverContribute() {
        Random rnd = new Random(3835);
        for (int n = 0; n < 2000; n++) {
            float[] s = new float[8];
            float[] h = new float[8];
            for (int i = 0; i < 8; i++) {
                s[i] = rnd.nextInt(3) == 0 ? 0f : rnd.nextFloat();
                h[i] = rnd.nextFloat();
            }
            float[] w = TerrainSplatBlender.blendWeights(s, h, 0.05f + rnd.nextFloat() * 0.3f);
            float sum = 0f;
            for (int i = 0; i < 8; i++) {
                sum += w[i];
                if (s[i] <= TerrainSplatBlender.MIN_WEIGHT) {
                    assertEquals(0f, w[i], "Schicht ohne Splat-Gewicht trägt bei");
                }
            }
            if (sum > 0f) {
                assertEquals(1.0, sum, 1e-5);
            }
        }
        assertArrayEquals(new float[8], TerrainSplatBlender.blendWeights(new float[8], new float[8], 0.2f));
        assertArrayEquals(new float[] {0, 0, 1f, 0, 0, 0, 0, 0},
                TerrainSplatBlender.blendWeights(splat(0, 0, 0.003f), new float[8], 0.2f));
    }

    @Test
    void tallerMaterialHeightWinsAtEqualSplatWeightAndSortingIsStable() {
        float[] h = {0.2f, 0.7f, 0.5f, 0, 0, 0, 0, 0};
        float[] w = TerrainSplatBlender.blendWeights(splat(1, 1, 1), h, 0.1f);
        assertEquals(1f, w[1], 1e-6f, "höchste Schicht gewinnt vollständig");
        assertEquals(0f, w[0], 0f);
        assertEquals(0f, w[2], 0f);
        // Reihenfolge der Schichten spielt keine Rolle: Permutation der Eingabe permutiert die Ausgabe.
        float[] h2 = {0.5f, 0.2f, 0.7f, 0, 0, 0, 0, 0};
        float[] w2 = TerrainSplatBlender.blendWeights(splat(1, 1, 1), h2, 0.1f);
        assertEquals(1f, w2[2], 1e-6f);
        assertThrows(IllegalArgumentException.class, () -> TerrainSplatBlender.blendWeights(new float[7], h, 0.1f));
        assertThrows(IllegalArgumentException.class, () -> TerrainSplatBlender.blendWeights(splat(1), h, -1f));
    }

    @Test
    void stoneOnGrassTransitionIsSharpComparedToLinearAlphaBlending() {
        float[] height = {0.30f, 0.60f, 0, 0, 0, 0, 0, 0};
        int steps = 1000;
        int sharp = 0;
        int linear = 0;
        for (int i = 1; i < steps; i++) {
            float stone = i / (float) steps;
            float[] w = TerrainSplatBlender.blendWeights(splat(1f - stone, stone), height, 0.15f);
            if (w[1] > 0.1f && w[1] < 0.9f) {
                sharp++;
            }
            if (stone > 0.1f && stone < 0.9f) {
                linear++;
            }
        }
        System.out.printf("[#3835] Übergangsbreite Height-Blending %.1f %% vs. Alpha %.1f %% der Rampe%n",
                sharp / 10.0, linear / 10.0);
        assertTrue(sharp < 0.2 * steps, "Übergang nicht scharf: " + sharp);
        assertTrue(linear > 0.75 * steps);
    }
}
