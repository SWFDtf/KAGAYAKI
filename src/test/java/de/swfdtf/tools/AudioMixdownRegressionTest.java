package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Belegt {@code #3246}: Spektraldifferenz des gerenderten Mixdowns gegen Referenz-WAVs unter {@code -60 dB} und
 * Peak höchstens {@code 0.99f}. Neue Referenzen: {@code KAGAYAKI_UPDATE_GOLDENS=1} oder
 * {@code -Dkagayaki.updateGoldens=true}.
 */
class AudioMixdownRegressionTest {

    private static final Path GOLDENS = Path.of("src/test/resources/golden/audio");
    private static final int RATE = 44100;
    private static final int FRAMES = RATE;

    private static boolean updateGoldens() {
        return Boolean.getBoolean("kagayaki.updateGoldens") || "1".equals(System.getenv("KAGAYAKI_UPDATE_GOLDENS"));
    }

    private static List<OpenAlLoopbackMixdown.Voice> scene() {
        return List.of(
                new OpenAlLoopbackMixdown.Voice(AudioDecoder.synthesizeTone(440.0, 1.0, RATE, 0.4f), 1.0f, -0.5f),
                new OpenAlLoopbackMixdown.Voice(
                        AudioDecoder.synthesizeChord(new double[]{220.0, 330.0, 495.0}, 1.0, RATE, 0.3f), 1.0f, 0.5f),
                new OpenAlLoopbackMixdown.Voice(AudioDecoder.synthesizeTone(1000.0, 1.0, RATE, 0.2f), 0.8f, 0.0f));
    }

    /** Reiner Java-Mixer mit Constant-Power-Panning (Referenz für den Headless-Pfad). */
    private static float[] virtualMix(List<OpenAlLoopbackMixdown.Voice> voices) {
        float[] out = new float[FRAMES * 2];
        for (OpenAlLoopbackMixdown.Voice v : voices) {
            double angle = (v.pan() + 1.0) * Math.PI / 4.0;
            float left = (float) (Math.cos(angle) * v.gain());
            float right = (float) (Math.sin(angle) * v.gain());
            float[] src = v.audio().monoOrInterleavedFloat();
            for (int i = 0; i < Math.min(FRAMES, src.length); i++) {
                out[2 * i] += src[i] * left;
                out[2 * i + 1] += src[i] * right;
            }
        }
        return out;
    }

    private static float[] referenceOrUpdate(String name, float[] rendered) throws IOException {
        Path file = GOLDENS.resolve(name);
        if (updateGoldens()) {
            Files.createDirectories(GOLDENS);
            Files.write(file, AudioDecoder.encodeWav(AudioDecoder.floatToPcm16(rendered), 2, RATE));
        }
        assertTrue(Files.isRegularFile(file), "Referenz-WAV fehlt: " + file);
        AudioDecoder.DecodedAudio reference = AudioDecoder.decodeWav(Files.readAllBytes(file));
        assertEquals(2, reference.channels());
        assertEquals(RATE, reference.sampleRate());
        return reference.monoOrInterleavedFloat();
    }

    private static float[] scaled(float[] samples, float factor) {
        float[] out = samples.clone();
        for (int i = 0; i < out.length; i++) {
            out[i] *= factor;
        }
        return out;
    }

    @Test
    void virtualMixdownMatchesReferenceWavBelowMinus60DbAndDoesNotClip() throws IOException {
        float[] rendered = virtualMix(scene());
        float[] reference = referenceOrUpdate("virtual-mix.wav", rendered);

        AudioMixdownRegression.Result result = AudioMixdownRegression.check(rendered, reference, 2);

        assertTrue(result.spectralDifferenceDb() < -60.0, "Spektraldifferenz " + result.spectralDifferenceDb());
        assertTrue(result.peak() <= 0.99f, "Peak " + result.peak());
        assertEquals(0, result.clippedSamples());
        assertTrue(result.passed());
        assertTrue(AudioMixdownRegression.peak(reference) <= 0.99f, "Referenz-WAV selbst clippt");
    }

    @Test
    void openAlLoopbackMixdownMatchesReferenceWavBelowMinus60DbAndDoesNotClip() throws IOException {
        assumeTrue(OpenAlLoopbackMixdown.isSupported(RATE), "OpenAL ALC_SOFT_loopback nicht verfügbar");
        float[] rendered = OpenAlLoopbackMixdown.render(scene(), RATE, FRAMES);
        float[] reference = referenceOrUpdate("openal-mix.wav", rendered);

        AudioMixdownRegression.Result result = AudioMixdownRegression.check(rendered, reference, 2);

        System.out.printf("OpenAL-Mixdown: Spektraldifferenz %.1f dB, Peak %.4f%n",
                result.spectralDifferenceDb(), result.peak());
        assertTrue(result.spectralDifferenceDb() < -60.0, "Spektraldifferenz " + result.spectralDifferenceDb());
        assertTrue(result.peak() <= 0.99f, "Peak " + result.peak());
        assertTrue(result.passed());
        assertTrue(AudioMixdownRegression.peak(rendered) > 0.1f, "Mixdown ist still");
    }

    @Test
    void openAlLoopbackRenderingIsDeterministic() {
        assumeTrue(OpenAlLoopbackMixdown.isSupported(RATE), "OpenAL ALC_SOFT_loopback nicht verfügbar");
        assertArrayEquals(OpenAlLoopbackMixdown.render(scene(), RATE, FRAMES),
                OpenAlLoopbackMixdown.render(scene(), RATE, FRAMES));
    }

    @Test
    void identicalBuffersGiveFloorAndSpectralDeviationsAreFlagged() {
        float[] mix = virtualMix(scene());
        assertEquals(AudioMixdownRegression.FLOOR_DB, AudioMixdownRegression.spectralDifferenceDb(mix, mix, 2));

        // 0,1 dB Pegelabweichung liegt bei rund -39 dB und verletzt das Kriterium.
        float[] louder = scaled(mix, 1.012f);
        AudioMixdownRegression.Result result = AudioMixdownRegression.check(louder, mix, 2);
        assertTrue(result.spectralDifferenceDb() > -60.0, "Differenz " + result.spectralDifferenceDb());
        assertFalse(result.passed());

        // Ein zusätzlicher Störton ändert das Spektrum deutlich.
        float[] noisy = mix.clone();
        for (int i = 0; i < noisy.length; i++) {
            noisy[i] += (float) (0.05 * Math.sin(2.0 * Math.PI * 3000.0 * (i / 2) / RATE));
        }
        assertTrue(AudioMixdownRegression.spectralDifferenceDb(noisy, mix, 2) > -60.0);
    }

    @Test
    void clippingAboveZeroPointNineNineIsDetectedAndFailsTheCheck() {
        float[] mix = virtualMix(scene());
        float[] hot = scaled(mix, 1.0f / AudioMixdownRegression.peak(mix));
        // Auf Vollaussteuerung normalisiert: Peak 1,0 > 0,99.
        AudioMixdownRegression.Result result = AudioMixdownRegression.check(hot, hot, 2);
        assertEquals(-300.0, result.spectralDifferenceDb());
        assertTrue(result.peak() > 0.99f);
        assertTrue(result.clippedSamples() > 0);
        assertFalse(result.passed());

        // Exakt 0,99 ist erlaubt, 0,9901 nicht.
        assertEquals(0, AudioMixdownRegression.clippedSamples(new float[]{0.99f, -0.99f, 0.5f}));
        assertEquals(1, AudioMixdownRegression.clippedSamples(new float[]{0.0f, -0.9901f}));
        assertEquals(Float.POSITIVE_INFINITY, AudioMixdownRegression.peak(new float[]{0.1f, Float.NaN}));
    }

    @Test
    void invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> AudioMixdownRegression.check(new float[4], new float[8], 2));
        assertThrows(IllegalArgumentException.class,
                () -> AudioMixdownRegression.spectralDifferenceDb(new float[4096], new float[4096], 2));
    }
}
