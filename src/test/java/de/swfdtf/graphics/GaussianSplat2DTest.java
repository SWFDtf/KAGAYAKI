package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GaussianSplat2DTest {

    @Test
    void anisotropicWeightFollowsRotatedEllipseAxes() {
        GaussianSplat2D splats = new GaussianSplat2D(1);
        splats.set(0, 0, 0, 2.0, 1.0, Math.PI / 2, 0, 1.0);
        assertEquals(1.0, splats.weightAt(0, 0, 0), 1e-12);
        assertEquals(Math.exp(-0.5), splats.weightAt(0, 0, 2.0), 1e-12);
        assertEquals(Math.exp(-2.0), splats.weightAt(0, 2.0, 0), 1e-12);
    }

    @Test
    void sortsBackToFrontByDepth() {
        GaussianSplat2D splats = new GaussianSplat2D(3);
        splats.set(0, 0, 0, 1, 1, 0, 1.0, 1.0);
        splats.set(1, 0, 0, 1, 1, 0, 3.0, 1.0);
        splats.set(2, 0, 0, 1, 1, 0, 2.0, 1.0);
        int[] order = splats.sortedBackToFront();
        assertEquals(1, order[0]);
        assertEquals(2, order[1]);
        assertEquals(0, order[2]);
    }

    @Test
    void compositeOfSingleCenteredSplatEqualsItsOpacity() {
        GaussianSplat2D splats = new GaussianSplat2D(1);
        splats.set(0, 5, 5, 3, 3, 0, 0, 0.5);
        assertEquals(0.5, splats.compositeAt(5, 5), 1e-12);
    }

    @Test
    void hundredThousandSplatsAreSortedCorrectly() {
        int n = 100_000;
        GaussianSplat2D splats = new GaussianSplat2D(n);
        double[] depths = new double[n];
        Random random = new Random(11);
        for (int i = 0; i < n; i++) {
            depths[i] = random.nextDouble();
            splats.set(i, random.nextDouble() * 1000, random.nextDouble() * 1000, 2 + random.nextDouble(),
                    1 + random.nextDouble(), random.nextDouble() * Math.PI, depths[i], random.nextDouble());
        }
        int[] order = splats.sortedBackToFront();
        assertEquals(n, order.length);
        for (int i = 1; i < order.length; i++) {
            assertTrue(depths[order[i - 1]] >= depths[order[i]], "Sortierung verletzt bei Position " + i);
        }
    }

    @Test
    void rejectsInvalidShapeAndOpacity() {
        GaussianSplat2D splats = new GaussianSplat2D(1);
        assertThrows(IllegalArgumentException.class, () -> splats.set(0, 0, 0, 0, 1, 0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> splats.set(0, 0, 0, 1, 1, 0, 0, 1.5));
    }
}
