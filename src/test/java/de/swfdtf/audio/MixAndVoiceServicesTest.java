package de.swfdtf.audio;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static de.swfdtf.audio.DspTestSupport.amplitude;
import static de.swfdtf.audio.DspTestSupport.db;
import static de.swfdtf.audio.DspTestSupport.sine;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MixAndVoiceServicesTest {

    private static final int FS = 48_000;

    @Test
    void probeQueriesInterpolateAndTakeUnderFiveMicroseconds() {
        AcousticProbeGrid grid = AcousticProbeGrid.bake(new Vector3f(), new Vector3f(16, 4, 16), 2,
                p -> new float[] {p.x() < 8 ? 0f : 1f, p.z() / 16f}, 4, 0.01f);
        float[] out = new float[2];
        grid.query(new Vector3f(1, 1, 4), out);
        assertEquals(0f, out[0], 1e-6);
        assertEquals(0.25f, out[1], 1e-4);
        grid.query(new Vector3f(15, 1, 12), out);
        assertEquals(1f, out[0], 1e-6);
        Vector3f p = new Vector3f();
        long start = System.nanoTime();
        for (int i = 0; i < 100_000; i++) {
            grid.query(p.set(i % 16, i % 4, i % 13), out);
        }
        assertTrue((System.nanoTime() - start) / 100_000.0 < 5000);
    }

    @Test
    void chiptuneMatchesTheRegisterReferences() {
        float[] out = new float[800];
        for (int duty = 0; duty < 3; duty++) {
            ChiptuneSynth.pulse(out, 8000, 100, duty, 15);
            int high = 0;
            for (float v : out) {
                high += v > 0 ? 1 : 0;
            }
            assertEquals(new double[] {0.125, 0.25, 0.5}[duty], high / 800.0, 1e-9);
        }
        int[] metallic = ChiptuneSynth.noiseBits(254, true);
        for (int i = 8; i < 127; i++) {
            assertEquals(metallic[i], metallic[i + 127], "period 127 at " + i);
        }
        ChiptuneSynth.triangle(out, 3200, 100);
        assertEquals(15f, out[0]);
        assertEquals(0f, out[15]);
        assertEquals(15f, out[31]);
        assertEquals(508 + 127, ChiptuneSynth.sweep(508, 2, false, false));
        assertEquals(508 - 127 - 1, ChiptuneSynth.sweep(508, 2, true, true));
        assertEquals(-1, ChiptuneSynth.sweep(2000, 1, false, false));
    }

    @Test
    void nightMoodSwapsTheLeadAtTheBarLine() throws IOException {
        SmfParser.SmfData smf = new SmfParser.SmfData(0, 1, 480, 0, List.of(
                new SmfParser.MidiEvent(0, SmfParser.Kind.PROGRAM_CHANGE, 0, 56, 0),
                new SmfParser.MidiEvent(0, SmfParser.Kind.NOTE_ON, 0, 60, 100),
                new SmfParser.MidiEvent(1920, SmfParser.Kind.NOTE_OFF, 0, 60, 0),
                new SmfParser.MidiEvent(1920, SmfParser.Kind.NOTE_ON, 0, 62, 100)));
        SmfSequencer sequencer = new SmfSequencer(smf, FS);
        long bar = 2L * FS;
        List<String> heard = new ArrayList<>();
        long[] position = {0};
        MidiOrchestrator orchestrator = new MidiOrchestrator((kind, ch, d1, d2, offset) ->
                heard.add(kind + " " + d1 + " @" + (position[0] + offset)), bar);
        orchestrator.define("mood=night", new MidiOrchestrator.Arrangement(Map.of(0, 73), Set.of(), Map.of()));
        for (int block = 0; block < 250; block++) {
            if (block == 10) {
                orchestrator.select("mood=night");
            }
            position[0] = sequencer.positionFrames();
            orchestrator.render(sequencer, 480);
        }
        assertEquals(List.of("PROGRAM_CHANGE 56 @0", "NOTE_ON 60 @0", "NOTE_OFF 60 @" + bar,
                "PROGRAM_CHANGE 73 @" + bar, "NOTE_ON 62 @" + bar), heard);
    }

    @Test
    void vowelsMoveOpeningAndShapeIndependently() {
        Map<String, Float> a = VisemeRigAdapter.live2d(Map.of(Viseme.AI, 1f));
        Map<String, Float> e = VisemeRigAdapter.live2d(Map.of(Viseme.E, 1f));
        Map<String, Float> o = VisemeRigAdapter.live2d(Map.of(Viseme.O, 1f));
        assertTrue(a.get(VisemeRigAdapter.OPEN_Y) > e.get(VisemeRigAdapter.OPEN_Y));
        assertTrue(e.get(VisemeRigAdapter.FORM) > a.get(VisemeRigAdapter.FORM));
        assertTrue(o.get(VisemeRigAdapter.OPEN_Y) > e.get(VisemeRigAdapter.OPEN_Y));
        assertTrue(o.get(VisemeRigAdapter.FORM) < 0);
        assertEquals(0.4f, VisemeRigAdapter.blendShapes(
                new VisemeCoarticulator.Pose(0.4, 0.1, 0, 0)).get("jawOpen"));
    }

    @Test
    void denoiserGainsFifteenDbAgainstWhiteNoise() {
        Random random = new Random(4);
        float[] noiseOnly = new float[FS];
        float[] clean = new float[FS * 2];
        float[] noisy = new float[FS * 2];
        for (int i = 0; i < FS; i++) {
            noiseOnly[i] = (float) (0.05 * random.nextGaussian());
        }
        for (int i = 0; i < clean.length; i++) {
            // Töne mit Pausen, wie Sprache.
            clean[i] = (i / (FS / 4)) % 2 == 0 ? 0f : (float) (0.3 * Math.sin(2 * Math.PI * 440 * i / FS));
            noisy[i] = clean[i] + (float) (0.05 * random.nextGaussian());
        }
        SpectralDenoiser denoiser = new SpectralDenoiser();
        denoiser.learnNoise(noiseOnly);
        float[] out = denoiser.process(noisy);
        double before = 0;
        double after = 0;
        for (int i = 2048; i < out.length - 2048; i++) {
            before += Math.pow(noisy[i] - clean[i], 2);
            after += Math.pow(out[i] - clean[i], 2);
        }
        assertTrue(10 * Math.log10(before / after) >= 15, "gain " + 10 * Math.log10(before / after));
    }

    @Test
    void speakerBeyondEarshotMovesToTheRadioBus() {
        ProximityVoiceRouter router = new ProximityVoiceRouter(FS, 20);
        float[] voice = sine(1000, 0.5, FS / 2, FS);
        float[] near = new float[voice.length];
        float[] radio = new float[voice.length];
        router.setDistance(4);
        router.process(voice, near, radio, voice.length);
        assertEquals(0.25, amplitude(near, 4800, 9600, 1000, FS), 0.01);
        assertEquals(0.0, amplitude(radio, 4800, 9600, 1000, FS), 1e-6);
        router.setDistance(30);
        assertTrue(router.isRadio());
        router.process(voice, near, radio, voice.length);
        assertEquals(0.0, amplitude(near, 4800, 9600, 1000, FS), 1e-6);
        assertTrue(amplitude(radio, 4800, 9600, 1000, FS) > 0.3);
        router.setDistance(19.5f);
        assertTrue(router.isRadio());
    }

    @Test
    void sceneWithTwoHundredSoundsLoadsFromThePrefetch(@TempDir Path dir) throws IOException {
        Map<String, byte[]> assets = new LinkedHashMap<>();
        short[] pcm = new short[2400];
        pcm[1] = 1000;
        for (int i = 0; i < 200; i++) {
            assets.put("sfx" + i, AudioDecoder.encodeWav(pcm, 1, FS));
        }
        Path file = dir.resolve("scene.vsbank");
        SoundBank.write(file, assets);
        SoundBank bank = SoundBank.open(file, 16L << 20);
        bank.prefetch("a", Map.of("a", List.of("b")), Map.of("b", assets.keySet()));
        long start = System.nanoTime();
        for (String name : assets.keySet()) {
            assertEquals(2400, bank.get(name).frameCount());
        }
        assertTrue((System.nanoTime() - start) / 1e6 < 30);
        SoundBank small = SoundBank.open(file, 100_000);
        for (String name : assets.keySet()) {
            small.get(name);
        }
        assertTrue(small.cachedBytes() <= 100_000);
    }

    @Test
    void differentlyMasteredTracksPlayEquallyLoud(@TempDir Path dir) throws IOException {
        double[] lufs = new double[2];
        double[] amplitudes = {0.55, 0.11};
        for (int k = 0; k < 2; k++) {
            float[] tone = sine(997, amplitudes[k], FS * 3, FS);
            AudioDecoder.DecodedAudio audio = new AudioDecoder.DecodedAudio(tone,
                    AudioDecoder.floatToPcm16(tone), 1, FS, 3.0);
            lufs[k] = LoudnessNormalizer.measure(LoudnessNormalizer.apply(audio, -18));
        }
        assertEquals(lufs[0], lufs[1], 0.8);
        assertEquals(-18, lufs[0], 0.8);
        assertEquals(0.5f, LoudnessNormalizer.gainFromReplayGain(-6.0206, -18), 1e-4);
        try (AudioEngine engine = new AudioEngine(dir, true)) {
            engine.setLoudnessTargetLufs(-18);
        }
    }

    @Test
    void beatClockSubtractsTheOutputLatency() {
        BeatPhaseClock clock = new BeatPhaseClock(FS, 120, 0.1);
        assertEquals(1.0, clock.audibleBeat(FS / 2 + FS / 10), 1e-9);
        assertEquals(0.5, clock.secondsToNextBeat(FS / 2 + FS / 10), 1e-9);
    }

    @Test
    void duckingCarvesPresenceButKeepsTheBass() {
        SidechainRoutingMatrix matrix = new SidechainRoutingMatrix(FS);
        matrix.addRoute(SidechainRoutingMatrix.Route.dynamicEq("speech", "voice", "music",
                SidechainRoutingMatrix.Detector.RMS, -40, 4, 5, 150, 1500, 4000));
        float[] bass = sine(80, 0.3, FS, FS);
        float[] presence = sine(2500, 0.3, FS, FS);
        float[] music = new float[FS];
        for (int i = 0; i < FS; i++) {
            music[i] = bass[i] + presence[i];
        }
        float[] voice = sine(300, 0.3, FS, FS);
        matrix.process(Map.of("voice", voice, "music", music), FS);
        assertEquals(0.0, db(amplitude(music, FS / 2, FS, 80, FS) / 0.3), 0.3);
        assertTrue(db(amplitude(music, FS / 2, FS, 2500, FS) / 0.3) < -6);
        assertArrayEquals(sine(300, 0.3, FS, FS), voice);
    }
}
