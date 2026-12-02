package de.swfdtf.assets;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.audio.LoudnessMeter;
import de.swfdtf.audio.TruePeakLimiter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Audio-Importer mit EBU-R128-Normalisierung ({@code #5637}): liest WAV, FLAC (reines Java), MP3 und Ogg Vorbis,
 * misst die gegatete integrierte Lautheit ({@link LoudnessMeter}, ITU-R BS.1770-4), verstärkt auf die Ziel-Lautheit
 * der {@link Category} (BGM −16 LUFS) und begrenzt Spitzen über den {@link TruePeakLimiter} (−1 dBTP).
 *
 * <p>Die Verstärkung wird iterativ nachgeregelt, bis die gemessene Lautheit des <em>Ergebnisses</em> höchstens
 * {@value #TOLERANCE_LU} LU vom Ziel abweicht; bei den verlustbehafteten Codecs wird dazu das tatsächlich kodierte
 * Artefakt zurückgelesen und gemessen. Ausgabe je Einstellung {@value #KEY_CODEC}: {@code vorbis} (Ogg Vorbis,
 * Standard), {@code opus} (Ogg Opus) oder {@code pcm} (16-Bit-WAV). Vorbis/Opus-Kodierung sowie MP3-Dekodierung
 * laufen über die {@link FfmpegBridge}, weil das JDK weder Encoder noch MP3-Decoder bietet; fehlt {@code ffmpeg},
 * wird mit {@link IllegalStateException} abgebrochen (WAV/FLAC mit {@code pcm} bleiben ohne externe Programme
 * möglich). Artefakte: {@value #ARTIFACT_AUDIO_OGG} bzw. {@value #ARTIFACT_AUDIO_WAV} und {@value #ARTIFACT_META}.</p>
 */
public final class AudioImporter implements AssetImporter {

    /** Importer-ID. */
    public static final String ID = "kagayaki.audio.normalized";

    /** Artefaktname bei Vorbis/Opus. */
    public static final String ARTIFACT_AUDIO_OGG = "audio.ogg";

    /** Artefaktname bei PCM. */
    public static final String ARTIFACT_AUDIO_WAV = "audio.wav";

    /** Artefaktname der Messwerte (Schlüssel=Wert je Zeile). */
    public static final String ARTIFACT_META = "audio.meta";

    /** Einstellung: Kategorie ({@code bgm}, {@code se}, {@code voice}). */
    public static final String KEY_CATEGORY = "audio.category";

    /** Einstellung: Zielcodec ({@code vorbis}, {@code opus}, {@code pcm}). */
    public static final String KEY_CODEC = "audio.codec";

    /** Einstellung: Bitrate in kbit/s für Vorbis/Opus. */
    public static final String KEY_KBPS = "audio.kbps";

    /** Zulässige Abweichung der gemessenen Lautheit vom Ziel in LU. */
    public static final double TOLERANCE_LU = 0.2;

    private static final int MAX_ITERATIONS = 5;
    private static final double MAX_GAIN_DB = 48.0;

    /** Audiokategorie mit Ziel-Lautheit. */
    public enum Category {
        /** Hintergrundmusik, −16 LUFS. */
        BGM(-16.0),
        /** Soundeffekte, −20 LUFS. */
        SE(-20.0),
        /** Sprachausgabe, −19 LUFS. */
        VOICE(-19.0);

        private final double targetLufs;

        Category(double targetLufs) {
            this.targetLufs = targetLufs;
        }

        /**
         * Ziel-Lautheit.
         *
         * @return integrierte Lautheit in LUFS
         */
        public double targetLufs() {
            return targetLufs;
        }
    }

    /**
     * Ergebnis der Normalisierung.
     *
     * @param samples interleavte, verstärkte (und ggf. begrenzte) Float-Samples
     * @param sourceLufs gemessene Lautheit vor der Verstärkung
     * @param outputLufs gemessene Lautheit der Samples
     * @param gainDb angewandte Verstärkung in dB
     * @param truePeakDbtp True-Peak der Samples
     */
    public record Normalized(float[] samples, double sourceLufs, double outputLufs, double gainDb,
                             double truePeakDbtp) {
    }

    private final FfmpegBridge bridge;

    /**
     * Erzeugt einen Importer.
     *
     * @param bridge Prozessbrücke für MP3-Dekodierung und Vorbis/Opus-Kodierung
     */
    public AudioImporter(FfmpegBridge bridge) {
        this.bridge = Objects.requireNonNull(bridge, "bridge");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int version() {
        return 1;
    }

    @Override
    public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
        Category category = Category.valueOf(settings.get(KEY_CATEGORY, "bgm").toUpperCase(Locale.ROOT));
        String codec = settings.get(KEY_CODEC, "vorbis").toLowerCase(Locale.ROOT);
        int kbps = settings.getInt(KEY_KBPS, 160);
        if (!List.of("vorbis", "opus", "pcm").contains(codec) || kbps < 32 || kbps > 510) {
            throw new IllegalArgumentException("Ungültige Audioeinstellungen: codec=" + codec + " kbps=" + kbps);
        }
        String format;
        AudioDecoder.DecodedAudio decoded;
        try {
            if (FlacDecoder.isFlac(source)) {
                format = "flac";
                decoded = FlacDecoder.decode(source);
            } else if (isWav(source)) {
                format = "wav";
                decoded = AudioDecoder.decodeWav(source);
            } else if (isOgg(source)) {
                format = "ogg";
                decoded = AudioDecoder.decodeOgg(source);
            } else if (isMp3(source)) {
                format = "mp3";
                decoded = decodeViaFfmpeg(source);
            } else {
                throw new IllegalArgumentException("Unbekanntes Audioformat (erwartet WAV, FLAC, MP3 oder Ogg)");
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Audio nicht lesbar: " + e.getMessage(), e);
        }
        float[] samples = decoded.monoOrInterleavedFloat();
        int channels = decoded.channels();
        int rate = decoded.sampleRate();
        double sourceLufs = measure(samples, channels, rate);
        Normalized result = normalize(samples, channels, rate, category.targetLufs());
        byte[] artifact;
        String artifactName;
        double finalLufs = result.outputLufs();
        double finalGain = result.gainDb();
        if (codec.equals("pcm")) {
            artifactName = ARTIFACT_AUDIO_WAV;
            artifact = AudioDecoder.encodeWav(AudioDecoder.floatToPcm16(result.samples()), channels, rate);
            finalLufs = measure(AudioDecoder.pcm16ToFloat(AudioDecoder.floatToPcm16(result.samples())),
                    channels, rate);
        } else {
            artifactName = ARTIFACT_AUDIO_OGG;
            float[] working = result.samples();
            artifact = encode(working, channels, rate, codec, kbps);
            for (int i = 0; i < MAX_ITERATIONS; i++) {
                AudioDecoder.DecodedAudio back;
                try {
                    back = decodeViaFfmpeg(artifact);
                } catch (IOException e) {
                    throw new IllegalArgumentException("Kodiertes Audio nicht lesbar: " + e.getMessage(), e);
                }
                finalLufs = measure(back.monoOrInterleavedFloat(), back.channels(), back.sampleRate());
                double error = category.targetLufs() - finalLufs;
                if (Math.abs(error) <= TOLERANCE_LU / 2.0 || !Double.isFinite(error)) {
                    break;
                }
                finalGain += error;
                working = scaled(working, error);
                artifact = encode(working, channels, rate, codec, kbps);
            }
        }
        context.writeArtifact(artifactName, artifact);
        String meta = "category=" + category.name().toLowerCase(Locale.ROOT)
                + "\ntarget.lufs=" + format(category.targetLufs())
                + "\nsource.format=" + format
                + "\nsource.lufs=" + format(sourceLufs)
                + "\noutput.lufs=" + format(finalLufs)
                + "\ngain.db=" + format(finalGain)
                + "\ntruepeak.dbtp=" + format(result.truePeakDbtp())
                + "\ncodec=" + codec
                + "\nchannels=" + channels
                + "\nsamplerate=" + rate + "\n";
        context.writeArtifact(ARTIFACT_META, meta.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Misst die gegatete integrierte Lautheit interleavter Samples.
     *
     * @param interleaved interleavte Samples in {@code [-1, 1]}
     * @param channels Kanalzahl
     * @param sampleRate Abtastrate in Hz
     * @return integrierte Lautheit in LUFS ({@code -Infinity} bei Stille)
     */
    public static double measure(float[] interleaved, int channels, int sampleRate) {
        LoudnessMeter meter = new LoudnessMeter(sampleRate, channels);
        meter.processInterleaved(interleaved, interleaved.length / channels);
        return meter.integratedLufs();
    }

    /**
     * Verstärkt Samples auf eine Ziel-Lautheit und begrenzt den True-Peak auf −1 dBTP. Die Verstärkung wird
     * nachgeregelt, bis die Lautheit des begrenzten Ergebnisses höchstens {@value #TOLERANCE_LU} LU / 2 abweicht
     * (oder die Begrenzung das Ziel unerreichbar macht).
     *
     * @param interleaved interleavte Quellsamples
     * @param channels Kanalzahl
     * @param sampleRate Abtastrate in Hz
     * @param targetLufs Ziel-Lautheit in LUFS
     * @return Ergebnis mit gemessenen Werten
     */
    public static Normalized normalize(float[] interleaved, int channels, int sampleRate, double targetLufs) {
        double sourceLufs = measure(interleaved, channels, sampleRate);
        if (!Double.isFinite(sourceLufs)) {
            return new Normalized(interleaved.clone(), sourceLufs, sourceLufs, 0.0, Double.NEGATIVE_INFINITY);
        }
        double gain = Math.min(MAX_GAIN_DB, Math.max(-MAX_GAIN_DB, targetLufs - sourceLufs));
        float[] best = interleaved;
        double bestLufs = sourceLufs;
        double bestPeak = Double.NEGATIVE_INFINITY;
        double bestGain = 0.0;
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            float[] out = scaled(interleaved, gain);
            double peak = limit(out, channels, sampleRate);
            double lufs = measure(out, channels, sampleRate);
            best = out;
            bestLufs = lufs;
            bestPeak = peak;
            bestGain = gain;
            double error = targetLufs - lufs;
            if (Math.abs(error) <= TOLERANCE_LU / 4.0 || gain >= MAX_GAIN_DB && error > 0) {
                break;
            }
            gain = Math.min(MAX_GAIN_DB, gain + error);
        }
        return new Normalized(best, sourceLufs, bestLufs, bestGain, bestPeak);
    }

    private static float[] scaled(float[] in, double gainDb) {
        float factor = (float) Math.pow(10.0, gainDb / 20.0);
        float[] out = new float[in.length];
        for (int i = 0; i < in.length; i++) {
            out[i] = in[i] * factor;
        }
        return out;
    }

    /** Begrenzt in place auf −1 dBTP und gibt den resultierenden True-Peak zurück. */
    private static double limit(float[] interleaved, int channels, int sampleRate) {
        int frames = interleaved.length / channels;
        TruePeakLimiter limiter = new TruePeakLimiter(sampleRate, channels);
        int latency = limiter.latencyFrames();
        float[][] planar = new float[channels][frames + latency];
        for (int i = 0; i < frames; i++) {
            for (int c = 0; c < channels; c++) {
                planar[c][i] = interleaved[i * channels + c];
            }
        }
        limiter.processPlanar(planar, 0, frames + latency);
        for (int i = 0; i < frames; i++) {
            for (int c = 0; c < channels; c++) {
                interleaved[i * channels + c] = planar[c][i + latency];
            }
        }
        LoudnessMeter meter = new LoudnessMeter(sampleRate, channels);
        meter.processInterleaved(interleaved, frames);
        meter.processInterleaved(new float[channels * 64], 64);
        return meter.truePeakDbtp();
    }

    private byte[] encode(float[] samples, int channels, int rate, String codec, int kbps) {
        Path dir = null;
        try {
            dir = Files.createTempDirectory("kagayaki-audio");
            Path in = dir.resolve("in.wav");
            Path out = dir.resolve("out.ogg");
            Files.write(in, AudioDecoder.encodeWav(AudioDecoder.floatToPcm16(samples), channels, rate));
            List<String> args = codec.equals("opus")
                    ? List.of("-i", in.toString(), "-c:a", "libopus", "-b:a", kbps + "k", "-ar", "48000",
                            "-f", "ogg", out.toString())
                    : List.of("-i", in.toString(), "-c:a", "vorbis", "-strict", "-2", "-b:a", kbps + "k",
                            "-f", "ogg", out.toString());
            FfmpegBridge.Result result = bridge.ffmpeg(args);
            if (!result.success() || !Files.isRegularFile(out)) {
                throw new IllegalArgumentException("ffmpeg-Kodierung (" + codec + ") fehlgeschlagen: "
                        + result.output().trim());
            }
            return Files.readAllBytes(out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            deleteQuietly(dir);
        }
    }

    private AudioDecoder.DecodedAudio decodeViaFfmpeg(byte[] bytes) throws IOException {
        Path dir = Files.createTempDirectory("kagayaki-audio");
        try {
            Path in = dir.resolve("in.bin");
            Path out = dir.resolve("out.wav");
            Files.write(in, bytes);
            FfmpegBridge.Result result = bridge.ffmpeg(List.of("-i", in.toString(), "-vn", "-c:a", "pcm_f32le",
                    "-f", "wav", out.toString()));
            if (!result.success() || !Files.isRegularFile(out)) {
                throw new IOException("ffmpeg-Dekodierung fehlgeschlagen: " + result.output().trim());
            }
            return AudioDecoder.decodeWav(Files.readAllBytes(out));
        } finally {
            deleteQuietly(dir);
        }
    }

    private static boolean isWav(byte[] b) {
        return b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'A' && b[10] == 'V' && b[11] == 'E';
    }

    private static boolean isOgg(byte[] b) {
        return b.length >= 4 && b[0] == 'O' && b[1] == 'g' && b[2] == 'g' && b[3] == 'S';
    }

    private static boolean isMp3(byte[] b) {
        if (b.length >= 3 && b[0] == 'I' && b[1] == 'D' && b[2] == '3') {
            return true;
        }
        return b.length >= 2 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xE0) == 0xE0;
    }

    private static String format(double value) {
        return Double.isFinite(value) ? String.format(Locale.ROOT, "%.3f", value) : "-inf";
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException ignored) {
            // Temporäres Verzeichnis; Aufräumfehler sind unkritisch.
        }
    }
}
