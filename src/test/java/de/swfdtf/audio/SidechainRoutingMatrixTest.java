package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die Sidechain-Routing-Matrix ({@code #2038}).
 */
class SidechainRoutingMatrixTest {

    private static final float FS = 48000f;
    private static final int N = 96000;

    private static float[] sum(float[]... parts) {
        float[] out = new float[parts[0].length];
        for (float[] p : parts) {
            for (int i = 0; i < out.length; i++) {
                out[i] += p[i];
            }
        }
        return out;
    }

    /** Explosion auf SFX_Heavy: 1 kHz, Amplitude 0,5, von 1,0 s bis 1,5 s. */
    private static float[] explosion() {
        float[] burst = DspTestSupport.sine(1000, 0.5, N, FS);
        for (int i = 0; i < N; i++) {
            if (i < 48000 || i >= 72000) {
                burst[i] = 0f;
            }
        }
        return burst;
    }

    private static float[] ambience() {
        return sum(DspTestSupport.sine(100, 0.1, N, FS), DspTestSupport.sine(400, 0.1, N, FS),
                DspTestSupport.sine(3000, 0.1, N, FS));
    }

    private static double level(float[] x, double hz, int from, int to) {
        return DspTestSupport.db(DspTestSupport.amplitude(x, from, to, hz, FS) / 0.1);
    }

    /** Akzeptanz #2038: SFX_Heavy drückt selektiv das 200–800-Hz-Band von Ambience herunter. */
    @Test
    void explosionOnSfxHeavyDucksOnlyThe200To800HzBandOfAmbience() {
        SidechainRoutingMatrix m = new SidechainRoutingMatrix(FS);
        m.addRoute(SidechainRoutingMatrix.Route.dynamicEq("duck", "SFX_Heavy", "Ambience",
                SidechainRoutingMatrix.Detector.PEAK, -26.0, 4.0, 5.0, 100.0, 200.0, 800.0));
        Map<String, float[]> buses = new HashMap<>();
        buses.put("SFX_Heavy", explosion());
        float[] amb = ambience();
        buses.put("Ambience", amb.clone());
        m.process(buses, N);
        float[] out = buses.get("Ambience");
        // Pegel -6 dBFS, Schwelle -26 dB, Ratio 4 => 15 dB Reduktion im Band, Fenster 1,25–1,5 s (ganze Perioden)
        double l400 = level(out, 400, 60000, 72000);
        double l100 = level(out, 100, 60000, 72000);
        double l3k = level(out, 3000, 60000, 72000);
        System.out.printf("#2038 Absenkung waehrend Explosion: 400 Hz %.2f dB, 100 Hz %.2f dB, 3 kHz %.2f dB%n",
                l400, l100, l3k);
        assertEquals(-15.0, l400, 1.5);
        assertTrue(l100 > -2.0, "100 Hz bleibt weitgehend erhalten: " + l100);
        assertTrue(l3k > -0.7, "3 kHz bleibt erhalten: " + l3k);
        // vor der Explosion unverändert
        assertEquals(0.0, level(out, 400, 0, 48000), 0.05);
        // nach Release (100 ms) wieder voll da: Fenster 0,4 s nach Ende der Explosion
        assertEquals(0.0, level(out, 400, 91200, 96000), 0.4);
    }

    @Test
    void ratioAttackAndReleaseShapeTheBroadbandGainReduction() {
        SidechainRoutingMatrix m = new SidechainRoutingMatrix(FS);
        m.addRoute(SidechainRoutingMatrix.Route.compressor("c", "src", "dst",
                SidechainRoutingMatrix.Detector.PEAK, -26.0, 4.0, 20.0, 200.0));
        float[] burst = explosion();
        double finalReduction = 15.0;
        int attackFrames = (int) (0.020 * FS);
        int releaseFrames = (int) (0.200 * FS);
        float[] block = new float[1];
        Map<String, float[]> buses = new HashMap<>();
        double afterAttack = Double.NaN;
        double afterRelease = Double.NaN;
        double steady = Double.NaN;
        double beforeBurst = Double.NaN;
        for (int i = 0; i < N; i++) {
            buses.put("src", new float[] {burst[i]});
            buses.put("dst", block);
            block[0] = 1f;
            m.process(buses, 1);
            double gr = m.gainReductionDb("c");
            if (i == 47999) {
                beforeBurst = gr;
            }
            if (i == 48000 + attackFrames) {
                afterAttack = gr;
            }
            if (i == 71000) {
                steady = gr;
            }
            if (i == 72000 + releaseFrames) {
                afterRelease = gr;
            }
        }
        System.out.printf("#2038 GR: Attack-Zeitkonstante %.2f dB (63%% = %.2f), Release %.2f dB (37%% = %.2f)%n",
                afterAttack, 0.632 * finalReduction, afterRelease, 0.368 * steady);
        assertEquals(0.0, beforeBurst, 1e-9);
        assertEquals(finalReduction, steady, 0.8);
        assertEquals(0.632 * steady, afterAttack, 1.5);
        assertEquals(0.368 * steady, afterRelease, 1.6);
    }

    @Test
    void routesRejectInvalidParametersAndDuplicates() {
        SidechainRoutingMatrix m = new SidechainRoutingMatrix(FS);
        m.addRoute(SidechainRoutingMatrix.Route.compressor("a", "s", "t",
                SidechainRoutingMatrix.Detector.RMS, -20, 2, 5, 50));
        assertThrows(IllegalArgumentException.class, () -> m.addRoute(SidechainRoutingMatrix.Route.compressor(
                "a", "s", "t", SidechainRoutingMatrix.Detector.RMS, -20, 2, 5, 50)));
        assertThrows(IllegalArgumentException.class, () -> SidechainRoutingMatrix.Route.compressor(
                "b", "s", "t", SidechainRoutingMatrix.Detector.RMS, -20, 0.5, 5, 50));
        assertThrows(IllegalArgumentException.class, () -> m.gainReductionDb("missing"));
    }

    @Test
    void rmsDetectorRespondsToTheSourceAndFeedsTheBusMatrixStage() {
        SidechainRoutingMatrix m = new SidechainRoutingMatrix(FS);
        m.addRoute(SidechainRoutingMatrix.Route.compressor("r", "SFX_Heavy", "Ambience",
                SidechainRoutingMatrix.Detector.RMS, -26.0, 4.0, 5.0, 100.0));
        Map<String, float[]> buses = new HashMap<>();
        buses.put("SFX_Heavy", DspTestSupport.sine(1000, 0.5, 24000, FS));
        buses.put("Ambience", DspTestSupport.sine(400, 0.1, 24000, FS));
        m.process(buses, 24000);
        AudioBusMatrix matrix = new AudioBusMatrix(FS);
        matrix.addBus("Ambience", AudioBusMatrix.MASTER);
        float[] master = new float[24000];
        matrix.process(Map.of("Ambience", buses.get("Ambience")), master, 24000);
        assertEquals(-15.0, DspTestSupport.db(DspTestSupport.amplitude(master, 12000, 24000, 400, FS) / 0.1), 1.5);
    }
}
