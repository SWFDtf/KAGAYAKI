package de.swfdtf.graphics;

import de.swfdtf.graphics.HiZPyramid.Convention;
import de.swfdtf.graphics.ReversedZDepth.DepthBuffer;
import de.swfdtf.graphics.ReversedZDepth.DepthMode;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1628}: Jeder Texel in Mip {@code k+1} entspricht exakt dem konservativen {@code min}/{@code max} der
 * Vorgänger-Texel (4 bei gerader Größe) — unter Reversed-Z ({@code min}) und klassischer Tiefe ({@code max})
 * verifiziert, auch für nicht-quadratische und ungerade Größen.
 */
class HiZPyramidTest {

    private static final float[][] TRIANGLES = {
            {-0.8f, -0.8f, -5f, 0.8f, -0.7f, -5f, 0.0f, 0.9f, -5f},
            {-0.5f, -0.2f, -3f, 0.9f, 0.1f, -4f, 0.3f, 0.8f, -2.5f},
            {-0.9f, 0.3f, -7f, -0.1f, 0.2f, -2f, -0.6f, 0.9f, -6f},
            {0.1f, -0.9f, -2f, 0.9f, -0.9f, -9f, 0.5f, -0.1f, -3f},
    };

    /** Rastert dieselbe Szene in Reversed-Z bzw. klassische Tiefe und liefert die Tiefenwerte. */
    private static float[] scene(DepthMode mode, int w, int h) {
        float[] proj = mode == DepthMode.REVERSED_FLOAT32
                ? ReversedZDepth.finiteProjection(60.0, (double) w / h, 0.5, 50.0)
                : ReversedZDepth.conventionalProjection(60.0, (double) w / h, 0.5, 50.0);
        DepthBuffer buffer = new DepthBuffer(w, h, mode);
        int id = 1;
        for (float[] t : TRIANGLES) {
            buffer.drawTriangle(proj, new float[]{t[0] * 3, t[1] * 3, t[2]}, new float[]{t[3] * 3, t[4] * 3, t[5]},
                    new float[]{t[6] * 3, t[7] * 3, t[8]}, id++);
        }
        float[] depth = new float[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                depth[y * w + x] = buffer.depth(x, y);
            }
        }
        return depth;
    }

    private static final int[][] SIZES = {{128, 64}, {100, 75}, {37, 61}, {256, 256}, {1, 9}, {5, 1}};

    @Test
    void everyMipTexelIsTheConservativeFarthestOfItsFourPredecessorsUnderReversedZ() {
        for (int[] size : SIZES) {
            float[] depth = scene(DepthMode.REVERSED_FLOAT32, size[0], size[1]);
            HiZPyramid pyramid = HiZPyramid.build(depth, size[0], size[1], Convention.REVERSED_Z);
            assertEquals(1, pyramid.width(pyramid.levels() - 1));
            assertEquals(1, pyramid.height(pyramid.levels() - 1));
            int checkedFour = 0;
            for (int k = 0; k + 1 < pyramid.levels(); k++) {
                int w = pyramid.width(k);
                int h = pyramid.height(k);
                assertEquals(Math.max(1, w / 2), pyramid.width(k + 1));
                assertEquals(Math.max(1, h / 2), pyramid.height(k + 1));
                for (int y = 0; y < pyramid.height(k + 1); y++) {
                    for (int x = 0; x < pyramid.width(k + 1); x++) {
                        boolean lastX = x == pyramid.width(k + 1) - 1;
                        boolean lastY = y == pyramid.height(k + 1) - 1;
                        int x1 = lastX ? w - 1 : 2 * x + 1;
                        int y1 = lastY ? h - 1 : 2 * y + 1;
                        float expected = Float.POSITIVE_INFINITY;
                        for (int yy = Math.min(2 * y, h - 1); yy <= y1; yy++) {
                            for (int xx = Math.min(2 * x, w - 1); xx <= x1; xx++) {
                                expected = Math.min(expected, pyramid.get(k, xx, yy));
                            }
                        }
                        assertEquals(expected, pyramid.get(k + 1, x, y), 0.0f, "Mip " + (k + 1) + " (" + x + "," + y
                                + ") " + size[0] + "x" + size[1]);
                        if (x1 - 2 * x == 1 && y1 - 2 * y == 1) {
                            checkedFour++;
                            float a = pyramid.get(k, 2 * x, 2 * y);
                            float b = pyramid.get(k, 2 * x + 1, 2 * y);
                            float c = pyramid.get(k, 2 * x, 2 * y + 1);
                            float d = pyramid.get(k, 2 * x + 1, 2 * y + 1);
                            assertEquals(Math.min(Math.min(a, b), Math.min(c, d)), pyramid.get(k + 1, x, y), 0.0f);
                        }
                    }
                }
            }
            assertTrue(checkedFour > 0 || size[0] == 1 || size[1] == 1 || size[0] == 5 || size[1] == 9,
                    "mindestens ein 2x2-Block geprüft");
        }
    }

    @Test
    void standardDepthUsesMaxAndTheConventionMatters() {
        float[] reversed = scene(DepthMode.REVERSED_FLOAT32, 128, 64);
        float[] standard = scene(DepthMode.CONVENTIONAL_FLOAT32, 128, 64);
        HiZPyramid maxPyramid = HiZPyramid.build(standard, 128, 64, Convention.STANDARD);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
                float expected = Math.max(Math.max(standard[2 * y * 128 + 2 * x], standard[2 * y * 128 + 2 * x + 1]),
                        Math.max(standard[(2 * y + 1) * 128 + 2 * x], standard[(2 * y + 1) * 128 + 2 * x + 1]));
                assertEquals(expected, maxPyramid.get(1, x, y), 0.0f);
            }
        }
        // Falsche Konvention (max auf Reversed-Z) ist NICHT konservativ: weicht auf Mip 1 ab.
        HiZPyramid wrong = HiZPyramid.build(reversed, 128, 64, Convention.STANDARD);
        HiZPyramid right = HiZPyramid.build(reversed, 128, 64, Convention.REVERSED_Z);
        int differing = 0;
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
                if (wrong.get(1, x, y) != right.get(1, x, y)) {
                    differing++;
                    assertTrue(wrong.get(1, x, y) > right.get(1, x, y), "max liegt näher als der Fernwert");
                }
            }
        }
        assertNotEquals(0, differing, "Konvention muss einen Unterschied machen");
    }

    @Test
    void everyMipTexelIsFarthestOfItsWholeFullResolutionFootprint() {
        int w = 100;
        int h = 75;
        float[] depth = scene(DepthMode.REVERSED_FLOAT32, w, h);
        HiZPyramid pyramid = HiZPyramid.build(depth, w, h, Convention.REVERSED_Z);
        Random random = new Random(1628L);
        for (int i = 0; i < 4000; i++) {
            int x = random.nextInt(w);
            int y = random.nextInt(h);
            int px = x;
            int py = y;
            for (int k = 1; k < pyramid.levels(); k++) {
                px = Math.min(px / 2, pyramid.width(k) - 1);
                py = Math.min(py / 2, pyramid.height(k) - 1);
                assertTrue(pyramid.get(k, px, py) <= depth[y * w + x],
                        "Mip " + k + " ist hinter (<=) jedem überdeckten Texel");
            }
        }
        // Das 1x1-Mip ist der fernste Wert des ganzen Bildes.
        float far = Float.POSITIVE_INFINITY;
        for (float d : depth) {
            far = Math.min(far, d);
        }
        assertEquals(far, pyramid.get(pyramid.levels() - 1, 0, 0), 0.0f);
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> HiZPyramid.build(new float[3], 2, 2, Convention.REVERSED_Z));
        assertThrows(IllegalArgumentException.class,
                () -> HiZPyramid.build(new float[0], 0, 0, Convention.STANDARD));
        assertTrue(Convention.REVERSED_Z.isBehind(0.1f, 0.5f));
        assertTrue(Convention.STANDARD.isBehind(0.9f, 0.5f));
    }
}
