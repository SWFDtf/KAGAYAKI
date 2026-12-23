package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemporalGiCacheTest {

    @Test
    void movingLightConvergesWithinFourFramesWithoutLingering() {
        TemporalGiCache cache = new TemporalGiCache(4, 1, 0.2, 0.25);
        for (int i = 0; i < 10; i++) {
            cache.accumulate(new double[] {1, 0, 0, 0});
        }
        double[] moved = {0, 0, 1, 0};
        for (int frame = 1; frame <= 4; frame++) {
            cache.accumulate(moved);
            assertTrue(Math.abs(cache.value(2, 0) - 1.0) < 0.01, "Ziel nicht konvergiert in Frame " + frame);
            assertEquals(0.0, cache.value(0, 0), 0.01, "Nachleuchten an alter Position in Frame " + frame);
        }
        assertEquals(14, cache.frameCount());
    }

    @Test
    void smallNoiseIsSmoothedByExponentialAccumulation() {
        int width = 10;
        int height = 10;
        TemporalGiCache cache = new TemporalGiCache(width, height, 0.2, 0.25);
        Random random = new Random(7);
        double truth = 0.5;
        for (int frame = 0; frame < 60; frame++) {
            double[] sample = new double[width * height];
            for (int i = 0; i < sample.length; i++) {
                sample[i] = truth + 0.05 * (random.nextDouble() * 2 - 1);
            }
            cache.accumulate(sample);
        }
        double error = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                error += Math.abs(cache.value(x, y) - truth);
            }
        }
        assertTrue(error / (width * height) < 0.02, "Mittlerer Fehler zu hoch: " + error);
    }

    @Test
    void rejectsWrongSampleLengthAndOutOfRangeAccess() {
        TemporalGiCache cache = new TemporalGiCache(2, 2, 0.5, 0.1);
        assertThrows(IllegalArgumentException.class,
                () -> cache.accumulate(new double[3]));
        assertThrows(IndexOutOfBoundsException.class, () -> cache.value(2, 0));
    }
}
