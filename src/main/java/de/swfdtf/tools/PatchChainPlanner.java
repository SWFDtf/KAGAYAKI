package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * Berechnet im Updater den Download-kleinsten Weg durch verfügbare {@code .vpatch}-Kanten ({@code #2843}).
 *
 * <p>Jede Kante beschreibt einen Patch von einer Version zur nächsten bzw. direkt zu einer späteren Version
 * (zusammengefasster Direkt-Patch). Die Kosten einer Kante sind ihre Download-Größe in Bytes. Der Algorithmus ist
 * Dijkstra mit deterministischer Tie-Break-Reihenfolge (weniger Schritte, dann Versionsname). Ein Direkt-Patch wird
 * gewählt, wenn er billiger ist als jede Kette über Zwischenversionen; das Zusammensetzen der Patch-Bytes selbst
 * übernimmt {@link VpakDeltaPatcher} und ist hier nicht enthalten. Zustandslos und thread-sicher.</p>
 */
public final class PatchChainPlanner {

    /**
     * Gerichtete Patch-Kante.
     *
     * @param from  Ausgangsversion
     * @param to    Zielversion
     * @param bytes Download-Größe des Patches in Bytes
     */
    public record Edge(String from, String to, long bytes) {

        /**
         * Validiert die Kante.
         */
        public Edge {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            if (bytes < 0) {
                throw new IllegalArgumentException("Patchgröße negativ: " + bytes);
            }
        }
    }

    /**
     * Gefundener Patch-Pfad.
     *
     * @param versions   Versionen entlang des Pfads, Start zuerst
     * @param totalBytes Summe der Download-Größen aller Kanten
     */
    public record Plan(List<String> versions, long totalBytes) {

        /**
         * Erzeugt einen unveränderlichen Plan.
         */
        public Plan {
            versions = List.copyOf(versions);
        }

        /**
         * Anzahl der anzuwendenden Patches.
         *
         * @return Anzahl der Kanten im Pfad
         */
        public int hops() {
            return versions.size() - 1;
        }
    }

    private record Node(String id, long cost, int hops) {
    }

    private PatchChainPlanner() {
    }

    /**
     * Sucht den Pfad mit minimaler Gesamtgröße von {@code from} nach {@code to}.
     *
     * @param edges verfügbare Patch-Kanten
     * @param from  installierte Version
     * @param to    Zielversion
     * @return bester Pfad oder leer, wenn keiner existiert
     * @throws ArithmeticException wenn die Summe der Kosten einen {@code long} überläuft
     */
    public static Optional<Plan> plan(Collection<Edge> edges, String from, String to) {
        Objects.requireNonNull(edges, "edges");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.equals(to)) {
            return Optional.of(new Plan(List.of(from), 0L));
        }
        Map<String, List<Edge>> adjacency = new HashMap<>();
        for (Edge edge : edges) {
            adjacency.computeIfAbsent(edge.from(), k -> new ArrayList<>()).add(edge);
        }
        Map<String, Long> distance = new HashMap<>();
        Map<String, String> previous = new HashMap<>();
        PriorityQueue<Node> queue = new PriorityQueue<>(
                Comparator.comparingLong(Node::cost).thenComparingInt(Node::hops).thenComparing(Node::id));
        distance.put(from, 0L);
        queue.add(new Node(from, 0L, 0));
        while (!queue.isEmpty()) {
            Node current = queue.poll();
            if (current.id().equals(to)) {
                break;
            }
            if (current.cost() > distance.get(current.id())) {
                continue;
            }
            for (Edge edge : adjacency.getOrDefault(current.id(), List.of())) {
                long next = Math.addExact(current.cost(), edge.bytes());
                Long known = distance.get(edge.to());
                if (known == null || next < known) {
                    distance.put(edge.to(), next);
                    previous.put(edge.to(), current.id());
                    queue.add(new Node(edge.to(), next, current.hops() + 1));
                }
            }
        }
        if (!distance.containsKey(to)) {
            return Optional.empty();
        }
        List<String> path = new ArrayList<>();
        for (String node = to; node != null; node = previous.get(node)) {
            path.add(node);
            if (node.equals(from)) {
                break;
            }
        }
        Collections.reverse(path);
        return Optional.of(new Plan(path, distance.get(to)));
    }
}
