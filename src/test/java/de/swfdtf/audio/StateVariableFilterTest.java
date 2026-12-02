package de.swfdtf.audio;

import de.swfdtf.audio.StateVariableFilter.Mode;
import de.swfdtf.audio.StateVariableFilter.Slope;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den TPT-State-Variable-Filter ({@code #2036}).
 */
class StateVariableFilterTest {

    private static final float FS = 48000f;

    /** Verstärkung in dB eines Sinus der Frequenz (ganzzahlige Periodenzahl im Messfenster). */
    private static double gainDb(StateVariableFilter filter, double hz) {
        int n = 48000;
        float[] in = DspTestSupport.sine(hz, 0.5, n, FS);
        float[] out = new float[n];
        filter.process(in, out, n);
        return DspTestSupport.db(DspTestSupport.amplitude(out, 24000, n, hz, FS) / 0.5);
    }

    private static StateVariableFilter filter(Mode mode, Slope slope, float hz, float q, float gainDb) {
        return new StateVariableFilter(FS, mode, slope, hz, q, gainDb);
    }

    /** Akzeptanz #2036: Sweep 20 Hz auf 20 kHz innerhalb 10 ms, kein NaN, keine Instabilität. */
    @Test
    void sweepFrom20HzTo20kHzWithin10MillisecondsStaysFiniteAndBounded() {
        int sweepFrames = 480;
        for (Mode mode : Mode.values()) {
            for (Slope slope : Slope.values()) {
                for (boolean abrupt : new boolean[] {false, true}) {
                    StateVariableFilter f = filter(mode, slope, 20f, 4f, 12f);
                    Random rnd = new Random(2036);
                    double peak = 0;
                    float[] in = new float[16];
                    float[] out = new float[16];
                    for (int block = 0; block < 4000 / 16; block++) {
                        double pos = Math.min(1.0, (block * 16.0) / sweepFrames);
                        f.setFrequency(abrupt ? (block == 0 ? 20f : 20000f)
                                : (float) (20.0 * Math.pow(1000.0, pos)));
                        for (int i = 0; i < 16; i++) {
                            in[i] = (float) (rnd.nextGaussian() * 0.3);
                        }
                        f.process(in, out, 16);
                        for (float v : out) {
                            assertTrue(Float.isFinite(v), mode + "/" + slope + " lieferte " + v);
                            peak = Math.max(peak, Math.abs(v));
                        }
                    }
                    assertTrue(peak < 20.0, mode + "/" + slope + " instabil, Spitze " + peak);
                }
            }
        }
    }

    @Test
    void cutoffGlidesInsteadOfJumpingAndReachesTheTarget() {
        StateVariableFilter f = filter(Mode.LOWPASS, Slope.DB_12, 100f, 0.7f, 0f);
        f.setFrequency(10000f);
        f.process(new float[1], new float[1], 1);
        double after1 = f.currentFrequencyHz();
        assertTrue(after1 < 130.0, "nach 1 Sample nur minimal verschoben, war " + after1);
        float[] z = new float[48000];
        f.process(z, new float[48000], 48000);
        assertEquals(10000.0, f.currentFrequencyHz(), 1.0);
    }

    @Test
    void lowpassSlopesGiveButterworthAttenuationTwoOctavesAboveCutoff() {
        double[] expected = {24.1, 48.2, 96.3};
        Slope[] slopes = Slope.values();
        for (int i = 0; i < slopes.length; i++) {
            StateVariableFilter lp = filter(Mode.LOWPASS, slopes[i], 1000f, 0.7071f, 0f);
            double g = gainDb(lp, 4000);
            assertEquals(-expected[i], g, Math.max(1.0, expected[i] * 0.05), slopes[i] + " lieferte " + g);
            assertEquals(0.0, gainDb(filter(Mode.LOWPASS, slopes[i], 1000f, 0.7071f, 0f), 100), 0.1);
        }
    }

    @Test
    void highpassBandpassNotchBellAndShelvesShapeTheSpectrumAsSpecified() {
        assertEquals(-24.1, gainDb(filter(Mode.HIGHPASS, Slope.DB_12, 1000f, 0.7f, 0f), 250), 1.0);
        assertEquals(0.0, gainDb(filter(Mode.HIGHPASS, Slope.DB_24, 1000f, 0.7f, 0f), 10000), 0.1);
        assertEquals(0.0, gainDb(filter(Mode.BANDPASS, Slope.DB_12, 1000f, 2f, 0f), 1000), 0.1);
        assertTrue(gainDb(filter(Mode.BANDPASS, Slope.DB_12, 1000f, 2f, 0f), 100) < -15.0);
        assertTrue(gainDb(filter(Mode.NOTCH, Slope.DB_12, 1000f, 4f, 0f), 1000) < -40.0);
        assertEquals(0.0, gainDb(filter(Mode.NOTCH, Slope.DB_12, 1000f, 4f, 0f), 100), 0.3);
        assertEquals(6.0, gainDb(filter(Mode.BELL, Slope.DB_12, 1000f, 1f, 6f), 1000), 0.05);
        assertEquals(12.0, gainDb(filter(Mode.BELL, Slope.DB_24, 1000f, 1f, 12f), 1000), 0.05);
        assertEquals(0.0, gainDb(filter(Mode.BELL, Slope.DB_12, 1000f, 1f, 6f), 50), 0.3);
        assertEquals(6.0, gainDb(filter(Mode.LOW_SHELF, Slope.DB_12, 500f, 0.7f, 6f), 30), 0.2);
        assertEquals(0.0, gainDb(filter(Mode.LOW_SHELF, Slope.DB_12, 500f, 0.7f, 6f), 10000), 0.2);
        assertEquals(6.0, gainDb(filter(Mode.HIGH_SHELF, Slope.DB_12, 4000f, 0.7f, 6f), 15000), 0.3);
        assertEquals(0.0, gainDb(filter(Mode.HIGH_SHELF, Slope.DB_12, 4000f, 0.7f, 6f), 100), 0.2);
    }

    @Test
    void dspNodeParametersRoundTrip() {
        StateVariableFilter f = filter(Mode.BELL, Slope.DB_12, 1000f, 1f, 0f);
        f.setParameter(StateVariableFilter.PARAM_FREQUENCY, 2500f);
        f.setParameter(StateVariableFilter.PARAM_Q, 3f);
        f.setParameter(StateVariableFilter.PARAM_GAIN_DB, -4f);
        assertEquals(2500f, f.getParameter(StateVariableFilter.PARAM_FREQUENCY), 0.5f);
        assertEquals(3f, f.getParameter(StateVariableFilter.PARAM_Q), 1e-6f);
        assertEquals(-4f, f.getParameter(StateVariableFilter.PARAM_GAIN_DB), 1e-6f);
    }
}
