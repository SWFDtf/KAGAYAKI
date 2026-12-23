package de.swfdtf.tools;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Erzeugt lokal und ohne Netzverbindung Platzhalter-Sprachclips für das Prototyping ({@code #1420}).
 *
 * <p>Jedes Zeichen belegt einen festen Zeitabschnitt von 80 ms bei Sprechtempo 1,0; Vokale werden als gedämpfte
 * Sinustöne in der gewählten Tonhöhe gesprochen, Konsonanten als kurzes leises Rauschen und Leerzeichen als Pause.
 * Die Länge der WAV-Datei ist damit exakt proportional zur Textlänge. Ausgabe ist 16-Bit-Mono-PCM mit
 * 16 kHz, ohne {@code java.awt}. Lip-Sync-Spuren erzeugt diese Klasse nicht.</p>
 */
public final class SyntheticSpeechPlaceholderGenerator {

    /** Abtastrate der Platzhalter-Clips in Hertz. */
    public static final int SAMPLE_RATE = 16_000;

    private static final int SLOT_FRAMES_AT_NORMAL_RATE = 1_280;
    private static final String VOWELS = "aeiouäöüAEIOUÄÖÜ";
    private static final double VOWEL_AMPLITUDE = 0.6;
    private static final double NOISE_AMPLITUDE = 0.15;
    private static final double FADE_FRACTION = 0.05;

    private SyntheticSpeechPlaceholderGenerator() {
    }

    /**
     * Sprechparameter eines Platzhalter-Clips.
     *
     * @param rate    Sprechtempo, 0,5 bis 2,0 (größer ist schneller)
     * @param pitchHz Grundfrequenz der Vokale in Hertz, 60 bis 400
     */
    public record Voice(double rate, double pitchHz) {

        /**
         * Prüft die Sprechparameter.
         *
         * @throws IllegalArgumentException wenn ein Wert außerhalb des zulässigen Bereichs liegt
         */
        public Voice {
            if (!(rate >= 0.5 && rate <= 2.0)) {
                throw new IllegalArgumentException("Sprechtempo muss zwischen 0,5 und 2,0 liegen");
            }
            if (!(pitchHz >= 60.0 && pitchHz <= 400.0)) {
                throw new IllegalArgumentException("Tonhöhe muss zwischen 60 und 400 Hz liegen");
            }
        }
    }

    /**
     * Anzahl der Sample-Frames für einen Text.
     *
     * @param text  Text, dessen Zeichen je einen Zeitabschnitt belegen
     * @param voice Sprechparameter
     * @return Anzahl der Frames (Länge in Samples bei Mono)
     */
    public static int frameCount(String text, Voice voice) {
        return text.length() * slotFrames(voice);
    }

    /**
     * Erzeugt einen Platzhalter-Clip als WAV-Datei.
     *
     * @param text  Text des Clips
     * @param voice Sprechparameter
     * @return vollständige RIFF/WAVE-Datei
     */
    public static byte[] generateWav(String text, Voice voice) {
        int slot = slotFrames(voice);
        short[] samples = new short[frameCount(text, voice)];
        double phase = 0.0;
        long noiseState = 0x9E3779B97F4A7C15L;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean vowel = VOWELS.indexOf(c) >= 0;
            boolean silent = Character.isWhitespace(c);
            double pitchStep = 2.0 * Math.PI * voice.pitchHz() / SAMPLE_RATE;
            for (int k = 0; k < slot; k++) {
                double value = 0.0;
                if (!silent) {
                    if (vowel) {
                        value = VOWEL_AMPLITUDE * Math.sin(phase);
                        phase += pitchStep;
                    } else {
                        noiseState = noiseState * 6364136223846793005L + 1442695040888963407L;
                        value = NOISE_AMPLITUDE * (((noiseState >>> 11) * 0x1.0p-53) * 2.0 - 1.0);
                    }
                }
                samples[i * slot + k] = (short) Math.round(value * envelope(k, slot) * Short.MAX_VALUE);
            }
        }
        return encodeWav(samples);
    }

    /**
     * Schreibt je Zeile einen Platzhalter-Clip als {@code line-NNN.wav} in ein Verzeichnis.
     *
     * @param lines  Textzeilen, eine Datei je Zeile
     * @param voice  Sprechparameter für alle Zeilen
     * @param outDir Zielverzeichnis, wird angelegt falls nötig
     * @return Pfade der geschriebenen Dateien in Zeilenreihenfolge
     * @throws IOException wenn eine Datei nicht geschrieben werden kann
     */
    public static List<Path> writeBatch(List<String> lines, Voice voice, Path outDir) throws IOException {
        Files.createDirectories(outDir);
        List<Path> written = new ArrayList<>(lines.size());
        for (int i = 0; i < lines.size(); i++) {
            Path target = outDir.resolve(String.format(Locale.ROOT, "line-%03d.wav", i + 1));
            Files.write(target, generateWav(lines.get(i), voice));
            written.add(target);
        }
        return written;
    }

    private static int slotFrames(Voice voice) {
        return (int) Math.round(SLOT_FRAMES_AT_NORMAL_RATE / voice.rate());
    }

    private static double envelope(int index, int length) {
        int fade = Math.max(1, (int) (length * FADE_FRACTION));
        if (index < fade) {
            return (double) index / fade;
        }
        if (index >= length - fade) {
            return (double) (length - 1 - index) / fade;
        }
        return 1.0;
    }

    private static byte[] encodeWav(short[] samples) {
        int data = samples.length * 2;
        ByteBuffer wav = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + data);
        wav.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
        wav.putShort((short) 1).putShort((short) 1).putInt(SAMPLE_RATE);
        wav.putInt(SAMPLE_RATE * 2);
        wav.putShort((short) 2).putShort((short) 16);
        wav.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(data);
        for (short sample : samples) {
            wav.putShort(sample);
        }
        return wav.array();
    }
}
