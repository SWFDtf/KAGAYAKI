package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die sample-akkurate Stem-Clock mit Sub-Sample-PLL-Driftkorrektur ({@code #2023}).
 */
class StemClockTest {

    private static final int MASTER = 48_000;
    private static final int BLOCK = 256;
    private static final int[] NATIVE_RATES = {48_000, 44_100, 48_000, 44_100, 48_000, 48_000, 44_100, 48_000};
    private static final double[] SKEW_PPM = {80, -60, 35, -120, 15, 0, 100, -90};

    @Test
    void lagrangeInterpolationIsSubSampleAccurate() {
        float[] sine = new float[4800];
        double w = 2.0 * Math.PI * 1000.0 / MASTER;
        for (int i = 0; i < sine.length; i++) {
            sine[i] = (float) Math.sin(w * i);
        }
        double maxErr = 0.0;
        for (double pos = 10.0; pos < 4700.0; pos += 0.137) {
            double err = Math.abs(LagrangeResampler.sample(sine, pos, true) - Math.sin(w * pos));
            maxErr = Math.max(maxErr, err);
        }
        assertTrue(maxErr < 2.0e-3, "cubic Lagrange error " + maxErr);
        assertEquals(sine[123], LagrangeResampler.sample(sine, 123.0, false), 1e-7);
        assertEquals(1.5, StemClock.fixed32ToSamples((1L << 32) + (1L << 31)), 1e-12);
    }

    /**
     * Akzeptanz {@code #2023}: 8 parallele Stems (gemischt 44,1/48 kHz, Taktabweichungen −120…+100 ppm,
     * ±0,01 Sample Messjitter) bleiben über 30 Minuten (337.500 Blöcke) unter 0,25 Samples Phasenversatz.
     */
    @Test
    void eightStemsStayPhaseLockedBelowQuarterSampleForThirtyMinutes() {
        StemClock clock = new StemClock(MASTER, BLOCK);
        SimulatedStemSource[] stems = new SimulatedStemSource[8];
        for (int i = 0; i < 8; i++) {
            stems[i] = new SimulatedStemSource(null, NATIVE_RATES[i], MASTER, SKEW_PPM[i], 0.01, 42 + i);
            clock.addStem("stem" + i, stems[i]);
        }
        long blocks = 30L * 60L * MASTER / BLOCK;
        double maxSpread = 0.0;
        double maxAbs = 0.0;
        double[] err = new double[8];
        for (long b = 0; b < blocks; b++) {
            for (SimulatedStemSource s : stems) {
                s.advance(BLOCK);
            }
            clock.update();
            double lo = Double.MAX_VALUE;
            double hi = -Double.MAX_VALUE;
            for (int i = 0; i < 8; i++) {
                double expected = (double) clock.masterFrames() * NATIVE_RATES[i] / MASTER;
                err[i] = (stems[i].truePosition() - expected) * MASTER / NATIVE_RATES[i];
                lo = Math.min(lo, err[i]);
                hi = Math.max(hi, err[i]);
                maxAbs = Math.max(maxAbs, Math.abs(err[i]));
            }
            maxSpread = Math.max(maxSpread, hi - lo);
        }
        assertEquals(blocks * BLOCK, clock.masterFrames());
        assertTrue(maxSpread < 0.25, "max phase spread between stems " + maxSpread + " samples");
        assertTrue(maxAbs < 0.25, "max phase error vs master " + maxAbs + " samples");
        assertTrue(clock.maxAbsPhaseError() < 0.25, "measured error " + clock.maxAbsPhaseError());
        for (SimulatedStemSource s : stems) {
            double ppm = Math.abs(s.rateCorrection() - 1.0) * 1e6;
            assertTrue(ppm <= clock.maxCorrectionPpm() + 1e-9, "micro adjustment within bound: " + ppm);
        }
        // Ohne Regelung wäre der Versatz nach 30 min bei 120 ppm über 10.000 Samples.
        assertTrue(120e-6 * blocks * BLOCK > 10_000);
    }

    @Test
    void renderedStemsStayAudiblyAligned() {
        StemClock clock = new StemClock(MASTER, BLOCK);
        SimulatedStemSource[] stems = new SimulatedStemSource[8];
        for (int i = 0; i < 8; i++) {
            int rate = NATIVE_RATES[i];
            float[] content = new float[rate * 2];
            for (int k = 0; k < content.length; k++) {
                content[k] = (float) (0.5 * Math.sin(2.0 * Math.PI * 220.0 * k / rate));
            }
            stems[i] = new SimulatedStemSource(content, rate, MASTER, SKEW_PPM[i], 0.0, i);
            clock.addStem("stem" + i, stems[i]);
        }
        float[][] out = new float[8][BLOCK];
        double maxDiff = 0.0;
        for (int b = 0; b < 10 * MASTER / BLOCK; b++) {
            for (int i = 0; i < 8; i++) {
                stems[i].render(out[i], BLOCK);
            }
            clock.update();
            for (int i = 1; i < 8; i++) {
                for (int k = 0; k < BLOCK; k++) {
                    maxDiff = Math.max(maxDiff, Math.abs(out[i][k] - out[0][k]));
                }
            }
        }
        // 0,25 Samples Versatz bei 220 Hz / 0,5 Amplitude ≙ höchstens ≈ 0,0036 Abweichung.
        assertTrue(maxDiff < 0.004, "stem waveform divergence " + maxDiff);
    }
}
