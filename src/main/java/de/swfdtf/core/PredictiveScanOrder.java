package de.swfdtf.core;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Sortiert die Buchstaben fürs Switch-Scanning nach der Wahrscheinlichkeit nach dem vorigen Buchstaben
 * ({@code #2546}).
 */
public final class PredictiveScanOrder {

    private final Map<String, Integer> pairs = new HashMap<>();

    /**
     * Lernt Buchstabenfolgen aus einer Wortliste, z. B. den Texten des Spiels.
     *
     * @param words Wörter
     */
    public PredictiveScanOrder(List<String> words) {
        for (String word : words) {
            String upper = word.toUpperCase(Locale.ROOT);
            for (int i = 0; i + 1 < upper.length(); i++) {
                pairs.merge(upper.substring(i, i + 2), 1, Integer::sum);
            }
        }
    }

    /**
     * Liefert die Scan-Reihenfolge.
     *
     * @param previous zuletzt eingegebener Buchstabe
     * @return A bis Z, wahrscheinlichste zuerst, sonst alphabetisch
     */
    public List<Character> order(char previous) {
        char upper = Character.toUpperCase(previous);
        return "ABCDEFGHIJKLMNOPQRSTUVWXYZ".chars().mapToObj(c -> (char) c)
                .sorted(Comparator.comparingInt((Character c) -> -pairs.getOrDefault("" + upper + c, 0)))
                .toList();
    }
}
