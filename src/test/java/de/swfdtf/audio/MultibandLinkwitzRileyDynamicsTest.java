package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den Multiband-Linkwitz-Riley-Dynamikprozessor ({@code #2037}).
 */
class MultibandLinkwitzRileyDynamicsTest {

    private static final float FS = 48000f;
    private static final int N = 96000;

    private static float[] run(MultibandLinkwitzRileyDynamics p, float[] in) {
        float[] out = new float[in.length];
        p.process(in, out, in.length);
        return out;
    }

    private static double gainDb(MultibandLinkwitzRileyDynamics p, double hz, double amp) {
        float[] out = run(p, DspTestSupport.sine(hz, amp, N, FS));
        return DspTestSupport.db(DspTestSupport.amplitude(out, 48000, N, hz, FS) / amp);
    }

    /** Akzeptanz #2037: Crossover-Summe ohne Kompression hat Flachheitsfehler &lt; 0,05 dB. */
    @Test
    void crossoverSumWithAllBandsBypassedIsFlatWithin0Point05Db() {
        double worst = 0;
        double[] freqs = {20, 30, 50, 80, 120, 170, 200, 230, 300, 500, 800, 1000, 1200, 2000, 3500, 5000, 6000,
            8000, 10000, 14000, 18000};
        for (double f : freqs) {
            MultibandLinkwitzRileyDynamics p = new MultibandLinkwitzRileyDynamics(FS, 200, 1000, 5000);
            worst = Math.max(worst, Math.abs(gainDb(p, f, 0.5)));
        }
        System.out.printf("#2037 maximaler Flachheitsfehler: %.5f dB%n", worst);
        assertTrue(worst < 0.05, "Flachheitsfehler " + worst + " dB");
    }

    @Test
    void compressorInTheMidBandOnlyReducesThatBand() {
        MultibandLinkwitzRileyDynamics p = new MultibandLinkwitzRileyDynamics(FS, 200, 1000, 5000);
        p.setBand(2, MultibandLinkwitzRileyDynamics.BandSettings.compressor(-30.0, 4.0, 5.0, 50.0));
        float[] low = DspTestSupport.sine(100, 0.5, N, FS);
        float[] mid = DspTestSupport.sine(2000, 0.5, N, FS);
        float[] in = new float[N];
        for (int i = 0; i < N; i++) {
            in[i] = low[i] + mid[i];
        }
        float[] out = run(p, in);
        double lowDb = DspTestSupport.db(DspTestSupport.amplitude(out, 48000, N, 100, FS) / 0.5);
        double midDb = DspTestSupport.db(DspTestSupport.amplitude(out, 48000, N, 2000, FS) / 0.5);
        // Pegel -6 dBFS, Schwelle -30 dB, Ratio 4 => 18 dB Reduktion
        // Das 2-kHz-Signal leckt (24 dB/Okt) auch in die Nachbarbänder, die unkomprimiert bleiben.
        assertEquals(0.0, lowDb, 0.1);
        assertEquals(-18.0, p.bandGainDb(2), 1.0);
        assertTrue(midDb < -12.0 && midDb > -19.0, "2 kHz reduziert, war " + midDb);
        assertEquals(0.0, p.bandGainDb(0), 1e-9);
    }

    @Test
    void gateAndExpanderAttenuateQuietContentOfABand() {
        MultibandLinkwitzRileyDynamics gate = new MultibandLinkwitzRileyDynamics(FS, 200, 1000, 5000);
        gate.setBand(0, new MultibandLinkwitzRileyDynamics.BandSettings(0, 1, -120, 1, -40.0, 2.0, 20.0, 0.0));
        assertTrue(gainDb(gate, 40, 0.002) < -40.0, "Gate schließt unter -40 dBFS");
        MultibandLinkwitzRileyDynamics open = new MultibandLinkwitzRileyDynamics(FS, 200, 1000, 5000);
        open.setBand(0, new MultibandLinkwitzRileyDynamics.BandSettings(0, 1, -120, 1, -40.0, 2.0, 20.0, 0.0));
        assertEquals(0.0, gainDb(open, 40, 0.5), 0.1);

        MultibandLinkwitzRileyDynamics exp = new MultibandLinkwitzRileyDynamics(FS, 200, 1000, 5000);
        exp.setBand(3, new MultibandLinkwitzRileyDynamics.BandSettings(0, 1, -40.0, 2.0,
                Double.NEGATIVE_INFINITY, 2.0, 20.0, 0.0));
        // Pegel -60 dBFS, 20 dB unter der Schwelle, Ratio 2 => weitere ca. 20 dB Absenkung
        assertEquals(-20.0, gainDb(exp, 18000, 0.001), 1.5);
    }
}
