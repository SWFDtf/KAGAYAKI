package de.swfdtf.tools;

import com.google.gson.Gson;
import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.StoryGraph;
import de.swfdtf.narrative.StoryNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Berechnet je Ending die minimale, maximale und mediane Wortanzahl aller Routen vom Start ({@code #4236}).
 *
 * <p>Eine Route ist ein einfacher Pfad (kein Knoten wiederholt sich) vom Startknoten bis zu einem Ending; die Route
 * endet am ersten Ending. Die Wortanzahl einer Route ist die Summe der Wortzahlen aller Knoten auf dem Pfad,
 * einschließlich Start und Ending.</p>
 *
 * <p><b>Median-Definition (ganzzahlig):</b> bei ungerader Routenzahl der mittlere Wert der sortierten Liste, bei
 * gerader Routenzahl das abgerundete arithmetische Mittel der beiden mittleren Werte.</p>
 */
public final class StoryRouteWordCounter {

    /** Obergrenze der aufgezählten Routen; darüber bricht die Analyse mit einer Ausnahme ab. */
    public static final int MAX_ROUTES = 100_000;

    private static final Gson GSON = new Gson();

    /**
     * Statistik für ein Ending.
     *
     * @param endingKey   Schlüssel des Endings
     * @param routeCount  Anzahl der Routen zu diesem Ending
     * @param minWords    kleinste Routenwortzahl
     * @param maxWords    größte Routenwortzahl
     * @param medianWords ganzzahliger Median (siehe Klassen-Javadoc)
     */
    public record EndingStats(String endingKey, int routeCount, int minWords, int maxWords, int medianWords) {
        /** Prüft die Komponenten. */
        public EndingStats {
            Objects.requireNonNull(endingKey, "endingKey");
        }
    }

    /**
     * Gesamtbericht, sortiert nach Ending-Schlüssel.
     *
     * @param entryKey Schlüssel des Startknotens
     * @param endings  Statistik je Ending
     */
    public record Report(String entryKey, List<EndingStats> endings) {
        /** Prüft die Komponenten und macht die Liste unveränderlich. */
        public Report {
            Objects.requireNonNull(entryKey, "entryKey");
            endings = List.copyOf(Objects.requireNonNull(endings, "endings"));
        }
    }

    /** Mutabler Zähler während der Pfadaufzählung. */
    private static final class Accumulator {
        private final List<Integer> totals = new ArrayList<>();
    }

    /** Erzeugt einen zustandslosen Zähler. */
    public StoryRouteWordCounter() {
        // Zustandslos: eine Instanz kann beliebig oft verwendet werden.
    }

    /**
     * Berechnet die Routenstatistik.
     *
     * @param graph          Graph
     * @param entryKey       Schlüssel des Startknotens
     * @param wordsByNodeKey Wortzahl je Knotenschlüssel; fehlende Schlüssel zählen als 0
     * @param endingKeys     Schlüssel aller Endings
     * @return Bericht
     * @throws IllegalArgumentException bei unbekanntem Start, negativen Wortzahlen oder kein Ending
     * @throws IllegalStateException    wenn mehr als {@link #MAX_ROUTES} Routen existieren
     */
    public Report analyze(StoryGraph graph, String entryKey, Map<String, Integer> wordsByNodeKey,
                          Set<String> endingKeys) {
        Objects.requireNonNull(graph, "graph");
        Objects.requireNonNull(wordsByNodeKey, "wordsByNodeKey");
        Objects.requireNonNull(endingKeys, "endingKeys");
        StoryNode entry = graph.nodeByKey(Objects.requireNonNull(entryKey, "entryKey"))
                .orElseThrow(() -> new IllegalArgumentException("unbekannter Startknoten: " + entryKey));
        int[] words = new int[graph.nodes().size()];
        for (StoryNode node : graph.nodes()) {
            int value = wordsByNodeKey.getOrDefault(node.key(), 0);
            if (value < 0) {
                throw new IllegalArgumentException("negative Wortzahl bei " + node.key());
            }
            words[node.id()] = value;
        }
        Map<String, Accumulator> perEnding = new TreeMap<>();
        for (String key : endingKeys) {
            if (graph.nodeByKey(key).isEmpty()) {
                throw new IllegalArgumentException("unbekanntes Ending: " + key);
            }
            perEnding.put(key, new Accumulator());
        }
        if (perEnding.isEmpty()) {
            throw new IllegalArgumentException("mindestens ein Ending ist erforderlich");
        }
        boolean[] onPath = new boolean[words.length];
        int[] routes = {0};
        walk(graph, entry.id(), 0, words, onPath, perEnding, routes);

        List<EndingStats> stats = new ArrayList<>();
        for (Map.Entry<String, Accumulator> entryStat : perEnding.entrySet()) {
            stats.add(statsFor(entryStat.getKey(), entryStat.getValue().totals));
        }
        stats.sort(Comparator.comparing(EndingStats::endingKey));
        return new Report(entryKey, stats);
    }

    /**
     * Serialisiert einen Bericht als kompaktes JSON.
     *
     * @param report Bericht
     * @return JSON-Text mit Feldern {@code entryKey} und {@code endings}
     */
    public String toJson(Report report) {
        return GSON.toJson(Objects.requireNonNull(report, "report"));
    }

    private static void walk(StoryGraph graph, int nodeId, int sum, int[] words, boolean[] onPath,
                             Map<String, Accumulator> perEnding, int[] routes) {
        int total = sum + words[nodeId];
        StoryNode node = graph.node(nodeId);
        if (isEnding(node, perEnding)) {
            routes[0]++;
            if (routes[0] > MAX_ROUTES) {
                throw new IllegalStateException("mehr als " + MAX_ROUTES + " Routen");
            }
            perEnding.get(node.key()).totals.add(total);
            return;
        }
        onPath[nodeId] = true;
        for (ChoiceEdge edge : graph.outgoing(nodeId)) {
            if (!onPath[edge.to()]) {
                walk(graph, edge.to(), total, words, onPath, perEnding, routes);
            }
        }
        onPath[nodeId] = false;
    }

    private static boolean isEnding(StoryNode node, Map<String, Accumulator> perEnding) {
        return perEnding.containsKey(node.key());
    }

    private static EndingStats statsFor(String endingKey, List<Integer> totals) {
        if (totals.isEmpty()) {
            return new EndingStats(endingKey, 0, 0, 0, 0);
        }
        List<Integer> sorted = totals.stream().sorted().toList();
        int n = sorted.size();
        int median = n % 2 == 1
                ? sorted.get(n / 2)
                : (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2;
        return new EndingStats(endingKey, n, sorted.get(0), sorted.get(n - 1), median);
    }
}
