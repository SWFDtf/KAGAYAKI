package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1647}: Übergang von heller Schneelandschaft in dunkle Höhle regelt die Belichtung exponentiell über
 * {@code adaptSpeed} ohne Übersteuerung.
 */
class HdrAutoExposurePipelineTest {

    private static final int PIXELS = 64 * 64;
    private static final double DT = 1.0 / 60.0;

    /** Szene mit log-gleichverteilter Luminanz um {@code mean} (±1 EV), grau. */
    private static float[] scene(double mean, long seed) {
        Random random = new Random(seed);
        float[] rgb = new float[PIXELS * 3];
        for (int i = 0; i < PIXELS; i++) {
            float l = (float) (mean * Math.pow(2.0, random.nextDouble() * 2.0 - 1.0));
            rgb[i * 3] = l;
            rgb[i * 3 + 1] = l;
            rgb[i * 3 + 2] = l;
        }
        return rgb;
    }

    @Test
    void histogramHasSixtyFourBinsAndCountsEveryPixelOnce() {
        HdrAutoExposurePipeline pipe = new HdrAutoExposurePipeline(-9, 9, 2.0);
        float[] rgb = scene(1.0, 1);
        rgb[0] = 0f;
        rgb[1] = 0f;
        rgb[2] = 0f;
        int[] hist = pipe.buildHistogram(rgb, 3, PIXELS);
        assertEquals(64, hist.length);
        assertEquals(1, hist[0], "schwarzes Pixel in Bin 0");
        int sum = 0;
        for (int c : hist) {
            sum += c;
        }
        assertEquals(PIXELS, sum);
        assertEquals(0, pipe.binOf(0.0));
        assertEquals(1, pipe.binOf(1e-6), "unterhalb des Bereichs: erstes Log-Bin");
        assertEquals(63, pipe.binOf(1e6), "oberhalb des Bereichs: letztes Bin");
    }

    @Test
    void snowToCaveAdaptsExponentiallyWithAdaptSpeedAndWithoutOvershoot() {
        double adaptSpeed = 2.5;
        HdrAutoExposurePipeline pipe = new HdrAutoExposurePipeline(-9, 9, adaptSpeed);
        float[] snow = scene(6.0, 1);
        float[] cave = scene(0.01, 2);
        pipe.adapt(snow, 3, PIXELS, DT);
        double evSnow = pipe.currentEv();
        assertEquals(pipe.targetEv(), evSnow, 1e-12, "erster Frame springt auf das Ziel");

        pipe.adapt(cave, 3, PIXELS, DT);
        double evCave = pipe.targetEv();
        assertTrue(evSnow - evCave > 8.0, "Hell-Dunkel-Sprung: " + (evSnow - evCave) + " EV");
        double initialGap = evSnow - evCave;

        double previous = pipe.currentEv();
        int frames = (int) (5.0 / adaptSpeed / DT);
        double fitted = 0;
        int fits = 0;
        for (int i = 1; i <= frames; i++) {
            double ev = pipe.adapt(cave, 3, PIXELS, DT);
            assertTrue(ev <= previous + 1e-12, "EV sinkt monoton");
            assertTrue(ev >= evCave - 1e-12, "kein Überschwingen unter den Ziel-EV");
            // Abstand zum Ziel folgt gap0 * exp(-adaptSpeed * t) (ein Frame wurde bereits oben verbraucht)
            double expected = initialGap * Math.exp(-adaptSpeed * (i + 1) * DT);
            assertEquals(expected, ev - evCave, 1e-9 + 1e-6 * expected, "exponentieller Verlauf, Frame " + i);
            if (ev - evCave > 1e-3) {
                fitted += -Math.log((ev - evCave) / initialGap) / ((i + 1) * DT);
                fits++;
            }
            previous = ev;
        }
        assertEquals(adaptSpeed, fitted / fits, 1e-6, "gefittete Rate = adaptSpeed");
        assertEquals(evCave, pipe.currentEv(), initialGap * Math.exp(-5.0), "nach 5 Zeitkonstanten am Ziel");
    }

    @Test
    void doubleSpeedHalvesTheTimeToTheSameGapAndFrameRateDoesNotMatter() {
        float[] snow = scene(6.0, 3);
        float[] cave = scene(0.01, 4);
        HdrAutoExposurePipeline slow = new HdrAutoExposurePipeline(-9, 9, 1.0);
        HdrAutoExposurePipeline fast = new HdrAutoExposurePipeline(-9, 9, 2.0);
        HdrAutoExposurePipeline fineStep = new HdrAutoExposurePipeline(-9, 9, 1.0);
        for (HdrAutoExposurePipeline p : new HdrAutoExposurePipeline[]{slow, fast, fineStep}) {
            p.adapt(snow, 3, PIXELS, DT);
        }
        for (int i = 0; i < 60; i++) {
            slow.adapt(cave, 3, PIXELS, 1.0 / 30.0);
        }
        for (int i = 0; i < 30; i++) {
            fast.adapt(cave, 3, PIXELS, 1.0 / 30.0);
        }
        for (int i = 0; i < 240; i++) {
            fineStep.adapt(cave, 3, PIXELS, 1.0 / 120.0);
        }
        assertEquals(slow.currentEv(), fast.currentEv(), 1e-9, "2 s bei Rate 1 = 1 s bei Rate 2");
        assertEquals(slow.currentEv(), fineStep.currentEv(), 1e-9, "framerate-unabhängig");
    }

    @Test
    void agxOutputNeverClipsDuringTheTransitionAndEndsAtMidGray() {
        HdrAutoExposurePipeline pipe = new HdrAutoExposurePipeline(-9, 9, 3.0);
        float[] snow = scene(6.0, 5);
        float[] cave = scene(0.01, 6);
        pipe.adapt(snow, 3, PIXELS, DT);
        double maxOut = 0;
        double lastMean = 0;
        for (int frame = 0; frame < 300; frame++) {
            pipe.adapt(cave, 3, PIXELS, DT);
            double sum = 0;
            int clipped = 0;
            for (int i = 0; i < PIXELS; i++) {
                double[] out = pipe.toneMap(cave[i * 3], cave[i * 3 + 1], cave[i * 3 + 2]);
                for (double c : out) {
                    assertTrue(c >= 0.0 && c <= 1.0, "SDR-Wert im Bereich: " + c);
                    maxOut = Math.max(maxOut, c);
                    if (c > 0.98) {
                        clipped++;
                    }
                }
                sum += out[1];
            }
            assertEquals(0, clipped, "keine übersteuerten Pixel in Frame " + frame);
            lastMean = sum / PIXELS;
        }
        assertTrue(maxOut < 0.98, "Maximum " + maxOut);
        assertTrue(lastMean > 0.2 && lastMean < 0.6, "adaptiertes Bild nahe Mittelgrau: " + lastMean);
    }

    @Test
    void rejectsInvalidConfiguration() {
        assertThrows(IllegalArgumentException.class, () -> new HdrAutoExposurePipeline(5, 5, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new HdrAutoExposurePipeline(-9, 9, 0.0));
    }
}
