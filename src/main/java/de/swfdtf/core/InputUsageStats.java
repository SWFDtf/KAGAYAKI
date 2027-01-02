package de.swfdtf.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Zählt Aktivierungen je Aktion einer Testsitzung ({@code #2568}).
 */
public final class InputUsageStats {

    private static final int TOP = 5;

    private final Map<String, Integer> counts = new TreeMap<>();

    /** Erzeugt die leere Statistik. */
    public InputUsageStats() {
    }

    /**
     * Zählt eine Aktivierung.
     *
     * @param actionId Aktion
     */
    public void activated(String actionId) {
        counts.merge(Objects.requireNonNull(actionId, "actionId"), 1, Integer::sum);
    }

    /**
     * Liefert die häufigsten fünf als Zeilen für das Overlay.
     *
     * @return etwa {@code "jump 12"}, häufigste zuerst
     */
    public List<String> topLines() {
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(TOP)
                .map(e -> e.getKey() + " " + e.getValue())
                .toList();
    }

    /**
     * Liefert den Export.
     *
     * @return CSV mit allen Aktionen
     */
    public String toCsv() {
        List<String> lines = new ArrayList<>();
        lines.add("action,count");
        counts.forEach((action, count) -> lines.add(action + "," + count));
        return String.join("\n", lines) + "\n";
    }
}
