package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link AutoExposurePass} ({@code #1434}): Sprung von dunkler Höhle auf gleißenden Schnee konvergiert
 * innerhalb 1,2 s glatt auf Ziel-EV ±0,05.
 */
class AutoExposurePassTest {

    private static final int PIXELS = 64 * 64;

    /** Szene mit log-gleichverteilter Luminanz um {@code median} (±{@code spreadEv} EV), Grauwerte. */
    private static float[] scene(double median, double spreadEv, long seed) {
        Random rnd = new Random(seed);
        float[] rgb = new float[PIXELS * 3];
        for (int i = 0; i < PIXELS; i++) {
            double lum = median * Math.pow(2.0, (rnd.nextDouble() * 2 - 1) * spreadEv);
            rgb[i * 3] = (float) lum;
            rgb[i * 3 + 1] = (float) lum;
            rgb[i * 3 + 2] = (float) lum;
        }
        return rgb;
    }

    /** Wahres Ziel: mittlere {@code log2(L)} − {@code log2(0,18)} (ohne Histogramm-Quantisierung). */
    private static double trueTargetEv(float[] rgb) {
        double sum = 0;
        for (int i = 0; i < PIXELS; i++) {
            sum += Math.log(AutoExposurePass.luminance(rgb[i * 3], rgb[i * 3 + 1], rgb[i * 3 + 2])) / Math.log(2);
        }
        return sum / PIXELS - Math.log(0.18) / Math.log(2);
    }

    @Test
    void histogramHas256BinsAndCountsEveryPixel() {
        AutoExposurePass p = new AutoExposurePass();
        float[] rgb = scene(0.5, 3, 1);
        int[] hist = p.buildHistogram(rgb, 3, PIXELS);
        assertEquals(256, hist.length);
        long total = 0;
        for (int c : hist) {
            total += c;
        }
        assertEquals(PIXELS, total);
        assertEquals(0, p.binOf(0.0), "Schwarz in Bin 0");
        assertEquals(0, p.binOf(1e-12));
        assertEquals(1, p.binOf(Math.pow(2, p.minEv() - 1)), "unterhalb des Bereichs: unterstes Nutz-Bin");
        assertEquals(255, p.binOf(Math.pow(2, p.maxEv() + 3)), "oberhalb des Bereichs: oberstes Bin");
        float[] rgba = {1f, 1f, 1f, 0.3f, 0f, 0f, 0f, 1f};
        int[] h2 = p.buildHistogram(rgba, 4, 2);
        assertEquals(1, h2[0]);
        assertEquals(1, h2[p.binOf(1.0)]);
        assertTrue(Math.abs(p.binCenterEv(p.binOf(1.0))) < 0.05, "Bin-Mitte von L=1 nahe 0 EV");
    }

    @Test
    void measuredTargetMatchesGroundTruthWithinBinResolution() {
        AutoExposurePass p = new AutoExposurePass();
        for (double median : new double[]{0.01, 0.05, 0.18, 2, 20, 60}) {
            float[] rgb = scene(median, 1.5, 7);
            double measured = p.targetEvOf(p.buildHistogram(rgb, 3, PIXELS));
            assertEquals(trueTargetEv(rgb), measured, 0.02, "Messung = Wahrheit, Median " + median);
        }
    }

    /** Simuliert den Sprung und liefert den EV-Verlauf je Frame (mit Iterationsgrenze). */
    private static double[] simulateJump(AutoExposurePass p, int[] histBefore, int[] histAfter, double fps,
                                         double seconds) {
        double dt = 1.0 / fps;
        for (int i = 0; i < 600; i++) {
            p.update(histBefore, dt);
        }
        int frames = (int) Math.round(seconds * fps);
        double[] ev = new double[frames + 1];
        ev[0] = p.currentEv();
        for (int f = 1; f <= frames; f++) {
            ev[f] = p.update(histAfter, dt);
        }
        return ev;
    }

    @Test
    void caveToSnowConvergesWithinOnePointTwoSecondsSmoothlyForAnyFrameRate() {
        float[] cave = scene(0.012, 1.0, 11);
        float[] snow = scene(24.0, 0.8, 12);
        double truth = trueTargetEv(snow);
        double jump = truth - trueTargetEv(cave);
        assertTrue(jump > 10, "Sprung über 10 EV: " + jump);
        for (double fps : new double[]{30, 60, 144}) {
            AutoExposurePass p = new AutoExposurePass();
            int[] hCave = p.buildHistogram(cave, 3, PIXELS);
            int[] hSnow = p.buildHistogram(snow, 3, PIXELS);
            double[] ev = simulateJump(p, hCave, hSnow, fps, 1.2);
            double finalError = Math.abs(ev[ev.length - 1] - truth);
            assertTrue(finalError <= 0.05, "nach 1,2 s innerhalb ±0,05 EV (" + fps + " fps): " + finalError);
            double maxStep = 0;
            double prevStep = Double.POSITIVE_INFINITY;
            for (int f = 1; f < ev.length; f++) {
                double step = ev[f] - ev[f - 1];
                assertTrue(step >= -1e-12, "monoton steigend, kein Zurückschwingen");
                assertTrue(ev[f] <= truth + 0.05, "kein Überschwingen über das Ziel");
                assertTrue(step <= prevStep + 1e-9, "Schrittweite nimmt stetig ab (glatt, kein Ruck)");
                prevStep = step;
                maxStep = Math.max(maxStep, step);
            }
            System.out.printf("[#1434] %3.0f fps: Sprung %.2f EV, Restfehler nach 1,2 s %.5f EV, "
                    + "größter Frameschritt %.3f EV%n", fps, jump, finalError, maxStep);
        }
    }

    @Test
    void convergenceReachesTheBandBeforeOnePointTwoSeconds() {
        AutoExposurePass p = new AutoExposurePass();
        float[] cave = scene(0.012, 1.0, 21);
        float[] snow = scene(24.0, 0.8, 22);
        double truth = trueTargetEv(snow);
        double[] ev = simulateJump(p, p.buildHistogram(cave, 3, PIXELS), p.buildHistogram(snow, 3, PIXELS), 60, 1.2);
        int enter = -1;
        for (int f = 0; f < ev.length && enter < 0; f++) {
            if (Math.abs(ev[f] - truth) <= 0.05) {
                enter = f;
            }
        }
        assertTrue(enter > 0 && enter <= 72, "Band ±0,05 erreicht in " + enter + " Frames");
        for (int f = enter; f < ev.length; f++) {
            assertTrue(Math.abs(ev[f] - truth) <= 0.05, "bleibt im Band");
        }
    }

    @Test
    void darkeningIsSlowerAndStillConverges() {
        AutoExposurePass p = new AutoExposurePass();
        float[] cave = scene(0.012, 1.0, 31);
        float[] snow = scene(24.0, 0.8, 32);
        double truth = trueTargetEv(cave);
        double[] ev = simulateJump(p, p.buildHistogram(snow, 3, PIXELS), p.buildHistogram(cave, 3, PIXELS), 60, 4);
        assertTrue(Math.abs(ev[ev.length - 1] - truth) <= 0.05);
        double up = Math.abs(ev[72] - truth);
        assertTrue(up > 0.05, "Abdunkeln adaptiert langsamer als Aufhellen: " + up);
    }

    @Test
    void exposureMultiplierMapsTheAverageToMiddleGrayAndTrimmingIgnoresHighlights() {
        AutoExposurePass p = new AutoExposurePass();
        float[] rgb = scene(3.0, 0.5, 41);
        int[] hist = p.buildHistogram(rgb, 3, PIXELS);
        p.update(hist, 1.0);
        double avg = Math.pow(2, p.averageLogLuminanceEv(hist));
        assertEquals(0.18, avg * p.exposureMultiplier(), 0.18 * 0.01);

        float[] spiky = scene(1.0, 0.3, 42);
        for (int i = 0; i < PIXELS / 10; i++) {
            spiky[i * 3] = 1000f;
            spiky[i * 3 + 1] = 1000f;
            spiky[i * 3 + 2] = 1000f;
        }
        AutoExposurePass plain = new AutoExposurePass();
        AutoExposurePass trimmed = new AutoExposurePass(-9, 9, 8, 4, 0.0, 0.85, 0.0);
        int[] hs = plain.buildHistogram(spiky, 3, PIXELS);
        assertTrue(plain.targetEvOf(hs) - trimmed.targetEvOf(hs) > 0.3, "Beschneidung ignoriert helle Ausreißer");
        AutoExposurePass comp = new AutoExposurePass(-9, 9, 8, 4, 0.0, 1.0, 1.5);
        assertEquals(1.5, comp.targetEvOf(hs) - plain.targetEvOf(hs), 1e-9);
    }

    @Test
    void invalidConfigurationIsRejectedAndShadersDeclareTheHistogram() {
        assertThrows(IllegalArgumentException.class, () -> new AutoExposurePass(5, 5, 1, 1, 0, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new AutoExposurePass(-9, 9, 0, 1, 0, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new AutoExposurePass(-9, 9, 1, 1, 0.9, 0.5, 0));
        assertTrue(AutoExposurePass.HISTOGRAM_COMPUTE_GLSL.contains("#version 430")
                && AutoExposurePass.HISTOGRAM_COMPUTE_GLSL.contains("uint bins[256]")
                && AutoExposurePass.HISTOGRAM_COMPUTE_GLSL.contains("atomicAdd"));
        assertTrue(AutoExposurePass.HISTOGRAM_POINT_VERTEX_GLSL.contains("gl_VertexID"));
    }
}
