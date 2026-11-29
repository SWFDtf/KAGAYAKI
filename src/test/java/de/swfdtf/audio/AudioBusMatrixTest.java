package de.swfdtf.audio;

import de.swfdtf.parser.VJavaAudioAst;
import de.swfdtf.parser.VJavaAudioDslParser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die hierarchische Audio-Bus-Matrix und die Snapshot-Mix-Engine ({@code #2024}).
 */
class AudioBusMatrixTest {

    private static final int RATE = 48_000;

    private static AudioBusMatrix standardMatrix() {
        AudioBusMatrix m = new AudioBusMatrix(RATE);
        m.addBus("music", AudioBusMatrix.MASTER);
        m.addBus("sfx", AudioBusMatrix.MASTER);
        m.addBus("voice", AudioBusMatrix.MASTER);
        m.addBus("ambience", AudioBusMatrix.MASTER);
        m.addBus("music_drums", "music");
        m.registerSnapshot(new AudioBusMatrix.Snapshot("explore", Map.of(
                "music", new AudioBusMatrix.BusSettings(0.0, 20_000.0),
                "sfx", new AudioBusMatrix.BusSettings(-6.0, 20_000.0))));
        m.registerSnapshot(new AudioBusMatrix.Snapshot("combat", Map.of(
                "music", new AudioBusMatrix.BusSettings(-12.0, 800.0),
                "sfx", new AudioBusMatrix.BusSettings(0.0, 20_000.0),
                "music_drums", new AudioBusMatrix.BusSettings(3.0, 20_000.0))));
        return m;
    }

    @Test
    void hierarchyMultipliesGainsAlongThePath() {
        AudioBusMatrix m = standardMatrix();
        m.applySnapshot("combat", 0.0);
        m.setBusSettings(AudioBusMatrix.MASTER, new AudioBusMatrix.BusSettings(-6.0, 20_000.0));
        double expected = Math.pow(10, (3.0 - 12.0 - 6.0) / 20.0);
        assertEquals(expected, m.effectiveGainLinear("music_drums"), 1e-12);
        assertEquals("music", m.parentOf("music_drums"));
        assertThrows(IllegalArgumentException.class, () -> m.addBus("x", "missing"));
        assertThrows(IllegalArgumentException.class, () -> m.applySnapshot("missing", 1.0));
    }

    /**
     * Akzeptanz {@code #2024}: Überblenden zwischen zwei Snapshots interpoliert Bus-Gains und Filter-Cutoffs
     * monoton ohne Sprünge und erreicht die Zielwerte exakt nach der {@code fade}-Dauer (±1 Frame).
     */
    @Test
    void snapshotCrossfadeIsClickFreeAndLandsWithinOneFrame() {
        AudioBusMatrix m = standardMatrix();
        m.applySnapshot("explore", 0.0);
        double fade = 0.5;
        int fadeFrames = (int) Math.round(fade * RATE);
        m.applySnapshot("combat", fade);
        double startGain = 0.0;
        double targetGain = -12.0;
        double startLogCut = Math.log(20_000.0);
        double targetLogCut = Math.log(800.0);
        double maxGainStep = Math.abs(targetGain - startGain) / fadeFrames * (1.0 + 1e-9);
        double maxLogCutStep = Math.abs(targetLogCut - startLogCut) / fadeFrames * (1.0 + 1e-9);
        double prevGain = m.currentGainDb("music");
        double prevLogCut = Math.log(m.currentCutoffHz("music"));
        int landedGain = -1;
        int landedCut = -1;
        for (int f = 1; f <= fadeFrames + 10; f++) {
            m.advance(1);
            double g = m.currentGainDb("music");
            double lc = Math.log(m.currentCutoffHz("music"));
            assertTrue(g <= prevGain + 1e-12, "gain must fall monotonically");
            assertTrue(lc <= prevLogCut + 1e-12, "cutoff must fall monotonically");
            assertTrue(prevGain - g <= maxGainStep, "gain step too large at frame " + f);
            assertTrue(prevLogCut - lc <= maxLogCutStep, "cutoff step too large at frame " + f);
            if (landedGain < 0 && Math.abs(g - targetGain) < 1e-9) {
                landedGain = f;
            }
            if (landedCut < 0 && Math.abs(m.currentCutoffHz("music") - 800.0) < 1e-6) {
                landedCut = f;
            }
            prevGain = g;
            prevLogCut = lc;
        }
        assertTrue(Math.abs(landedGain - fadeFrames) <= 1, "gain landed at frame " + landedGain);
        assertTrue(Math.abs(landedCut - fadeFrames) <= 1, "cutoff landed at frame " + landedCut);
        assertFalse(m.isFading());
        assertEquals(3.0, m.currentGainDb("music_drums"), 1e-12);
    }

    @Test
    void renderedAudioHasNoClicksDuringSnapshotFade() {
        AudioBusMatrix m = standardMatrix();
        m.applySnapshot("explore", 0.0);
        int block = 256;
        float[] in = new float[block];
        float[] out = new float[block];
        double phase = 0.0;
        double w = 2.0 * Math.PI * 1000.0 / RATE;
        double steadyMaxDelta = 0.0;
        double fadeMaxDelta = 0.0;
        float prev = 0f;
        boolean first = true;
        for (int b = 0; b < 400; b++) {
            if (b == 100) {
                m.applySnapshot("combat", 0.25);
            }
            for (int i = 0; i < block; i++) {
                in[i] = (float) (0.5 * Math.sin(phase));
                phase += w;
            }
            m.process(Map.of("music", in), out, block);
            for (int i = 0; i < block; i++) {
                if (!first && b >= 20) {
                    double d = Math.abs(out[i] - prev);
                    if (b < 100) {
                        steadyMaxDelta = Math.max(steadyMaxDelta, d);
                    } else {
                        fadeMaxDelta = Math.max(fadeMaxDelta, d);
                    }
                }
                first = false;
                prev = out[i];
            }
        }
        assertTrue(steadyMaxDelta > 0.0);
        assertTrue(fadeMaxDelta <= steadyMaxDelta * 1.01,
                "fade introduced a discontinuity: " + fadeMaxDelta + " vs steady " + steadyMaxDelta);
    }

    @Test
    void weightedSnapshotBlendInterpolatesInDbAndLogFrequency() {
        AudioBusMatrix m = standardMatrix();
        m.blendSnapshots(Map.of("explore", 1.0, "combat", 1.0), 0.0);
        assertEquals(-6.0, m.currentGainDb("music"), 1e-9);
        assertEquals(Math.sqrt(20_000.0 * 800.0), m.currentCutoffHz("music"), 1e-6);
        assertEquals(-3.0, m.currentGainDb("sfx"), 1e-9);
    }

    @Test
    void busMatrixIsBuiltFromDspBusDeclarations() {
        String src = """
                dsp_bus music_drums -> music:
                    gain 3.0
                dsp_bus music -> master:
                    gain -6.0
                    cutoff 8000
                dsp_bus sfx
                """;
        List<VJavaAudioAst.DspBusDecl> buses = VJavaAudioDslParser.parse("mix.vjava", src).stream()
                .map(VJavaAudioAst.DspBusDecl.class::cast).toList();
        AudioBusMatrix m = AudioBusMatrix.fromDeclarations(RATE, buses);
        assertEquals(List.of("master", "music", "sfx", "music_drums"), m.busNames());
        assertEquals(-6.0, m.currentGainDb("music"), 1e-12);
        assertEquals(8000.0, m.currentCutoffHz("music"), 1e-9);
        assertEquals(Math.pow(10, -3.0 / 20.0), m.effectiveGainLinear("music_drums"), 1e-12);
    }

    @Test
    void masterLimiterKeepsBusOutputBelowCeiling() {
        AudioBusMatrix m = standardMatrix();
        m.setMasterLimiter(new TruePeakLimiter(RATE, 1));
        m.setBusSettings("music", new AudioBusMatrix.BusSettings(12.0, 20_000.0));
        int frames = RATE;
        float[] in = new float[frames];
        for (int i = 0; i < frames; i++) {
            in[i] = (float) (0.8 * Math.sin(2.0 * Math.PI * 440.0 * i / RATE));
        }
        float[] out = new float[frames];
        m.process(Map.of("music", in), out, frames);
        assertTrue(TruePeakDetector.measureDbtp(new float[][] {out}) <= -1.0);
    }
}
