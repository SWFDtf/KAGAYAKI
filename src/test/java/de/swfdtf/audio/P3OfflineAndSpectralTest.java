package de.swfdtf.audio;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import static de.swfdtf.audio.DspTestSupport.amplitude;
import static de.swfdtf.audio.DspTestSupport.sine;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class P3OfflineAndSpectralTest {

    private static final int FS = 48_000;

    // Länge des Energievektors (1 = punktscharf) und seine Richtung.
    private static double[] energyVector(int order, double azimuth) {
        double[] y = HoaDecoder.harmonics(azimuth, 0);
        float[][] b = new float[HoaDecoder.CHANNELS][1];
        for (int c = 0; c < b.length; c++) {
            b[c][0] = (float) y[c];
        }
        float[][] speakers = new float[HoaDecoder.SPEAKERS][1];
        new HoaDecoder(order).decode(b, speakers, 1);
        double vx = 0;
        double vy = 0;
        double total = 0;
        for (int s = 0; s < speakers.length; s++) {
            double[] u = HoaDecoder.harmonics(HoaDecoder.azimuth(s), HoaDecoder.elevation(s));
            double energy = speakers[s][0] * speakers[s][0];
            vx += energy * u[3];
            vy += energy * u[1];
            total += energy;
        }
        return new double[] {Math.hypot(vx, vy) / total, Math.toDegrees(Math.atan2(vy, vx))};
    }

    @Test
    void thirdOrderLocalisesSharperThanFirstOrder() {
        for (double azimuth = -180; azimuth < 180; azimuth += 17) {
            double[] third = energyVector(3, azimuth);
            double[] first = energyVector(1, azimuth);
            assertTrue(third[0] > first[0] + 0.15, azimuth + ": " + third[0] + " " + first[0]);
            assertEquals(0, Math.IEEEremainder(third[1] - azimuth, 360), 3, "direction " + azimuth);
        }
    }

    @Test
    void frozenSoundKeepsItsPartials() {
        float[] input = sine(441, 0.4, FS, FS);
        float[] second = sine(1323, 0.2, FS, FS);
        for (int i = 0; i < input.length; i++) {
            input[i] += second[i];
        }
        float[] held = SpectralFreeze.freeze(input, FS / 2, FS);
        for (int from = FS / 8; from < FS - 8000; from += 9000) {
            assertEquals(0.4, amplitude(held, from, from + 8000, 441, FS), 0.04, "at " + from);
            assertEquals(0.2, amplitude(held, from, from + 8000, 1323, FS), 0.02, "at " + from);
            assertTrue(amplitude(held, from, from + 8000, 900, FS) < 0.01);
        }
    }

    @Test
    void resonatorsRingAtTheirTunedPitch() {
        ResonatorBank bank = new ResonatorBank(FS);
        for (int band = 0; band < ResonatorBank.BANDS; band++) {
            bank.tune(band, 600);
        }
        SplittableRandom random = new SplittableRandom(1);
        float[] noise = new float[FS];
        for (int i = 0; i < FS; i++) {
            noise[i] = (float) (random.nextDouble() - 0.5);
        }
        bank.process(noise, noise, FS);
        assertTrue(amplitude(noise, FS / 2, FS, 600, FS) > 5 * amplitude(noise, FS / 2, FS, 900, FS));
    }

    @Test
    void brirPlacesFirstReflectionsInTheDirectionOfTheWalls() {
        // Hörer in der Mitte, Blick nach -z.
        List<BrirSynthesizer.Path> paths = BrirSynthesizer.paths(new Vector3f(8, 3, 6), new Vector3f(3, 1.5f, 2),
                new Vector3f(3, 1.5f, 3), 0.7f);
        assertEquals(7, paths.size());
        assertEquals(90, paths.get(1).azimuthDeg(), 15);
        assertEquals(-90, paths.get(2).azimuthDeg(), 15);
        assertEquals(0, paths.get(5).azimuthDeg(), 1e-6);
        assertEquals(180, Math.abs(paths.get(6).azimuthDeg()), 1e-6);
        assertTrue(paths.get(3).elevationDeg() < -30 && paths.get(4).elevationDeg() > 30);
        float[][] brir = BrirSynthesizer.synthesize(paths,
                (az, el) -> new float[][] {{az >= 0 ? 1f : 0.3f}, {az <= 0 ? 1f : 0.3f}}, FS);
        int leftWall = (int) Math.round(paths.get(1).delaySeconds() * FS);
        assertTrue(brir[0][leftWall] > brir[1][leftWall]);
    }

    private static AudioBusMatrix studioMatrix() {
        AudioBusMatrix matrix = new AudioBusMatrix(FS);
        matrix.addBus("Music", AudioBusMatrix.MASTER);
        matrix.addBus("Voice", AudioBusMatrix.MASTER);
        matrix.addBus("SFX", AudioBusMatrix.MASTER);
        return matrix;
    }

    @Test
    void stemsSumToTheLiveMixAndRenderFast(@TempDir Path dir) throws IOException {
        int frames = 60 * FS;
        Map<String, float[]> sources = Map.of("Music", sine(220, 0.2, frames, FS),
                "Voice", sine(330, 0.2, frames, FS), "SFX", sine(550, 0.2, FS, FS));
        long start = System.nanoTime();
        Map<String, float[]> stems = StemBouncer.bounce(P3OfflineAndSpectralTest::studioMatrix, sources, frames);
        List<Path> files = StemBouncer.write(dir, stems, FS);
        assertTrue(System.nanoTime() - start < 3_000_000_000L, "too slow");
        AudioBusMatrix live = studioMatrix();
        float[] mix = new float[FS];
        live.process(Map.of("Music", sine(220, 0.2, FS, FS), "Voice", sine(330, 0.2, FS, FS), "SFX",
                sources.get("SFX")), mix, FS);
        for (int i = 0; i < FS; i++) {
            float sum = stems.get("Music")[i] + stems.get("Voice")[i] + stems.get("SFX")[i];
            assertEquals(mix[i], sum, 1e-5f);
        }
        assertEquals(3, files.size());
        assertEquals(44 + 4L * frames, Files.size(dir.resolve("Music.wav")));
    }

    @Test
    void musicIsFullyDuckedAtTheFirstAudibleVoiceSample() {
        LookaheadDucker ducker = new LookaheadDucker(FS, 0.25f);
        float[] voice = new float[FS];
        java.util.Arrays.fill(voice, 10_000, 20_000, 0.5f);
        float[] music = new float[FS];
        java.util.Arrays.fill(music, 1f);
        ducker.process(voice, music, FS);
        int first = 10_000 + ducker.latencyFrames();
        assertEquals(0.5f, voice[first]);
        assertEquals(0f, voice[first - 1]);
        assertEquals(0.25f, music[first], 1e-3);
        assertEquals(1f, music[9_999], 1e-6);
        assertTrue(music[11_000] < 1 && music[11_000] > 0.25f);
    }

    @Test
    void scrubbingGivesTheSameStateInBothDirections() {
        CutsceneAudioTimeline timeline = new CutsceneAudioTimeline();
        timeline.add(new CutsceneAudioTimeline.Clip("music", 0, 60, 0.8f, 2, 2));
        timeline.add(new CutsceneAudioTimeline.Clip("voice", 14, 3, 1f, 0.5, 0));
        timeline.add(new CutsceneAudioTimeline.ReverbChange(10, "cave", 0));
        timeline.add(new CutsceneAudioTimeline.ReverbChange(14, "hall", 0.4));
        CutsceneAudioTimeline.State direct = timeline.stateAt(14.2);
        timeline.stateAt(40);
        assertEquals(direct, timeline.stateAt(14.2));
        assertEquals("cave", direct.reverbFrom());
        assertEquals("hall", direct.reverbTo());
        assertEquals(0.5f, direct.reverbProgress(), 1e-4);
        assertEquals(14.2, direct.voices().getFirst().offset(), 1e-9);
        assertEquals(0.4f, direct.voices().get(1).gain(), 1e-4);
        assertArrayEquals(new String[] {"music"},
                timeline.stateAt(5).voices().stream().map(CutsceneAudioTimeline.Voice::id).toArray(String[]::new));
    }
}
