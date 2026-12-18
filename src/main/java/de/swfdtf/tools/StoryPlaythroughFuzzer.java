package de.swfdtf.tools;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.StoryGraph;
import de.swfdtf.narrative.StoryNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.SplittableRandom;

/**
 * Deterministischer, grafikfreier Story-Fuzzer ({@code #4251}).
 *
 * <p>Simuliert Playthroughs über einen {@link StoryGraph}: Ausgehend vom Einstiegsknoten wird pro Schritt eine
 * ausgehende Kante gewählt, bis ein Ende (Knoten ohne Ausgang) oder das Schrittlimit erreicht ist. Jeder
 * Playthrough hat einen eigenen, aus Startseed und Laufnummer abgeleiteten Zufallsstrom, daher ist der Bericht
 * für gleiche Eingaben identisch. Jeder Lauf wird vollständig abgefangen; Fehler zählen als {@code failures}.</p>
 *
 * <p>Zwei Strategien: {@link Strategy#MONTE_CARLO} wählt gleichverteilt, {@link Strategy#COVERAGE_GUIDED}
 * bevorzugt die bisher seltenste Kante und bricht Gleichstände zufällig.</p>
 */
public final class StoryPlaythroughFuzzer {

    /** Auswahlstrategie für ausgehende Kanten. */
    public enum Strategy {
        /** Gleichverteilte Zufallswahl unter den ausgehenden Kanten. */
        MONTE_CARLO,
        /** Bevorzugt die bisher am seltensten besuchte Kante (Coverage-Guided). */
        COVERAGE_GUIDED
    }

    /**
     * Parameter eines Fuzz-Laufs.
     *
     * @param seed        Startseed; gleiche Werte liefern gleiche Berichte
     * @param playthroughs Anzahl simulierter Playthroughs (positiv)
     * @param maxSteps    Schrittlimit je Playthrough (positiv)
     * @param strategy    Auswahlstrategie
     */
    public record Options(long seed, int playthroughs, int maxSteps, Strategy strategy) {
        /** Prüft die Parameter. */
        public Options {
            Objects.requireNonNull(strategy, "strategy");
            if (playthroughs <= 0 || maxSteps <= 0) {
                throw new IllegalArgumentException("playthroughs und maxSteps müssen positiv sein");
            }
        }
    }

    /**
     * Ergebnis eines Fuzz-Laufs. Enthält keine Laufzeitwerte, damit der Bericht reproduzierbar bleibt.
     *
     * @param playthroughs     simulierte Playthroughs
     * @param completed        Läufe, die ein Ende erreichten
     * @param capped           Läufe, die das Schrittlimit erreichten
     * @param failures         Läufe, die mit einem Fehler abbrachen
     * @param firstFailure     Beschreibung des ersten Fehlers oder leer
     * @param steps            Summe aller Schritte
     * @param nodesVisited     besuchte Knoten
     * @param nodeCount        Knoten im Graphen
     * @param edgesVisited     besuchte Kanten
     * @param edgeCount        Kanten im Graphen
     */
    public record Report(int playthroughs, int completed, int capped, int failures, String firstFailure,
                         long steps, int nodesVisited, int nodeCount, int edgesVisited, int edgeCount) {
        /** Setzt leeren Fehlertext als Standard. */
        public Report {
            firstFailure = firstFailure != null ? firstFailure : "";
        }
    }

    /** Nicht instanziierbar. */
    private StoryPlaythroughFuzzer() {
    }

    /**
     * Simuliert Playthroughs über den Graphen.
     *
     * @param graph    Story-Graph
     * @param entryKey Schlüssel des Einstiegsknotens
     * @param options  Parameter
     * @return Bericht
     * @throws IllegalArgumentException wenn der Einstiegsknoten fehlt
     */
    public static Report fuzz(StoryGraph graph, String entryKey, Options options) {
        Objects.requireNonNull(graph, "graph");
        Objects.requireNonNull(entryKey, "entryKey");
        Objects.requireNonNull(options, "options");
        int entry = graph.nodeByKey(entryKey)
                .map(StoryNode::id)
                .orElseThrow(() -> new IllegalArgumentException("Einstiegsknoten fehlt: " + entryKey));
        List<ChoiceEdge> edges = graph.edges();
        int nodeCount = graph.nodes().size();
        int[][] outgoing = outgoingIndex(nodeCount, edges);
        int[] edgeVisits = new int[edges.size()];
        boolean[] nodeVisited = new boolean[nodeCount];
        int completed = 0;
        int capped = 0;
        int failures = 0;
        long steps = 0;
        String firstFailure = "";
        for (int run = 0; run < options.playthroughs(); run++) {
            SplittableRandom random = new SplittableRandom(options.seed() * 0x9E3779B97F4A7C15L + run);
            int node = entry;
            try {
                boolean ended = false;
                for (int step = 0; step < options.maxSteps() && !ended; step++) {
                    nodeVisited[node] = true;
                    int[] outs = outgoing[node];
                    if (outs.length == 0) {
                        completed++;
                        ended = true;
                    } else {
                        int edge = pick(outs, options.strategy(), edgeVisits, random);
                        edgeVisits[edge]++;
                        node = edges.get(edge).to();
                        steps++;
                    }
                }
                if (!ended) {
                    nodeVisited[node] = true;
                    if (outgoing[node].length == 0) {
                        completed++;
                    } else {
                        capped++;
                    }
                }
            } catch (Throwable t) {
                failures++;
                if (firstFailure.isEmpty()) {
                    firstFailure = "run " + run + ": " + t.getClass().getName() + ": " + t.getMessage();
                }
            }
        }
        int nodesVisited = 0;
        for (boolean visited : nodeVisited) {
            if (visited) {
                nodesVisited++;
            }
        }
        int edgesVisited = 0;
        for (int count : edgeVisits) {
            if (count > 0) {
                edgesVisited++;
            }
        }
        return new Report(options.playthroughs(), completed, capped, failures, firstFailure, steps,
                nodesVisited, nodeCount, edgesVisited, edges.size());
    }

    private static int[][] outgoingIndex(int nodeCount, List<ChoiceEdge> edges) {
        List<List<Integer>> lists = new ArrayList<>(nodeCount);
        for (int i = 0; i < nodeCount; i++) {
            lists.add(new ArrayList<>());
        }
        for (int i = 0; i < edges.size(); i++) {
            lists.get(edges.get(i).from()).add(i);
        }
        int[][] result = new int[nodeCount][];
        for (int i = 0; i < nodeCount; i++) {
            result[i] = lists.get(i).stream().mapToInt(Integer::intValue).toArray();
        }
        return result;
    }

    private static int pick(int[] outs, Strategy strategy, int[] edgeVisits, SplittableRandom random) {
        if (strategy == Strategy.MONTE_CARLO) {
            return outs[random.nextInt(outs.length)];
        }
        int best = Integer.MAX_VALUE;
        int ties = 0;
        int chosen = outs[0];
        for (int edge : outs) {
            int visits = edgeVisits[edge];
            if (visits < best) {
                best = visits;
                ties = 1;
                chosen = edge;
            } else if (visits == best) {
                ties++;
                if (random.nextInt(ties) == 0) {
                    chosen = edge;
                }
            }
        }
        return chosen;
    }
}
