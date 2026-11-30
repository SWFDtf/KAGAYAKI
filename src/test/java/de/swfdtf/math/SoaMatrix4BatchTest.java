package de.swfdtf.math;

import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link SoaMatrix4Batch} ({@code #3448}).
 */
class SoaMatrix4BatchTest {

    private static final int COUNT = 100_000;

    private static Matrix4f randomMatrix(SplittableRandom rnd, int i) {
        if (i % 3 == 0) {
            // Affine Transformation (JOML wählt intern den Affin-Pfad).
            return new Matrix4f().translation((float) rnd.nextDouble(-1, 1), (float) rnd.nextDouble(-1, 1), 0.5f)
                    .rotateXYZ((float) rnd.nextDouble(-3, 3), (float) rnd.nextDouble(-3, 3),
                            (float) rnd.nextDouble(-3, 3))
                    .scale((float) rnd.nextDouble(0.5, 1.0));
        }
        float[] v = new float[16];
        for (int k = 0; k < 16; k++) {
            v[k] = (float) rnd.nextDouble(-1, 1);
        }
        return new Matrix4f().set(v);
    }

    /**
     * Akzeptanz {@code #3448}: 100 000 4×4-Produkte auf SoA-Arrays stimmen bit-nah ({@code eps < 1e-6}) mit
     * {@code JOML Matrix4f.mul()} überein.
     */
    @Test
    void hundredThousandProductsMatchJomlWithinOneMicro() {
        SplittableRandom rnd = new SplittableRandom(3448);
        SoaMatrix4Batch left = new SoaMatrix4Batch(COUNT);
        SoaMatrix4Batch right = new SoaMatrix4Batch(COUNT);
        SoaMatrix4Batch dest = new SoaMatrix4Batch(COUNT);
        Matrix4f[] ls = new Matrix4f[COUNT];
        Matrix4f[] rs = new Matrix4f[COUNT];
        for (int i = 0; i < COUNT; i++) {
            ls[i] = randomMatrix(rnd, i);
            rs[i] = randomMatrix(rnd, i / 2);
            left.set(i, ls[i]);
            right.set(i, rs[i]);
        }
        SoaMatrix4Batch.mul(left, right, dest, 0, COUNT);

        Matrix4f expected = new Matrix4f();
        Matrix4f actual = new Matrix4f();
        float[] e = new float[16];
        float[] a = new float[16];
        double maxError = 0;
        int bitIdentical = 0;
        for (int i = 0; i < COUNT; i++) {
            ls[i].mul(rs[i], expected).get(e);
            dest.get(i, actual).get(a);
            boolean same = true;
            for (int k = 0; k < 16; k++) {
                maxError = Math.max(maxError, Math.abs((double) e[k] - a[k]));
                same &= Float.floatToRawIntBits(e[k]) == Float.floatToRawIntBits(a[k]);
            }
            bitIdentical += same ? 1 : 0;
        }
        System.out.printf("#3448 100k SoA 4x4 products: max |error| = %.3e, bit-identical = %d%n",
                maxError, bitIdentical);
        assertTrue(maxError < 1e-6, "max error vs JOML must be < 1e-6, was " + maxError);
    }

    @Test
    void validatesAliasingAndRangeAndExposesComponents() {
        SoaMatrix4Batch a = new SoaMatrix4Batch(2);
        SoaMatrix4Batch b = new SoaMatrix4Batch(2);
        a.set(1, new Matrix4f().translation(4f, 5f, 6f));
        assertEquals(4f, a.component(3, 0)[1]);
        assertEquals(2, a.size());
        assertThrows(IllegalArgumentException.class, () -> SoaMatrix4Batch.mul(a, b, a, 0, 2));
        assertThrows(IndexOutOfBoundsException.class, () -> SoaMatrix4Batch.mul(a, b, new SoaMatrix4Batch(1), 0, 2));
        assertThrows(IllegalArgumentException.class, () -> new SoaMatrix4Batch(-1));
    }
}
