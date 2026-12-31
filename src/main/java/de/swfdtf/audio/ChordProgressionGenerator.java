package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Akkordfolgen aus einer Skala ({@code #2186}): Markov-Schritte zwischen den Stufen, Spannung schaltet
 * dominantische Stufen frei. Stimmführung mit kleinsten Sprüngen, ohne parallele Quinten; der verminderte Akkord
 * kommt nur bei hoher Spannung vor.
 */
public final class ChordProgressionGenerator {

    // Übergangsgewichte je Stufe (I..VII).
    private static final int[][] NEXT = {
        {0, 2, 1, 4, 4, 3, 1}, {1, 0, 1, 1, 5, 1, 2}, {1, 1, 0, 4, 1, 4, 0}, {4, 2, 1, 0, 4, 1, 1},
        {6, 0, 1, 1, 0, 3, 0}, {1, 4, 1, 4, 2, 0, 0}, {6, 0, 2, 0, 1, 1, 0}};

    private ChordProgressionGenerator() {
    }

    /**
     * Erzeugt eine Folge dreistimmiger Akkorde.
     *
     * @param root    MIDI-Taste des Grundtons
     * @param scale   sieben Halbtonschritte ab Grundton, z. B. {@code {0,2,4,5,7,9,11}}
     * @param tension {@code 0..1}
     * @param length  Zahl der Akkorde
     * @param seed    Startwert
     * @return je Akkord drei Tasten, aufsteigend
     */
    public static List<int[]> generate(int root, int[] scale, double tension, int length, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        List<int[]> chords = new ArrayList<>();
        int degree = 0;
        int[] previous = null;
        while (chords.size() < length) {
            int[] voicing = voice(root, scale, degree, previous);
            if (voicing != null) {
                chords.add(voicing);
                previous = voicing;
            }
            degree = pick(NEXT[degree], scale, tension, random);
        }
        return chords;
    }

    private static int pick(int[] weights, int[] scale, double tension, SplittableRandom random) {
        double[] w = new double[7];
        double total = 0;
        for (int d = 0; d < 7; d++) {
            int fifth = Math.floorMod(scale[(d + 4) % 7] - scale[d], 12);
            boolean dissonant = fifth != 7;
            double factor = dissonant ? (tension > 0.7 ? tension - 0.7 : 0) : 1;
            if (d == 4) {
                factor *= 0.3 + tension;
            }
            w[d] = weights[d] * factor;
            total += w[d];
        }
        double at = random.nextDouble() * total;
        for (int d = 0; d < 7; d++) {
            at -= w[d];
            if (at < 0) {
                return d;
            }
        }
        return 0;
    }

    // Beste Umkehrung: kleinste Bewegung ohne parallele Quinten; null, wenn keine taugt.
    private static int[] voice(int root, int[] scale, int degree, int[] previous) {
        int[] classes = new int[3];
        for (int i = 0; i < 3; i++) {
            classes[i] = Math.floorMod(root + scale[(degree + 2 * i) % 7], 12);
        }
        int[] best = null;
        int bestCost = Integer.MAX_VALUE;
        for (int inversion = 0; inversion < 3; inversion++) {
            for (int base = root - 12; base <= root + 12; base++) {
                if (Math.floorMod(base, 12) != classes[inversion]) {
                    continue;
                }
                int[] notes = {base, 0, 0};
                for (int i = 1; i < 3; i++) {
                    notes[i] = notes[i - 1]
                            + Math.floorMod(classes[(inversion + i) % 3] - notes[i - 1], 12);
                }
                if (previous != null && hasParallelFifths(previous, notes)) {
                    continue;
                }
                int cost = 0;
                for (int i = 0; i < 3; i++) {
                    cost += Math.abs(notes[i] - (previous == null ? root : previous[i]));
                }
                if (cost < bestCost) {
                    bestCost = cost;
                    best = notes;
                }
            }
        }
        return best;
    }

    /**
     * Prüft, ob zwei Stimmen eine reine Quinte in derselben Richtung mitnehmen.
     *
     * @param from voriger Akkord
     * @param to   neuer Akkord
     * @return {@code true} bei Quintparallele
     */
    public static boolean hasParallelFifths(int[] from, int[] to) {
        for (int a = 0; a < from.length; a++) {
            for (int b = a + 1; b < from.length; b++) {
                int moveA = to[a] - from[a];
                int moveB = to[b] - from[b];
                if (Math.floorMod(from[b] - from[a], 12) == 7 && Math.floorMod(to[b] - to[a], 12) == 7
                        && moveA * moveB > 0) {
                    return true;
                }
            }
        }
        return false;
    }
}
