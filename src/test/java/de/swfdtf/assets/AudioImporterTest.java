package de.swfdtf.assets;

import de.swfdtf.audio.AudioDecoder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Belegt {@code #5637}: Audio-Import (WAV/FLAC/MP3 nach Vorbis/Opus/PCM) mit EBU-R128-Normalisierung. */
class AudioImporterTest {

    private static final double BGM_TARGET = -16.0;
    private static final double CRITERION_LU = 0.5;
    private static final int RATE = 44100;

    private final FfmpegBridge ffmpeg = FfmpegBridge.discover();

    /** Musikähnliches Stereosignal mit Hüllkurve und leichtem Rauschen; {@code amplitude} steuert die Lautheit. */
    private static int[][] music(double amplitude, double seconds, long seed) {
        int frames = (int) (seconds * RATE);
        Random random = new Random(seed);
        int[][] pcm = new int[2][frames];
        for (int i = 0; i < frames; i++) {
            double t = (double) i / RATE;
            double env = 0.55 + 0.45 * Math.sin(2 * Math.PI * t / 3.0);
            double left = 0.5 * Math.sin(2 * Math.PI * 220 * t) + 0.3 * Math.sin(2 * Math.PI * 440.5 * t)
                    + 0.2 * Math.sin(2 * Math.PI * 880 * t);
            double right = 0.5 * Math.sin(2 * Math.PI * 196 * t) + 0.3 * Math.sin(2 * Math.PI * 392.3 * t)
                    + 0.2 * Math.sin(2 * Math.PI * 1175 * t);
            double noise = (random.nextDouble() - 0.5) * 0.04;
            pcm[0][i] = clamp((left * env + noise) * amplitude);
            pcm[1][i] = clamp((right * env - noise) * amplitude);
        }
        return pcm;
    }

    private static int clamp(double v) {
        return (int) Math.max(-32768, Math.min(32767, Math.round(v * 32767)));
    }

    private static int[] interleave(int[][] pcm) {
        int[] out = new int[pcm.length * pcm[0].length];
        for (int i = 0; i < pcm[0].length; i++) {
            for (int c = 0; c < pcm.length; c++) {
                out[i * pcm.length + c] = pcm[c][i];
            }
        }
        return out;
    }

    /** Rekonstruiert die ganzzahligen 16-Bit-Werte aus dem normalisierten Float-Ergebnis des Decoders. */
    private static int[] exact(AudioDecoder.DecodedAudio audio) {
        float[] f = audio.monoOrInterleavedFloat();
        int[] out = new int[f.length];
        for (int i = 0; i < f.length; i++) {
            out[i] = Math.round(f[i] * 32768f);
        }
        return out;
    }

    private static byte[] wav(int[][] pcm) {
        int channels = pcm.length;
        short[] interleaved = new short[pcm[0].length * channels];
        for (int i = 0; i < pcm[0].length; i++) {
            for (int c = 0; c < channels; c++) {
                interleaved[i * channels + c] = (short) pcm[c][i];
            }
        }
        return AudioDecoder.encodeWav(interleaved, channels, RATE);
    }

    private static double lufsOfWav(byte[] wav) throws IOException {
        AudioDecoder.DecodedAudio audio = AudioDecoder.decodeWav(wav);
        return AudioImporter.measure(audio.monoOrInterleavedFloat(), audio.channels(), audio.sampleRate());
    }

    private static ImportSettings settings(String category, String codec) {
        return ImportSettings.of(Map.of(AudioImporter.KEY_CATEGORY, category, AudioImporter.KEY_CODEC, codec));
    }

    private static Map<String, String> meta(ImportResult result) {
        Map<String, String> map = new HashMap<>();
        for (String line : new String(result.artifacts().get(AudioImporter.ARTIFACT_META)).split("\n")) {
            int eq = line.indexOf('=');
            map.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return map;
    }

    /** Referenzmessung mit dem unabhängigen ebur128-Filter von ffmpeg. */
    private double ffmpegLufs(Path file) {
        FfmpegBridge.Result result = ffmpeg.ffmpeg(List.of("-nostats", "-i", file.toString(), "-af", "ebur128",
                "-f", "null", "-"));
        Matcher matcher = Pattern.compile("I:\\s+(-?[0-9.]+) LUFS").matcher(result.output());
        double value = Double.NaN;
        while (matcher.find()) {
            value = Double.parseDouble(matcher.group(1));
        }
        assertFalse(Double.isNaN(value), result.output());
        return value;
    }

    @Test
    void flacDecoderIsLosslessForIndependentAndMidSideStereo() throws IOException {
        int[][] pcm = music(0.6, 1.3, 7);
        for (boolean midSide : new boolean[] {false, true}) {
            byte[] flac = FlacTestEncoder.encode(pcm, RATE, 1152, midSide);
            AudioDecoder.DecodedAudio decoded = FlacDecoder.decode(flac);
            assertEquals(2, decoded.channels());
            assertEquals(RATE, decoded.sampleRate());
            assertEquals(pcm[0].length, decoded.frameCount());
            assertArrayEquals(interleave(pcm), exact(decoded), "midSide=" + midSide);
        }
    }

    @Test
    void flacDecoderHandlesMonoConstantBlocksAndRejectsTruncation() throws IOException {
        int[] mono = new int[5000];
        for (int i = 0; i < mono.length; i++) {
            mono[i] = i < 1200 ? 0 : (int) (12000 * Math.sin(i * 0.05));
        }
        byte[] flac = FlacTestEncoder.encode(new int[][] {mono}, 22050, 2048, false);
        AudioDecoder.DecodedAudio decoded = FlacDecoder.decode(flac);
        assertEquals(1, decoded.channels());
        assertArrayEquals(mono, exact(decoded));
        byte[] cut = Arrays.copyOf(flac, flac.length - 300);
        assertThrows(IOException.class, () -> FlacDecoder.decode(cut));
        assertThrows(IOException.class, () -> FlacDecoder.decode(new byte[] {1, 2, 3, 4, 5}));
    }

    @Test
    void flacDecoderMatchesReferenceEncoderBitExact(@TempDir Path dir) throws Exception {
        Path flacBinary = Path.of("/opt/homebrew/bin/flac");
        assumeTrue(Files.isExecutable(flacBinary), "Referenz-Encoder 'flac' nicht installiert");
        int[][] pcm = music(0.7, 2.0, 11);
        Path wavFile = dir.resolve("ref.wav");
        Files.write(wavFile, wav(pcm));
        Process process = new ProcessBuilder(flacBinary.toString(), "-8", "-f", "-s", "-o",
                dir.resolve("ref.flac").toString(), wavFile.toString()).redirectErrorStream(true).start();
        process.getInputStream().readAllBytes();
        assertEquals(0, process.waitFor());
        AudioDecoder.DecodedAudio decoded = FlacDecoder.decode(Files.readAllBytes(dir.resolve("ref.flac")));
        assertArrayEquals(interleave(pcm), exact(decoded));
    }

    @Test
    void bgmFromWavLandsWithinHalfLuOfMinus16ForQuietAndLoudSources() throws IOException {
        AudioImporter importer = new AudioImporter(ffmpeg);
        for (double amplitude : new double[] {0.02, 0.1, 0.9}) {
            byte[] source = wav(music(amplitude, 6.0, 3));
            ImportResult result = AssetImporter.execute(importer, AssetGuid.newGuid(), source,
                    settings("bgm", "pcm"));
            double measured = lufsOfWav(result.artifacts().get(AudioImporter.ARTIFACT_AUDIO_WAV));
            assertEquals(BGM_TARGET, measured, CRITERION_LU, "Amplitude " + amplitude);
            assertEquals(measured, Double.parseDouble(meta(result).get("output.lufs")), 0.05);
        }
    }

    @Test
    void bgmFromFlacLandsWithinHalfLuOfMinus16() throws IOException {
        byte[] flac = FlacTestEncoder.encode(music(0.05, 6.0, 5), RATE, 4096, true);
        ImportResult result = AssetImporter.execute(new AudioImporter(ffmpeg), AssetGuid.newGuid(), flac,
                settings("bgm", "pcm"));
        assertEquals(BGM_TARGET, lufsOfWav(result.artifacts().get(AudioImporter.ARTIFACT_AUDIO_WAV)),
                CRITERION_LU);
        assertEquals("flac", meta(result).get("source.format"));
    }

    @Test
    void categoriesUseTheirOwnTargets() throws IOException {
        byte[] source = wav(music(0.3, 6.0, 9));
        AudioImporter importer = new AudioImporter(ffmpeg);
        for (AudioImporter.Category category : AudioImporter.Category.values()) {
            ImportResult result = AssetImporter.execute(importer, AssetGuid.newGuid(), source,
                    settings(category.name().toLowerCase(java.util.Locale.ROOT), "pcm"));
            assertEquals(category.targetLufs(),
                    lufsOfWav(result.artifacts().get(AudioImporter.ARTIFACT_AUDIO_WAV)), CRITERION_LU);
        }
        assertEquals(-16.0, AudioImporter.Category.BGM.targetLufs());
    }

    @Test
    void peakySourceIsLimitedToTruePeakCeilingWhileKeepingTarget() throws IOException {
        int[][] pcm = music(0.03, 8.0, 13);
        for (int c = 0; c < 2; c++) {
            for (int i = 20000; i < pcm[c].length; i += 90000) {
                pcm[c][i] = 12000;
                pcm[c][i + 1] = -12000;
            }
        }
        ImportResult result = AssetImporter.execute(new AudioImporter(ffmpeg), AssetGuid.newGuid(), wav(pcm),
                settings("bgm", "pcm"));
        byte[] out = result.artifacts().get(AudioImporter.ARTIFACT_AUDIO_WAV);
        assertEquals(BGM_TARGET, lufsOfWav(out), CRITERION_LU);
        assertTrue(Double.parseDouble(meta(result).get("truepeak.dbtp")) <= -0.8,
                "True-Peak: " + meta(result).get("truepeak.dbtp"));
    }

    @Test
    void silenceUnknownFormatAndBadSettingsAreHandled() {
        AudioImporter importer = new AudioImporter(ffmpeg);
        ImportResult silence = AssetImporter.execute(importer, AssetGuid.newGuid(), wav(new int[2][RATE]),
                settings("bgm", "pcm"));
        assertEquals("-inf", meta(silence).get("output.lufs"));
        assertThrows(IllegalArgumentException.class, () -> AssetImporter.execute(importer, AssetGuid.newGuid(),
                new byte[] {9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9}, settings("bgm", "pcm")));
        assertThrows(IllegalArgumentException.class, () -> AssetImporter.execute(importer, AssetGuid.newGuid(),
                wav(music(0.1, 1, 1)), settings("bgm", "flac")));
    }

    @Test
    void bgmEncodedAsOggVorbisMeasuresMinus16InSeveralDecoders(@TempDir Path dir) throws IOException {
        assumeTrue(ffmpeg.isAvailable(), "ffmpeg nicht verfügbar");
        ImportResult result = AssetImporter.execute(new AudioImporter(ffmpeg), AssetGuid.newGuid(),
                wav(music(0.04, 8.0, 21)), settings("bgm", "vorbis"));
        byte[] ogg = result.artifacts().get(AudioImporter.ARTIFACT_AUDIO_OGG);
        AudioDecoder.DecodedAudio back = AudioDecoder.decodeOgg(ogg);
        double engineMeasured = AudioImporter.measure(back.monoOrInterleavedFloat(), back.channels(),
                back.sampleRate());
        assertEquals(BGM_TARGET, engineMeasured, CRITERION_LU, "Engine-Decoder (STB Vorbis)");
        Path file = dir.resolve("out.ogg");
        Files.write(file, ogg);
        assertEquals(BGM_TARGET, ffmpegLufs(file), CRITERION_LU, "ffmpeg ebur128 (unabhängige Referenz)");
    }

    @Test
    void bgmEncodedAsOpusMeasuresMinus16(@TempDir Path dir) throws IOException {
        assumeTrue(ffmpeg.hasEncoder("libopus"), "ffmpeg mit libopus nicht verfügbar");
        ImportResult result = AssetImporter.execute(new AudioImporter(ffmpeg), AssetGuid.newGuid(),
                FlacTestEncoder.encode(music(0.5, 8.0, 22), RATE, 4096, false), settings("bgm", "opus"));
        Path file = dir.resolve("out.opus.ogg");
        Files.write(file, result.artifacts().get(AudioImporter.ARTIFACT_AUDIO_OGG));
        assertEquals(BGM_TARGET, ffmpegLufs(file), CRITERION_LU);
    }

    @Test
    void mp3SourceIsImported(@TempDir Path dir) throws IOException {
        assumeTrue(ffmpeg.hasEncoder("libmp3lame"), "ffmpeg mit libmp3lame nicht verfügbar");
        Path wavFile = dir.resolve("in.wav");
        Path mp3 = dir.resolve("in.mp3");
        Files.write(wavFile, wav(music(0.2, 6.0, 31)));
        assertTrue(ffmpeg.ffmpeg(List.of("-i", wavFile.toString(), "-c:a", "libmp3lame", "-b:a", "192k",
                mp3.toString())).success());
        ImportResult result = AssetImporter.execute(new AudioImporter(ffmpeg), AssetGuid.newGuid(),
                Files.readAllBytes(mp3), settings("bgm", "pcm"));
        assertEquals(BGM_TARGET, lufsOfWav(result.artifacts().get(AudioImporter.ARTIFACT_AUDIO_WAV)),
                CRITERION_LU);
        assertEquals("mp3", meta(result).get("source.format"));
    }

    @Test
    void meterReferenceMatchesFfmpegForPcmOutput(@TempDir Path dir) throws IOException {
        assumeTrue(ffmpeg.isAvailable(), "ffmpeg nicht verfügbar");
        ImportResult result = AssetImporter.execute(new AudioImporter(ffmpeg), AssetGuid.newGuid(),
                wav(music(0.15, 8.0, 41)), settings("bgm", "pcm"));
        Path file = dir.resolve("out.wav");
        Files.write(file, result.artifacts().get(AudioImporter.ARTIFACT_AUDIO_WAV));
        double ours = lufsOfWav(result.artifacts().get(AudioImporter.ARTIFACT_AUDIO_WAV));
        assertEquals(ours, ffmpegLufs(file), 0.15, "Eigenes Messgerät weicht von ffmpeg ebur128 ab");
    }
}
