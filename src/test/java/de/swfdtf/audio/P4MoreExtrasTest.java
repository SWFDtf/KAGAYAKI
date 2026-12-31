package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import static de.swfdtf.audio.DspTestSupport.amplitude;
import static de.swfdtf.audio.DspTestSupport.sine;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class P4MoreExtrasTest {

    private static final int FS = 48_000;

    private static float maxStep(float[] x, int from) {
        float max = 0;
        for (int i = from + 1; i < x.length; i++) {
            max = Math.max(max, Math.abs(x[i] - x[i - 1]));
        }
        return max;
    }

    @Test
    void cabinetsChangeTheMidResonanceWithoutClicks() {
        double[] at700 = new double[2];
        CabinetSimulator.Cabinet[] cabinets = {CabinetSimulator.Cabinet.COMBO, CabinetSimulator.Cabinet.STACK};
        for (int i = 0; i < 2; i++) {
            CabinetSimulator box = new CabinetSimulator(FS);
            box.select(cabinets[i]);
            float[] tone = sine(700, 0.1, FS, FS);
            box.process(tone, FS);
            at700[i] = amplitude(tone, FS / 2, FS, 700, FS);
        }
        assertTrue(at700[1] > 1.8 * at700[0], at700[0] + " " + at700[1]);
        CabinetSimulator box = new CabinetSimulator(FS);
        float[] tone = sine(300, 0.1, FS, FS);
        box.process(tone, FS);
        float steady = maxStep(tone, FS / 2);
        float[] next = sine(300, 0.1, FS, FS);
        box.select(CabinetSimulator.Cabinet.RADIO);
        box.process(next, FS);
        assertTrue(maxStep(next, 1) < 3 * steady);
    }

    @Test
    void whisperMovesBehindTheHeadWithoutJumps() {
        WhisperProximity whisper = new WhisperProximity(FS);
        float[] tone = sine(500, 0.3, 4800, FS);
        float[] left = new float[4800];
        float[] right = new float[4800];
        float lastLeft = 0;
        float maxJump = 0;
        for (int azimuth = 270; azimuth >= 90; azimuth -= 5) {
            whisper.process(tone, left, right, 480, azimuth);
            for (int i = 0; i < 480; i++) {
                if (azimuth < 260) {
                    maxJump = Math.max(maxJump, Math.abs(left[i] - (i == 0 ? lastLeft : left[i - 1])));
                }
            }
            lastLeft = left[479];
        }
        assertTrue(maxJump < 0.05f, "jump " + maxJump);
        whisper.process(tone, left, right, 4800, 270);
        whisper.process(tone, left, right, 4800, 270);
        assertTrue(amplitude(left, 2400, 4800, 500, FS) > 1.3 * amplitude(right, 2400, 4800, 500, FS));
    }

    @Test
    void drumsAndBassOnlyMutesTheRestAndLoops() {
        StemPracticePlayer player = new StemPracticePlayer(Map.of("drums", sine(100, 0.2, FS, FS),
                "bass", sine(200, 0.2, FS, FS), "melody", sine(1000, 0.2, FS, FS)), FS);
        player.playOnly(Set.of("drums", "bass"));
        float[] out = new float[FS];
        player.loop(0, FS / 2);
        player.render(out, FS);
        assertTrue(amplitude(out, FS / 4, FS / 2, 1000, FS) < 1e-3);
        assertEquals(0.2, amplitude(out, FS / 4, FS / 2, 200, FS), 0.01);
        assertEquals(0, player.position());
        assertEquals(out[1000], out[1000 + FS / 2], 1e-6);
    }

    @Test
    void translationNeverBlocksTheCaller() throws Exception {
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            CountDownLatch release = new CountDownLatch(1);
            CaptionTranslator translator = new CaptionTranslator((text, language) -> {
                try {
                    release.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return language + ":" + text;
            }, pool);
            AtomicReference<String> result = new AtomicReference<>();
            var done = translator.submit("Hallo", "en", result::set);
            assertFalse(done.isDone());
            release.countDown();
            done.get();
            assertEquals("en:Hallo", result.get());
        } finally {
            pool.shutdown();
        }
    }

    @Test
    void japaneseSplitsIntoMorae() {
        LipSyncLanguagePack japanese = LipSyncLanguagePack.forLocale(Locale.JAPAN);
        assertEquals(List.of("ko", "n", "ni", "chi", "wa"), japanese.units("konnichiwa"));
        assertEquals(List.of("き", "っ", "ぷ"), japanese.units("きっぷ"));
        assertEquals(List.of("きょ", "う"), japanese.units("きょう"));
        assertEquals(List.of("ga", "k", "ko", "u"), japanese.units("gakkou"));
        assertEquals(0f, japanese.weight(Viseme.FV));
        assertTrue(LipSyncLanguagePack.ENGLISH.units("konnichiwa").size() < 5);
        assertEquals(LipSyncLanguagePack.GERMAN, LipSyncLanguagePack.forLocale(Locale.GERMANY));
    }

    @Test
    void stepManiaStopsAndTempoChangesShiftTheArrows() {
        StepManiaChart chart = StepManiaChart.parse("""
                #TITLE:Test;
                #OFFSET:-0.5;
                #BPMS:0.000=120.000,4.000=240.000;
                #STOPS:2.000=1.000;
                #NOTES:
                     dance-single:
                     :
                     Easy:
                     1:
                     0,0,0,0,0:
                1000
                0100
                0010
                0001
                ,
                1000
                0000
                0000
                0001
                ;
                """);
        double[] seconds = chart.steps().stream().mapToDouble(StepManiaChart.Step::seconds).toArray();
        double[] expected = {0.5, 1.0, 1.5, 3.0, 3.5, 4.25};
        assertEquals(expected.length, seconds.length);
        for (int i = 0; i < seconds.length; i++) {
            assertEquals(expected[i], seconds[i], 1e-9, "step " + i);
        }
    }

    @Test
    void thereminGlidesWithoutSteps() {
        ThereminSynth theremin = new ThereminSynth(FS);
        float[] out = new float[48];
        theremin.process(out, out, 48);
        theremin.setParameter(ThereminSynth.PITCH, 1);
        double last = theremin.frequency();
        for (int block = 0; block < 1000; block++) {
            theremin.process(out, out, 48);
            double now = theremin.frequency();
            assertTrue(now >= last && now - last < last * 0.03);
            last = now;
        }
        assertEquals(880, last, 0.5);
    }

    @Test
    void aDayCrossfadesEveryLayerSmoothly() {
        for (SoundscapeCycle.Layer layer : SoundscapeCycle.Layer.values()) {
            float peak = 0;
            float previous = SoundscapeCycle.gain(layer, 0, SoundscapeCycle.Season.SUMMER);
            for (double hour = 0; hour <= 24; hour += 0.1) {
                float gain = SoundscapeCycle.gain(layer, hour, SoundscapeCycle.Season.SUMMER);
                assertTrue(Math.abs(gain - previous) < 0.06, layer + " at " + hour);
                previous = gain;
                peak = Math.max(peak, gain);
            }
            assertEquals(1f, peak, 0.01);
        }
        for (double hour = 0; hour < 24; hour += 0.5) {
            double at = hour;
            assertTrue(java.util.Arrays.stream(SoundscapeCycle.Layer.values())
                    .anyMatch(l -> SoundscapeCycle.gain(l, at, SoundscapeCycle.Season.SUMMER) > 0), "silent " + hour);
        }
        assertEquals(0f, SoundscapeCycle.gain(SoundscapeCycle.Layer.CRICKETS, 20, SoundscapeCycle.Season.WINTER));
    }

    @Test
    void standingStillSilencesTheArmourWithin120Milliseconds() {
        FoleyRustle rustle = new FoleyRustle(FS, true);
        rustle.setParameter(FoleyRustle.SPEED, 4);
        float[] out = new float[FS];
        rustle.process(out, out, FS);
        assertTrue(amplitudeSum(out, FS / 2) > 1);
        rustle.setParameter(FoleyRustle.SPEED, 0);
        float[] after = new float[FS / 4];
        rustle.process(after, after, after.length);
        assertEquals(0, amplitudeSum(after, FS * 120 / 1000), 0);
    }

    private static double amplitudeSum(float[] x, int from) {
        double sum = 0;
        for (int i = from; i < x.length; i++) {
            sum += Math.abs(x[i]);
        }
        return sum;
    }

    @Test
    void benchmarkReportsMachineReadableJson() {
        Map<String, Double> results = AudioBenchmark.run(FS);
        assertEquals(4, results.size());
        assertTrue(results.values().stream().allMatch(Double::isFinite));
        assertTrue(results.get("resampler_thdn_db") < -40);
        String json = AudioBenchmark.toJson(results);
        assertTrue(json.startsWith("{\"dsp_realtime_factor\":") && json.endsWith("}"));
    }
}
