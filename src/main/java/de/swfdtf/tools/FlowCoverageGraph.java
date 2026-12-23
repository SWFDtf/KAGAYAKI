package de.swfdtf.tools;

import de.swfdtf.parser.ScriptRuntime;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Färbt den Story-Flow-Graphen nach Besuchsabdeckung aggregierter Playtests ({@code #1331}).
 *
 * <p>Ein Playtest-Log ist die Folge der betretenen Labels. Eine Kante gilt nur dann als besucht, wenn beide
 * Labels in einem Log unmittelbar aufeinander folgen; die Prozentzahl ist der Anteil der Logs. Grün = alle
 * Logs, Bernstein = ein Teil, Rot = keiner (0 %). Mehrere Kanten zwischen denselben Labels teilen die Zahl.</p>
 */
public final class FlowCoverageGraph {

    /** Farbstufe. */
    public enum Shade {
        /** In allen Logs. */
        GREEN("#2e9d4f"),
        /** In einem Teil der Logs. */
        AMBER("#d89b00"),
        /** Nie besucht. */
        RED("#c0392b");

        private final String hex;

        Shade(String hex) {
            this.hex = hex;
        }

        /**
         * Liefert die Farbe.
         *
         * @return Hex-Farbe
         */
        public String hex() {
            return hex;
        }
    }

    /**
     * Abdeckung eines Elements.
     *
     * @param percent Anteil der Logs in Prozent
     * @param shade   Farbstufe
     */
    public record Coverage(double percent, Shade shade) {
    }

    /**
     * Gefärbter Graph.
     *
     * @param labels Abdeckung je Label
     * @param edges  Abdeckung je Kante (ohne die synthetische Einstiegskante und Screen-Kanten)
     */
    public record Result(Map<String, Coverage> labels, Map<ScriptFlowGraphExporter.FlowEdge, Coverage> edges) {

        /**
         * Rendert den Graphen als Mermaid-Flowchart mit Farben.
         *
         * @return Mermaid-Text
         */
        public String toMermaid() {
            StringBuilder out = new StringBuilder("flowchart TD\n");
            labels.forEach((name, c) -> out.append(String.format(Locale.ROOT,
                    "    l_%s[\"%s %.0f %%\"]%n    style l_%s stroke:%s,stroke-width:3px%n",
                    name, name, c.percent(), name, c.shade().hex())));
            int[] index = {0};
            edges.forEach((edge, c) -> out.append(String.format(Locale.ROOT,
                    "    l_%s -->|\"%.0f %%\"| l_%s%n    linkStyle %d stroke:%s%n",
                    edge.fromLabel(), c.percent(), edge.toLabel(), index[0]++, c.shade().hex())));
            return out.toString();
        }
    }

    private FlowCoverageGraph() {
    }

    /**
     * Schreibt jedes betretene Label der Laufzeit in {@code log}. Vor {@link ScriptRuntime#start()} aufrufen.
     *
     * @param runtime Laufzeit
     * @param log     Ziel
     */
    public static void record(ScriptRuntime runtime, List<String> log) {
        runtime.setLabelListener(log::add);
    }

    /**
     * Berechnet die Abdeckung.
     *
     * @param graph Flow-Graph
     * @param logs  Playtest-Logs
     * @return gefärbter Graph
     */
    public static Result analyze(ScriptFlowGraphExporter.FlowGraph graph, List<List<String>> logs) {
        Objects.requireNonNull(graph, "graph");
        List<List<String>> copy = new ArrayList<>(logs);
        Map<String, Coverage> labels = new LinkedHashMap<>();
        for (String label : graph.labels()) {
            labels.put(label, coverage(copy.stream().filter(log -> log.contains(label)).count(), copy.size()));
        }
        Map<ScriptFlowGraphExporter.FlowEdge, Coverage> edges = new LinkedHashMap<>();
        for (ScriptFlowGraphExporter.FlowEdge edge : graph.edges()) {
            if (graph.labels().contains(edge.fromLabel()) && graph.labels().contains(edge.toLabel())) {
                long hits = copy.stream().filter(log -> follows(log, edge.fromLabel(), edge.toLabel())).count();
                edges.put(edge, coverage(hits, copy.size()));
            }
        }
        return new Result(labels, edges);
    }

    private static boolean follows(List<String> log, String from, String to) {
        for (int i = 1; i < log.size(); i++) {
            if (log.get(i - 1).equals(from) && log.get(i).equals(to)) {
                return true;
            }
        }
        return false;
    }

    private static Coverage coverage(long hits, int total) {
        if (hits == 0) {
            return new Coverage(0.0, Shade.RED);
        }
        return new Coverage(hits * 100.0 / total, hits == total ? Shade.GREEN : Shade.AMBER);
    }
}
