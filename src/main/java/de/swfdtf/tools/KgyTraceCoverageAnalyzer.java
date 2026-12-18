package de.swfdtf.tools;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.StoryGraph;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Aggregiert {@code .kgytrace}-Playthrough-Logs zu Knoten-, Kanten- und Choice-Abdeckung ({@code #4237}).
 *
 * <p><b>Trace-Format (Text, UTF-8):</b> je Zeile ein Eintrag. {@code N <id>} markiert einen besuchten Knoten,
 * {@code E <id>} eine durchlaufene Kante. Leere Zeilen und Zeilen, die mit {@code #} beginnen, werden ignoriert.
 * Jede andere Zeile, unbekannte IDs und Verstöße gegen die Grenzen werden abgelehnt.</p>
 *
 * <p>Die Choice-Abdeckung betrachtet nur Kanten der Art {@link ChoiceEdge.Kind#CHOICE}. Prozentwerte sind
 * {@code covered * 100.0 / total}; bei {@code total == 0} ist der Wert {@code 100.0}.</p>
 */
public final class KgyTraceCoverageAnalyzer {

    /** Obergrenze der Dateigröße in Bytes. */
    public static final int MAX_TRACE_BYTES = 4 * 1024 * 1024;
    /** Obergrenze der Zeilen je Trace. */
    public static final int MAX_TRACE_LINES = 1_000_000;

    /**
     * Abdeckungsbericht über alle übergebenen Traces.
     *
     * @param nodeCount            Anzahl der Knoten im Graphen
     * @param coveredNodes         Anzahl besuchter Knoten
     * @param nodePercent          Knotenabdeckung in Prozent
     * @param edgeCount            Anzahl der Kanten
     * @param coveredEdges         Anzahl durchlaufener Kanten
     * @param edgePercent          Kantenabdeckung in Prozent
     * @param choiceCount          Anzahl der Choice-Kanten
     * @param coveredChoices       Anzahl durchlaufener Choice-Kanten
     * @param choicePercent        Choice-Abdeckung in Prozent
     * @param uncoveredChoiceIds   IDs ungetesteter Choice-Kanten, aufsteigend sortiert
     */
    public record Report(
            int nodeCount, int coveredNodes, double nodePercent,
            int edgeCount, int coveredEdges, double edgePercent,
            int choiceCount, int coveredChoices, double choicePercent,
            List<Integer> uncoveredChoiceIds) {

        /** Prüft die Komponenten und macht die Liste unveränderlich. */
        public Report {
            uncoveredChoiceIds = List.copyOf(Objects.requireNonNull(uncoveredChoiceIds, "uncoveredChoiceIds"));
        }
    }

    /** Nicht instanziierbar. */
    private KgyTraceCoverageAnalyzer() {
    }

    /**
     * Aggregiert mehrere Traces eines Builds.
     *
     * @param graph  Graph, zu dem die Traces gehören
     * @param traces Trace-Texte (je ein Playthrough)
     * @return Abdeckungsbericht
     * @throws IllegalArgumentException bei Format-, Grenz- oder ID-Verstößen
     */
    public static Report analyze(StoryGraph graph, Collection<String> traces) {
        Objects.requireNonNull(graph, "graph");
        Objects.requireNonNull(traces, "traces");
        BitSet nodes = new BitSet(graph.nodes().size());
        BitSet edges = new BitSet(graph.edges().size());
        for (String trace : traces) {
            parseInto(graph, Objects.requireNonNull(trace, "trace"), nodes, edges);
        }
        int choiceCount = 0;
        int coveredChoices = 0;
        List<Integer> uncovered = new ArrayList<>();
        for (ChoiceEdge edge : graph.edges()) {
            if (edge.kind() != ChoiceEdge.Kind.CHOICE) {
                continue;
            }
            choiceCount++;
            if (edges.get(edge.id())) {
                coveredChoices++;
            } else {
                uncovered.add(edge.id());
            }
        }
        return new Report(
                graph.nodes().size(), nodes.cardinality(), percent(nodes.cardinality(), graph.nodes().size()),
                graph.edges().size(), edges.cardinality(), percent(edges.cardinality(), graph.edges().size()),
                choiceCount, coveredChoices, percent(coveredChoices, choiceCount),
                uncovered);
    }

    private static void parseInto(StoryGraph graph, String trace, BitSet nodes, BitSet edges) {
        if (trace.getBytes(StandardCharsets.UTF_8).length > MAX_TRACE_BYTES) {
            throw new IllegalArgumentException("Trace größer als " + MAX_TRACE_BYTES + " Bytes");
        }
        String[] lines = trace.split("\n", -1);
        if (lines.length > MAX_TRACE_LINES) {
            throw new IllegalArgumentException("Trace hat mehr als " + MAX_TRACE_LINES + " Zeilen");
        }
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\s+");
            if (parts.length != 2) {
                throw new IllegalArgumentException("ungültige Trace-Zeile: " + line);
            }
            int id = parseId(parts[1], line);
            switch (parts[0]) {
                case "N" -> {
                    checkRange(id, graph.nodes().size(), line);
                    nodes.set(id);
                }
                case "E" -> {
                    checkRange(id, graph.edges().size(), line);
                    edges.set(id);
                }
                default -> throw new IllegalArgumentException("unbekannter Eintragstyp: " + line);
            }
        }
    }

    private static int parseId(String text, String line) {
        if (text.length() > 9 || !text.chars().allMatch(Character::isDigit)) {
            throw new IllegalArgumentException("ungültige ID in Zeile: " + line);
        }
        return Integer.parseInt(text);
    }

    private static void checkRange(int id, int size, String line) {
        if (id >= size) {
            throw new IllegalArgumentException("unbekannte ID " + id + " in Zeile: " + line);
        }
    }

    private static double percent(int covered, int total) {
        return total == 0 ? 100.0 : covered * 100.0 / total;
    }
}
