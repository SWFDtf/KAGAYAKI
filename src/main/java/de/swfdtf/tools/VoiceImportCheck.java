package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.audio.LoudnessMeter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Prüft angelieferte Sprachaufnahmen auf Stille am Anfang und Ende und auf die Lautheit nach ITU-R BS.1770
 * ({@code #2735}), damit das Untertitel-Timing nicht davonläuft.
 *
 * <p>Aufruf: {@code VoiceImportCheck <ordner>}; Exit-Code 1 bei Befunden.</p>
 */
public final class VoiceImportCheck {

    private static final double TARGET_LUFS = -16.0;
    private static final double TOLERANCE_LU = 2.0;
    private static final int MAX_SILENCE_MS = 500;
    // -50 dBFS: darunter gilt eine Aufnahme als still.
    private static final float SILENCE = 0.00316f;

    private VoiceImportCheck() {
    }

    /**
     * Prüft eine Aufnahme.
     *
     * @param file {@code .ogg} oder {@code .wav}
     * @return Befunde {@code VO_LEADING_SILENCE_EXCESS}, {@code VO_TRAILING_SILENCE_EXCESS},
     *         {@code VO_LOUDNESS_OFF}
     * @throws IOException wenn die Datei nicht lesbar ist
     */
    public static List<QaFinding> check(Path file) throws IOException {
        AudioDecoder.DecodedAudio audio = AudioDecoder.decode(file);
        float[] mono = audio.toMonoFloat();
        int first = 0;
        while (first < mono.length && Math.abs(mono[first]) < SILENCE) {
            first++;
        }
        int last = mono.length;
        while (last > first && Math.abs(mono[last - 1]) < SILENCE) {
            last--;
        }
        List<QaFinding> out = new ArrayList<>();
        String name = file.getFileName().toString();
        silence(out, "VO_LEADING_SILENCE_EXCESS", name, first, audio.sampleRate());
        if (first < mono.length) {
            silence(out, "VO_TRAILING_SILENCE_EXCESS", name, mono.length - last, audio.sampleRate());
        }
        LoudnessMeter meter = new LoudnessMeter(audio.sampleRate(), audio.channels());
        meter.processInterleaved(audio.monoOrInterleavedFloat(), audio.frameCount());
        double lufs = meter.integratedLufs();
        if (!(Math.abs(lufs - TARGET_LUFS) <= TOLERANCE_LU)) {
            out.add(new QaFinding("VO_LOUDNESS_OFF", VJavaLinter.Severity.WARNING, Double.isFinite(lufs)
                    ? String.format(Locale.ROOT, "%s: %.1f LUFS statt %.0f", name, lufs, TARGET_LUFS)
                    : name + ": Lautheit nicht messbar"));
        }
        return out;
    }

    private static void silence(List<QaFinding> out, String code, String name, int frames, int rate) {
        long ms = Math.round(frames * 1000.0 / rate);
        if (ms > MAX_SILENCE_MS) {
            out.add(new QaFinding(code, VJavaLinter.Severity.WARNING, name + ": " + ms + " ms Stille"));
        }
    }

    /**
     * Kommandozeile.
     *
     * @param args Ordner mit Aufnahmen
     * @throws IOException wenn eine Datei nicht lesbar ist
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("Aufruf: VoiceImportCheck <ordner>");
            System.exit(2);
        }
        List<Path> files;
        try (Stream<Path> walk = Files.walk(Path.of(args[0]))) {
            files = walk.filter(f -> f.toString().endsWith(".ogg") || f.toString().endsWith(".wav")).sorted()
                    .toList();
        }
        int findings = 0;
        for (Path file : files) {
            for (QaFinding finding : check(file)) {
                System.out.println(finding.code() + "\t" + finding.message());
                findings++;
            }
        }
        System.exit(findings == 0 ? 0 : 1);
    }
}
