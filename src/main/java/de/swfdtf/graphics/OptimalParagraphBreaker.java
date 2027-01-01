package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Absatzumbruch nach Knuth-Plass ({@code #2654}) mit Blocksatz-Grenzen ({@code #2665}): minimiert über den ganzen
 * Absatz die quadrierten Abweichungen statt Zeile für Zeile zu füllen.
 */
public final class OptimalParagraphBreaker {

    /**
     * Blocksatz-Grenzen als Faktoren der normalen Leerzeichenbreite und der Glyphenbreite.
     *
     * @param spaceMin kleinster Wortabstand
     * @param spaceMax größter Wortabstand
     * @param glyphScale größte Abweichung der Glyphenbreite, z. B. {@code 0.03}
     */
    public record Justification(double spaceMin, double spaceMax, double glyphScale) {
        /** Vorgabe: 0,75 bis 1,8 Leerzeichen, ±3 % Glyphen. */
        public static final Justification DEFAULT = new Justification(0.75, 1.8, 0.03);
    }

    /**
     * Eine Blocksatz-Zeile.
     *
     * @param words Wörter
     * @param spaceWidth Wortabstand
     * @param glyphScale waagrechter Faktor der Glyphen
     */
    public record Line(List<String> words, double spaceWidth, double glyphScale) {
    }

    private OptimalParagraphBreaker() {
    }

    /**
     * Bricht einen Absatz mit gleichmäßigen Zeilen um.
     *
     * @param text Absatz, Wörter durch Leerzeichen getrennt
     * @param width Zeilenbreite
     * @param measure Breitenmaß eines Textstücks
     * @return Zeilen mit minimaler Summe der quadrierten Restbreiten, die letzte zählt nicht mit
     */
    public static List<List<String>> wrap(String text, double width, ToDoubleFunction<String> measure) {
        String[] words = text.strip().split(" +");
        int n = words.length;
        double space = measure.applyAsDouble(" ");
        double[] cost = new double[n + 1];
        int[] next = new int[n + 1];
        Arrays.fill(cost, 0, n, Double.POSITIVE_INFINITY);
        for (int i = n - 1; i >= 0; i--) {
            double used = -space;
            for (int j = i; j < n; j++) {
                used += space + measure.applyAsDouble(words[j]);
                if (used > width && j > i) {
                    break;
                }
                double slack = Math.max(0, width - used);
                double total = (j == n - 1 ? 0 : slack * slack) + cost[j + 1];
                if (total < cost[i]) {
                    cost[i] = total;
                    next[i] = j + 1;
                }
            }
        }
        List<List<String>> lines = new ArrayList<>();
        for (int i = 0; i < n; i = next[i]) {
            lines.add(List.of(Arrays.copyOfRange(words, i, next[i])));
        }
        return lines;
    }

    /**
     * Blocksatz: Umbruch nur an Stellen, deren Wortabstand innerhalb der Grenzen bleibt, notfalls mit leicht
     * skalierten Glyphen. Die letzte Zeile bleibt linksbündig.
     *
     * @param text Absatz
     * @param width Zeilenbreite
     * @param measure Breitenmaß
     * @param limits Grenzen
     * @return Zeilen; unvermeidbare Überschreitungen (ein einzelnes Wort) bleiben ungestreckt
     */
    public static List<Line> justify(String text, double width, ToDoubleFunction<String> measure,
                                     Justification limits) {
        String[] words = text.strip().split(" +");
        int n = words.length;
        double space = measure.applyAsDouble(" ");
        double[] cost = new double[n + 1];
        Line[] best = new Line[n];
        int[] next = new int[n];
        Arrays.fill(cost, 0, n, Double.POSITIVE_INFINITY);
        for (int i = n - 1; i >= 0; i--) {
            double letters = 0;
            for (int j = i; j < n; j++) {
                letters += measure.applyAsDouble(words[j]);
                int gaps = j - i;
                boolean last = j == n - 1;
                double natural = letters + gaps * space;
                if (natural - gaps * space * (1 - limits.spaceMin()) - letters * limits.glyphScale() > width
                        && gaps > 0) {
                    break;
                }
                double factor = 1;
                double scale = 1;
                double penalty = 0;
                if (letters > 0 && (!last || natural > width)) {
                    factor = gaps == 0 ? 1 : (width - letters) / (gaps * space);
                    double clamped = Math.max(limits.spaceMin(), Math.min(limits.spaceMax(), factor));
                    scale = (width - gaps * space * clamped) / letters;
                    double allowed = Math.max(1 - limits.glyphScale(), Math.min(1 + limits.glyphScale(), scale));
                    factor = clamped;
                    // Reicht beides nicht, bleibt die Zeile möglich, aber nur, wenn es nicht anders geht.
                    penalty = Math.abs(scale - allowed) > 1e-9 ? 1e6 * (1 + Math.abs(scale - allowed)) : 0;
                    scale = allowed;
                    penalty += (factor - 1) * (factor - 1) * 100 + (scale - 1) * (scale - 1) * 1000;
                }
                if (penalty + cost[j + 1] < cost[i]) {
                    cost[i] = penalty + cost[j + 1];
                    next[i] = j + 1;
                    best[i] = new Line(List.of(Arrays.copyOfRange(words, i, j + 1)), space * factor, scale);
                }
            }
        }
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < n; i = next[i]) {
            lines.add(best[i]);
        }
        return lines;
    }
}
