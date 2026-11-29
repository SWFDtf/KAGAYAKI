package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link JumpFloodSDF2D} ({@code #1427}).
 */
class JumpFloodSDF2DTest {

    private static final int SIZE = 1024;

    /** Prozedurale Szene aus Licht-Occludern (Kreise, Rechtecke) und dünnen Kollisions-Sprites. */
    private static byte[] occluderScene(int size, long seed) {
        byte[] mask = new byte[size * size];
        SplittableRandom rnd = new SplittableRandom(seed);
        for (int c = 0; c < 40; c++) {
            int cx = rnd.nextInt(size);
            int cy = rnd.nextInt(size);
            int r = 3 + rnd.nextInt(60);
            for (int y = Math.max(0, cy - r); y < Math.min(size, cy + r + 1); y++) {
                for (int x = Math.max(0, cx - r); x < Math.min(size, cx + r + 1); x++) {
                    if ((x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r) {
                        mask[y * size + x] = 1;
                    }
                }
            }
        }
        for (int c = 0; c < 30; c++) {
            int x0 = rnd.nextInt(size);
            int y0 = rnd.nextInt(size);
            int w = 1 + rnd.nextInt(120);
            int h = 1 + rnd.nextInt(120);
            for (int y = y0; y < Math.min(size, y0 + h); y++) {
                for (int x = x0; x < Math.min(size, x0 + w); x++) {
                    mask[y * size + x] = 1;
                }
            }
        }
        // Einzelne Pixel (kleine Kollisions-Sprites) — der härteste Fall für Jump-Flooding.
        for (int c = 0; c < 200; c++) {
            mask[rnd.nextInt(size * size)] = 1;
        }
        // Einige Löcher in großen Occludern (Innenränder).
        for (int c = 0; c < 200; c++) {
            mask[rnd.nextInt(size * size)] = 0;
        }
        return mask;
    }

    @Test
    void maxErrorAgainstExactReferenceOn1024SquaredIsAtMostOnePixel() {
        byte[] mask = occluderScene(SIZE, 0x1427L);
        JumpFloodSDF2D jfa = new JumpFloodSDF2D(SIZE, SIZE);
        float[] approx = jfa.compute(mask, null);
        float[] exact = JumpFloodSDF2D.exactSignedDistance(mask, SIZE, SIZE);

        double maxError = 0.0;
        long wrong = 0;
        for (int i = 0; i < exact.length; i++) {
            double err = Math.abs(approx[i] - exact[i]);
            maxError = Math.max(maxError, err);
            if (err > 1e-4) {
                wrong++;
            }
            assertEquals(Math.signum(exact[i]), Math.signum(approx[i]), "Vorzeichen an Index " + i);
        }
        System.out.printf("[#1427] JFA 1024^2: Passes=%d, maxFehler=%.4f px, abweichende Pixel=%d%n",
                jfa.lastPassCount(), maxError, wrong);
        assertTrue(maxError <= 1.0, "maximaler Distanzfehler " + maxError + " px > 1,0 px");
        assertEquals(13, jfa.lastPassCount(), 
                "O(log N): 1 Vorpass + log2(1024) = 10 Sprung-Passes + 2 Korrekturpasses");
    }

    @Test
    void exactReferenceMatchesBruteForceOnSampledPixels() {
        byte[] mask = occluderScene(SIZE, 0x1427L);
        float[] exact = JumpFloodSDF2D.exactSignedDistance(mask, SIZE, SIZE);
        List<Integer> inside = new ArrayList<>();
        List<Integer> outside = new ArrayList<>();
        for (int i = 0; i < mask.length; i++) {
            (mask[i] != 0 ? inside : outside).add(i);
        }
        int[] in = inside.stream().mapToInt(Integer::intValue).toArray();
        int[] out = outside.stream().mapToInt(Integer::intValue).toArray();
        SplittableRandom rnd = new SplittableRandom(7);
        for (int s = 0; s < 64; s++) {
            int p = rnd.nextInt(mask.length);
            int px = p % SIZE;
            int py = p / SIZE;
            int[] targets = mask[p] != 0 ? out : in;
            long best = Long.MAX_VALUE;
            for (int q : targets) {
                long dx = q % SIZE - px;
                long dy = q / SIZE - py;
                best = Math.min(best, dx * dx + dy * dy);
            }
            double brute = Math.sqrt(best) * (mask[p] != 0 ? -1 : 1);
            assertEquals(brute, exact[p], 1e-3, "Brute-Force-Abgleich an Pixel " + px + "," + py);
        }
    }

    @Test
    void passCountIsLogarithmicAndBuffersAreReusable() {
        assertEquals(4, JumpFloodSDF2D.passCount(2, 2));
        assertEquals(11, JumpFloodSDF2D.passCount(256, 100));
        assertEquals(14, JumpFloodSDF2D.passCount(1025, 3));
        int[] steps = new int[13];
        for (int p = 0; p < 13; p++) {
            steps[p] = JumpFloodSDF2D.stepOfPass(p, 13);
        }
        assertTrue(Arrays.equals(new int[]{1, 512, 256, 128, 64, 32, 16, 8, 4, 2, 1, 2, 1}, steps));
        JumpFloodSDF2D jfa = new JumpFloodSDF2D(64, 32);
        byte[] mask = new byte[64 * 32];
        mask[10 * 64 + 20] = 1;
        float[] out = new float[mask.length];
        float[] first = jfa.compute(mask, out).clone();
        float[] second = jfa.compute(mask, out);
        assertTrue(Arrays.equals(first, second));
        assertEquals(-1.0f, out[10 * 64 + 20], 0.0f);
        assertEquals(5.0f, out[(10 + 3) * 64 + 20 + 4], 1e-6f);
        assertThrows(IllegalArgumentException.class, () -> jfa.compute(new byte[3], null));
        byte[] empty = new byte[64 * 32];
        assertEquals(96.0f, jfa.compute(empty, null)[0], 0.0f, "ohne Occluder: Abstand = w + h");
    }
}
