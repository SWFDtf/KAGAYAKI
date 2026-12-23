package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1155}: 1 000 Punkte mit konstantem Radius haben kein Paar unterhalb des Mindestabstands. */
class PoissonDiscConstantRadiusTest {

    @Test
    void thousandPointsKeepMinimumDistanceForConstantRadius() {
        float r = 1.0f;
        float[] xy = new float[2 * 1000];
        float[] radius = new float[1000];
        int n = new PoissonDiscSampler(2024L, 30).sample2D(100f, 100f, r, r, (x, y) -> r, 1000, xy, radius);
        assertEquals(1000, n);
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                float dx = xy[2 * i] - xy[2 * j];
                float dy = xy[2 * i + 1] - xy[2 * j + 1];
                assertTrue(dx * dx + dy * dy >= r * r, "pair " + i + "," + j + " closer than r");
            }
        }
    }
}
