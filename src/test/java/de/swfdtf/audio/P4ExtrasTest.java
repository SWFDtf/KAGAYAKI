package de.swfdtf.audio;

import de.swfdtf.parser.VJavaAudioAst;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static de.swfdtf.audio.DspTestSupport.amplitude;
import static de.swfdtf.audio.DspTestSupport.db;
import static de.swfdtf.audio.DspTestSupport.sine;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class P4ExtrasTest {

    private static final int FS = 48_000;

    private static double rms(float[] x, int from, int to) {
        double sum = 0;
        for (int i = from; i < to; i++) {
            sum += x[i] * x[i];
        }
        return Math.sqrt(sum / (to - from));
    }

    @Test
    void quietestVoiceOfAFullGroupIsStolen() {
        var statements = VJavaParser.parse(Path.of("a.vjava"),
                "polyphony_group swords:\n    max_voices 2\n    stealing_policy quietest\n");
        VJavaAudioAst.PolyphonyGroupDecl group = (VJavaAudioAst.PolyphonyGroupDecl)
                statements.audioDeclarations().getFirst();
        assertThrows(VJavaParseException.class, () -> VJavaParser.parse(Path.of("a.vjava"),
                "polyphony_group x:\n    stealing_policy loudest\n"));
        List<Integer> stopped = new ArrayList<>();
        VirtualVoiceSystem system = new VirtualVoiceSystem(new VirtualVoiceSystem.Backend() {
            @Override
            public void start(int voice, int sound, long offsetFrames, float gain) {
            }

            @Override
            public void gain(int voice, float gain) {
            }

            @Override
            public void stop(int voice) {
                stopped.add(voice);
            }
        }, 8);
        system.defineGroup(group.name(), group.maxVoices(),
                VirtualVoiceSystem.Stealing.valueOf(group.stealingPolicy().toUpperCase(java.util.Locale.ROOT)));
        int loud = system.play("swords", 1, FS, 0, 1f, new Vector3f());
        int quiet = system.play("swords", 1, FS, 0, 0.2f, new Vector3f());
        system.update(new Vector3f(), 0);
        int third = system.play("swords", 1, FS, 10, 0.8f, new Vector3f());
        assertEquals(List.of(quiet), stopped);
        assertTrue(system.isPlaying(loud) && system.isPlaying(third));
        assertFalse(system.isPlaying(quiet));
        assertEquals(2, system.totalVoices());
    }

    @Test
    void tapeStopFallsInPitchAndBrightnessToSilence() {
        TapeDeck tape = new TapeDeck(FS);
        float[] tone = sine(1000, 0.4, FS * 2, FS);
        float[] out = new float[tone.length];
        tape.process(tone, out, FS / 2);
        tape.tapeStop(0.8);
        float[] rest = java.util.Arrays.copyOfRange(tone, FS / 2, FS * 2);
        float[] after = new float[rest.length];
        tape.process(rest, after, rest.length);
        double early = PitchDetector.detect(java.util.Arrays.copyOfRange(after, 0, 2048), FS, 50, 2000);
        double late = PitchDetector.detect(java.util.Arrays.copyOfRange(after, (int) (FS * 0.6),
                (int) (FS * 0.6) + 2048), FS, 50, 2000);
        assertEquals(1000, early, 30);
        assertTrue(late < 600, "late " + late);
        assertEquals(0, rms(after, FS, FS + 4800), 1e-6);
        assertEquals(0, tape.speed(), 1e-9);
    }

    @Test
    void dustAmountSetsTheClickRate() {
        long[] counts = new long[2];
        float[] rates = {5, 80};
        for (int i = 0; i < 2; i++) {
            VinylNoise vinyl = new VinylNoise(FS);
            vinyl.setParameter(VinylNoise.DUST, rates[i]);
            float[] block = new float[FS * 10];
            vinyl.process(block, block, block.length);
            counts[i] = vinyl.clickCount();
        }
        assertEquals(50, counts[0], 25);
        assertEquals(800, counts[1], 100);
    }

    @Test
    void sosHasExactMorseTiming() {
        List<MorseEncoder.Blink> blinks = MorseEncoder.schedule("SOS", 20);
        double unit = 0.06;
        double[] starts = {0, 2, 4, 8, 12, 16, 22, 24, 26};
        double[] lengths = {1, 1, 1, 3, 3, 3, 1, 1, 1};
        assertEquals(9, blinks.size());
        for (int i = 0; i < 9; i++) {
            assertEquals(starts[i] * unit, blinks.get(i).start(), 0.001);
            assertEquals(lengths[i] * unit, blinks.get(i).duration(), 0.001);
        }
        assertEquals(27 * unit * FS, MorseEncoder.render(blinks, 600, FS).length, 48);
        assertEquals(8 * unit, MorseEncoder.schedule("E E", 20).get(1).start(), 0.001);
    }

    @Test
    void quarterToneScaleMovesInFiftyCentSteps() {
        StringBuilder scl = new StringBuilder("! 24.scl\n24-TET\n24\n");
        for (int i = 1; i <= 24; i++) {
            scl.append(i * 50).append(".0\n");
        }
        ScalaTuning tuning = ScalaTuning.parse(scl.toString());
        assertEquals(440, tuning.frequency(69), 1e-9);
        for (int note = 0; note < 127; note++) {
            assertEquals(50, 1200 * Math.log(tuning.frequency(note + 1) / tuning.frequency(note)) / Math.log(2), 1e-6);
        }
        tuning.keyboardMapping("12\n0\n127\n60\n60\n261.626\n12\n");
        assertEquals(261.626, tuning.frequency(60), 1e-9);
    }

    @Test
    void crowdDensityScalesVoicesAndWidthWithoutRepeating() {
        CrowdMurmur crowd = new CrowdMurmur(FS, 9);
        float[] left = new float[FS * 4];
        float[] right = new float[FS * 4];
        crowd.setDensity(0.15f);
        crowd.render(left, right, left.length);
        int sparse = crowd.activeVoices();
        double sparseWidth = width(left, right);
        crowd.setDensity(1f);
        crowd.render(left, right, left.length);
        assertTrue(crowd.activeVoices() > 3 * sparse, sparse + " " + crowd.activeVoices());
        assertTrue(width(left, right) > sparseWidth);
        assertFalse(java.util.Arrays.equals(java.util.Arrays.copyOfRange(left, FS * 2, FS * 3),
                java.util.Arrays.copyOfRange(left, FS * 3, FS * 4)));
    }

    private static double width(float[] left, float[] right) {
        double side = 0;
        double mid = 0;
        for (int i = left.length / 2; i < left.length; i++) {
            side += Math.abs(left[i] - right[i]);
            mid += Math.abs(left[i] + right[i]);
        }
        return side / mid;
    }

    @Test
    void scrubbingBackwardsPlaysTheWaveReversedInBounds() {
        float[] wave = sine(100, 0.5, 4800, FS);
        TurntableScrubber scrubber = new TurntableScrubber(wave);
        scrubber.seek(4000);
        float[] out = new float[6000];
        scrubber.render(out, out.length, -1, -1);
        for (int i = 0; i < 4000; i++) {
            assertEquals(wave[4000 - i], out[i], 1e-6);
        }
        assertEquals(0f, out[5000]);
        assertEquals(0, scrubber.position());
        scrubber.render(out, 6000, -3, 5);
    }

    @Test
    void markedHalfSecondBecomesASoftBeep() {
        CensorBuffer censor = new CensorBuffer(FS);
        float[] voice = sine(300, 0.5, FS * 2, FS);
        float[] block = java.util.Arrays.copyOf(voice, voice.length);
        censor.censor(FS / 2, FS);
        censor.process(block, block.length);
        int latency = censor.latencyFrames();
        float[] censored = java.util.Arrays.copyOfRange(block, FS / 2 + latency, FS + latency);
        assertEquals(0.15, amplitude(censored, 0, censored.length, 1000, FS), 0.005);
        assertTrue(amplitude(censored, 0, censored.length, 300, FS) < 0.001);
        assertEquals(voice[FS / 2 - 1], block[FS / 2 - 1 + latency], 1e-6);
        assertEquals(voice[FS], block[FS + latency], 1e-6);
    }

    @Test
    void progressionsAvoidParallelFifthsAndStrayDissonance() {
        int[] major = {0, 2, 4, 5, 7, 9, 11};
        for (long seed = 0; seed < 50; seed++) {
            List<int[]> chords = ChordProgressionGenerator.generate(60, major, 0.3, 32, seed);
            for (int i = 0; i < chords.size(); i++) {
                int[] c = chords.get(i);
                assertFalse((c[0] % 12 == 11 || c[1] % 12 == 11) && java.util.Arrays.stream(c)
                        .anyMatch(n -> n % 12 == 5) && java.util.Arrays.stream(c).anyMatch(n -> n % 12 == 2),
                        "diminished at low tension");
                if (i > 0) {
                    assertFalse(ChordProgressionGenerator.hasParallelFifths(chords.get(i - 1), c));
                }
            }
        }
    }

    @Test
    void tuningBetweenStationsCrossesThroughNoise() {
        double[] stations = {98.4, 101.2};
        float[][] programmes = {sine(440, 0.5, FS, FS), sine(660, 0.5, FS, FS)};
        double[] tuned = {98.4, 99.8, 101.2};
        float[][] out = new float[3][FS];
        for (int i = 0; i < 3; i++) {
            new RadioTuner(FS).render(tuned[i], stations, programmes, out[i], FS);
        }
        assertEquals(0.5, amplitude(out[0], 0, FS, 440, FS), 0.02);
        assertEquals(0.5, amplitude(out[2], 0, FS, 660, FS), 0.02);
        assertTrue(amplitude(out[1], 0, FS, 440, FS) < 0.02 && rms(out[1], 0, FS) > 0.08);
    }

    @Test
    void popsAreSoftenedButDeepVoicesStay() {
        float[] pop = sine(55, 0.8, FS / 4, FS);
        float[] out = new float[pop.length];
        new PlosiveGuard(FS).process(pop, out, pop.length);
        assertTrue(db(amplitude(out, FS / 10, FS / 4, 55, FS) / 0.8) < -14);
        float[] voice = sine(120, 0.3, FS, FS);
        float[] kept = new float[FS];
        new PlosiveGuard(FS).process(voice, kept, FS);
        assertEquals(0, db(amplitude(kept, FS / 2, FS, 120, FS) / 0.3), 1.0);
    }

    @Test
    void frozenReverbHoldsItsLevel() {
        FdnReverb reverb = new FdnReverb(FS);
        float[] burst = sine(440, 0.6, FS, FS);
        float[] out = new float[FS];
        reverb.process(burst, out, FS);
        reverb.setFrozen(true);
        float[] silence = new float[FS];
        float[] tail = new float[FS];
        double first = 0;
        for (int second = 0; second < 20; second++) {
            reverb.process(silence, tail, FS);
            for (float x : tail) {
                assertTrue(Math.abs(x) <= 1);
            }
            double level = rms(tail, 0, FS);
            if (second == 0) {
                first = level;
                assertTrue(first > 0.01);
            }
            assertEquals(first, level, first * 0.1);
        }
    }

    @Test
    void flyoverPansAcrossAndDropsInPitch() {
        SplinePathEmitter path = new SplinePathEmitter(List.of(new Vector3f(-50, 10, -5), new Vector3f(0, 10, -5),
                new Vector3f(50, 10, -5)), 4);
        SplinePathEmitter.State start = path.at(0.2, new Vector3f());
        SplinePathEmitter.State middle = path.at(2, new Vector3f());
        SplinePathEmitter.State end = path.at(3.8, new Vector3f());
        assertTrue(start.pan() < -0.9 && end.pan() > 0.9);
        assertEquals(0, middle.pan(), 0.05);
        assertTrue(start.doppler() > 1.05 && end.doppler() < 0.95);
        assertEquals(1, middle.doppler(), 0.01);
        assertArrayEquals(new float[] {0, 10, -5}, new float[] {middle.position().x, middle.position().y,
            middle.position().z}, 1e-4f);
    }
}
