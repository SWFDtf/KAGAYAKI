package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static de.swfdtf.audio.DspTestSupport.amplitude;
import static de.swfdtf.audio.DspTestSupport.db;
import static de.swfdtf.audio.DspTestSupport.sine;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class P3SpatialAndVoiceTest {

    private static final int FS = 48_000;

    private static double diffracted(float shadow, double hz) {
        EdgeDiffraction node = new EdgeDiffraction(FS);
        node.setParameter(EdgeDiffraction.SHADOW, shadow);
        float[] out = new float[FS];
        node.process(sine(hz, 0.5, FS, FS), out, FS);
        return db(amplitude(out, FS / 2, FS, hz, FS) / 0.5);
    }

    @Test
    void walkingBehindAPillarDullsTheSoundProgressively() {
        double previous = 0.5;
        for (float shadow : new float[] {0, 20, 60, 120}) {
            double treble = diffracted(shadow, 8000);
            assertTrue(treble < previous, "shadow " + shadow);
            previous = treble;
        }
        assertTrue(diffracted(60, 100) - diffracted(60, 8000) > 10);
        assertTrue(diffracted(20, 100) > -7);
    }

    @Test
    void flyoverMovesContinuouslyIntoTheHeightChannels() {
        float[] last = null;
        for (int step = 0; step <= 180; step++) {
            float[] gains = step <= 90 ? SurroundPanner.gains(0, step) : SurroundPanner.gains(180, 180 - step);
            double power = 0;
            for (int c = 0; c < gains.length; c++) {
                power += gains[c] * gains[c];
                if (last != null && step != 91) {
                    assertTrue(Math.abs(gains[c] - last[c]) < 0.08f, "jump at " + step + " channel " + c);
                }
            }
            assertEquals(1.0, power, 1e-4, "step " + step);
            last = gains;
        }
        float[] above = SurroundPanner.gains(0, 90);
        assertEquals(0.5f, above[8], 1e-4);
        assertEquals(0.5f, above[11], 1e-4);
        assertArrayEquals(SurroundPanner.gains(0, 90), SurroundPanner.gains(180, 90), 1e-5f);
        assertEquals(1.0f, SurroundPanner.gains(0, 0)[2], 1e-5);
    }

    @Test
    void stressedSyllableRaisesTheBrows() {
        float[] voice = sine(150, 0.1, FS * 2, FS);
        float[] stressed = sine(200, 0.6, FS / 8, FS);
        System.arraycopy(stressed, 0, voice, FS, stressed.length);
        List<ExpressionCoupler.Impulse> impulses = ExpressionCoupler.impulses(voice, FS);
        assertEquals(1, impulses.size(), impulses.toString());
        double at = impulses.getFirst().seconds();
        assertEquals(1.06, at, 0.08);
        assertTrue(ExpressionCoupler.live2d(impulses, at).get("ParamBrowLY") > 0.05f);
        assertEquals(0f, ExpressionCoupler.live2d(impulses, at - 0.1).get("ParamBrowLY"), 1e-6);
    }

    @Test
    void demonPresetAddsADeeperLayerAndAnEarlyEcho() {
        float[] voice = new float[FS];
        float[] tone = sine(400, 0.5, FS / 2, FS);
        System.arraycopy(tone, 0, voice, FS / 4, tone.length);
        float[] demon = VoiceChangerPreset.DEMON.apply(voice, FS);
        double deep = 400 * Math.pow(2, -5 / 12.0);
        assertTrue(amplitude(demon, FS / 2, 3 * FS / 4, deep, FS) > 0.1);
        double before = 0;
        for (int i = FS / 4 - FS / 30; i < FS / 4; i++) {
            before = Math.max(before, Math.abs(demon[i]));
        }
        assertTrue(before > 0.01, "no pre-echo");
        for (VoiceChangerPreset preset : VoiceChangerPreset.values()) {
            assertEquals(voice.length, preset.apply(voice, FS).length);
        }
    }

    @Test
    void enteringACabinTurnsRainIntoMuffledRoofPatter() {
        WeatherAmbienceMixer mixer = new WeatherAmbienceMixer();
        mixer.setWeather(20, 10, 0);
        WeatherAmbienceMixer.Levels outside = mixer.update(10);
        assertEquals(1.0f, outside.rainOutside(), 1e-3);
        mixer.setWeather(20, 10, 1);
        WeatherAmbienceMixer.Levels halfway = mixer.update(0.3);
        assertTrue(halfway.rainOutside() > 0.1f && halfway.rainOnRoof() > 0.1f);
        WeatherAmbienceMixer.Levels inside = mixer.update(10);
        assertTrue(inside.rainOutside() < 0.01f);
        assertEquals(0.6f, inside.rainOnRoof(), 1e-3);
        assertEquals(800, inside.outsideCutoffHz(), 5);
    }

    @Test
    void invertedStereoIsSteeredTowardsMono() {
        StereoPhaseGuard guard = new StereoPhaseGuard(FS);
        float[] left = sine(1000, 0.5, FS, FS);
        float[] right = new float[FS];
        for (int i = 0; i < FS; i++) {
            right[i] = -left[i];
        }
        guard.process(left, right, FS);
        double sum = 0;
        double difference = 0;
        for (int i = FS / 2; i < FS; i++) {
            sum += Math.abs(left[i] + right[i]);
            difference += Math.abs(left[i] - right[i]);
        }
        assertTrue(sum > 2 * difference, sum + " " + difference);
        float[] a = sine(300, 0.4, 4800, FS);
        float[] b = a.clone();
        float[] original = a.clone();
        new StereoPhaseGuard(FS).process(a, b, a.length);
        assertArrayEquals(original, a, 1e-4f);
    }

    @Test
    void distantCameraHearsTheShoutingTake() {
        assertArrayEquals(new float[] {1, 0, 0}, VoiceLayerSelector.gains(1), 1e-6f);
        assertArrayEquals(new float[] {0, 0, 1}, VoiceLayerSelector.gains(12), 1e-6f);
        for (double metres = 0; metres < 12; metres += 0.25) {
            float[] g = VoiceLayerSelector.gains(metres);
            assertEquals(1.0, g[0] * g[0] + g[1] * g[1] + g[2] * g[2], 1e-5);
        }
    }

    @Test
    void fallingFasterMakesTheWindLouderAndHigher() {
        double[] total = new double[2];
        double[] pitch = new double[2];
        float[] speeds = {10, 50};
        for (int s = 0; s < 2; s++) {
            WindSynth wind = new WindSynth(FS);
            wind.setParameter(WindSynth.SPEED, speeds[s]);
            float[] out = new float[FS * 2];
            wind.process(out.clone(), out, out.length);
            double weighted = 0;
            double sum = 0;
            for (int hz = 100; hz <= 3000; hz += 20) {
                double power = Math.pow(amplitude(out, FS, FS * 2, hz, FS), 2);
                weighted += hz * power;
                sum += power;
            }
            total[s] = sum;
            pitch[s] = weighted / sum;
        }
        assertTrue(total[1] > 10 * total[0], total[0] + " " + total[1]);
        assertTrue(pitch[1] > 1.3 * pitch[0], pitch[0] + " " + pitch[1]);
    }

    @Test
    void triggersSnapToTheGridOnlyInsideTheWindow() {
        // 120 BPM: ein Sechzehntel sind 6000 Frames, 80 ms sind 3840.
        assertEquals(6000, BeatSnap.snap(3000, FS, 120, 16));
        assertEquals(1000, BeatSnap.snap(1000, FS, 120, 16));
        assertEquals(6000, BeatSnap.snap(6000, FS, 120, 16));
        assertEquals(12_000, BeatSnap.snap(9000, FS, 120, 8));
    }

    @Test
    void mutedPlayersAreNotDecoded() {
        VoiceChatMixer mixer = new VoiceChatMixer();
        mixer.set(1, 0, VoiceChatMixer.Channel.PROXIMITY);
        mixer.set(2, 0.5f, VoiceChatMixer.Channel.TEAM_RADIO);
        List<Integer> decoded = new ArrayList<>();
        float[] near = new float[4];
        float[] radio = new float[4];
        mixer.mix(new int[] {1, 2, 3}, player -> {
            decoded.add(player);
            return new float[] {0.4f, 0.4f, 0.4f, 0.4f};
        }, near, radio);
        assertEquals(List.of(2, 3), decoded);
        assertEquals(0.4f, near[0], 1e-6);
        assertEquals(0.2f, radio[0], 1e-6);
    }

    @Test
    void soloSilencesOtherBusesAndKeepsMuteFlags() {
        AudioBusMatrix matrix = new AudioBusMatrix(FS);
        matrix.addBus("voice", AudioBusMatrix.MASTER);
        matrix.addBus("music", AudioBusMatrix.MASTER);
        matrix.addBus("sfx", AudioBusMatrix.MASTER);
        matrix.setMuted("sfx", true);
        matrix.setSoloed("voice", true);
        float[] tone = sine(440, 0.3, 4800, FS);
        float[] out = new float[4800];
        matrix.process(Map.of("music", tone, "sfx", tone), out, 4800);
        assertEquals(0.0, amplitude(out, 2400, 4800, 440, FS), 1e-6);
        matrix.process(Map.of("voice", tone), out, 4800);
        assertTrue(amplitude(out, 2400, 4800, 440, FS) > 0.2);
        matrix.setSoloed("voice", false);
        assertTrue(matrix.isMuted("sfx") && !matrix.isMuted("music"));
        assertTrue(matrix.peakHold("voice") > 0.2);
    }
}
