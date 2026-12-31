package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Findet doppelte oder nur im Pegel verschobene Audiodateien ({@code #2145}) über Hüllkurve und
 * Spektralverteilung, beide vom Pegel unabhängig.
 */
public final class AudioFingerprint {

    private static final int SEGMENTS = 64;
    private static final double[] FREQUENCIES = {110, 220, 330, 440, 660, 880, 1320, 1760, 2640, 3520, 5280, 7040};

    private AudioFingerprint() {
    }

    /**
     * Zwei Dateien mit gleichem Inhalt.
     *
     * @param first  erster Name
     * @param second zweiter Name
     */
    public record Duplicate(String first, String second) {
    }

    /**
     * Sucht Duplikate.
     *
     * @param files Name → dekodierte Datei, in stabiler Reihenfolge
     * @return alle Paare mit übereinstimmendem Abdruck
     */
    public static List<Duplicate> duplicates(Map<String, AudioDecoder.DecodedAudio> files) {
        List<String> names = List.copyOf(files.keySet());
        List<double[]> prints = names.stream().map(n -> print(files.get(n))).toList();
        List<Duplicate> found = new ArrayList<>();
        for (int a = 0; a < names.size(); a++) {
            for (int b = a + 1; b < names.size(); b++) {
                double seconds = files.get(names.get(a)).durationSeconds();
                if (Math.abs(seconds - files.get(names.get(b)).durationSeconds()) <= 0.01 * seconds
                        && similar(prints.get(a), prints.get(b))) {
                    found.add(new Duplicate(names.get(a), names.get(b)));
                }
            }
        }
        return found;
    }

    private static boolean similar(double[] a, double[] b) {
        double difference = 0;
        for (int i = 0; i < a.length; i++) {
            difference = Math.max(difference, Math.abs(a[i] - b[i]));
        }
        return difference < 0.02;
    }

    // Erst die Hüllkurve, dann die Bänder; beide auf Summe 1 normiert.
    private static double[] print(AudioDecoder.DecodedAudio audio) {
        float[] mono = audio.toMonoFloat();
        double[] print = new double[SEGMENTS + FREQUENCIES.length];
        for (int i = 0; i < mono.length; i++) {
            print[(int) ((long) i * SEGMENTS / mono.length)] += (double) mono[i] * mono[i];
        }
        for (int f = 0; f < FREQUENCIES.length; f++) {
            double coefficient = 2 * Math.cos(2 * Math.PI * FREQUENCIES[f] / audio.sampleRate());
            double s1 = 0;
            double s2 = 0;
            for (float x : mono) {
                double s = x + coefficient * s1 - s2;
                s2 = s1;
                s1 = s;
            }
            print[SEGMENTS + f] = Math.max(0, s1 * s1 + s2 * s2 - coefficient * s1 * s2);
        }
        normalize(print, 0, SEGMENTS);
        normalize(print, SEGMENTS, print.length);
        return print;
    }

    private static void normalize(double[] values, int from, int to) {
        double sum = 0;
        for (int i = from; i < to; i++) {
            sum += values[i];
        }
        for (int i = from; i < to && sum > 0; i++) {
            values[i] /= sum;
        }
    }
}
