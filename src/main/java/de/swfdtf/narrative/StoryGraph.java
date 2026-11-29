package de.swfdtf.narrative;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Kanonischer, unveränderlicher Story-Flowchart-IR ({@code #4222}): gerichteter Graph aus {@link SceneNode}s und
 * {@link MergeJoinNode}s, verbunden durch {@link ChoiceEdge}s mit optionalen {@link ConditionGuard}s.
 *
 * <p><b>Deterministische Topologie-IDs:</b> {@link Builder#build()} nummeriert Knoten per Breitensuche ab den
 * Wurzeln (Knoten ohne eingehende Kanten, nach Schlüssel sortiert); ausgehende Kanten werden dabei in einer festen
 * Reihenfolge (Art, Text, Bedingung, Zeile, Zielschlüssel) besucht, nicht erreichte Knoten folgen nach Schlüssel.
 * Kanten-IDs folgen der Quellknoten-ID und derselben Kantenordnung. Gleicher Inhalt ergibt damit unabhängig von der
 * Einfügereihenfolge identische IDs und identische Bytes in {@link StoryGraphCodec}.</p>
 */
public final class StoryGraph {

    private final List<StoryNode> nodes;
    private final List<ChoiceEdge> edges;
    private final Map<String, StoryNode> byKey;
    private final List<List<ChoiceEdge>> outgoing;
    private final List<List<ChoiceEdge>> incoming;

    StoryGraph(List<StoryNode> nodes, List<ChoiceEdge> edges) {
        this.nodes = List.copyOf(nodes);
        this.edges = List.copyOf(edges);
        Map<String, StoryNode> keys = new HashMap<>();
        List<List<ChoiceEdge>> out = new ArrayList<>();
        List<List<ChoiceEdge>> in = new ArrayList<>();
        for (int i = 0; i < this.nodes.size(); i++) {
            StoryNode node = this.nodes.get(i);
            if (node.id() != i) {
                throw new IllegalArgumentException("Knoten-ID " + node.id() + " an Position " + i);
            }
            if (keys.put(node.key(), node) != null) {
                throw new IllegalArgumentException("doppelter Knotenschlüssel: " + node.key());
            }
            out.add(new ArrayList<>());
            in.add(new ArrayList<>());
        }
        for (int i = 0; i < this.edges.size(); i++) {
            ChoiceEdge edge = this.edges.get(i);
            if (edge.id() != i || edge.from() < 0 || edge.from() >= this.nodes.size()
                    || edge.to() < 0 || edge.to() >= this.nodes.size()) {
                throw new IllegalArgumentException("ungültige Kante: " + edge);
            }
            out.get(edge.from()).add(edge);
            in.get(edge.to()).add(edge);
        }
        this.byKey = Collections.unmodifiableMap(keys);
        this.outgoing = out.stream().map(List::copyOf).toList();
        this.incoming = in.stream().map(List::copyOf).toList();
    }

    /**
     * Erzeugt einen leeren Builder.
     *
     * @return neuer Builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Liefert alle Knoten, Index = Topologie-ID.
     *
     * @return unveränderliche Knotenliste
     */
    public List<StoryNode> nodes() {
        return nodes;
    }

    /**
     * Liefert alle Kanten, Index = Topologie-ID.
     *
     * @return unveränderliche Kantenliste
     */
    public List<ChoiceEdge> edges() {
        return edges;
    }

    /**
     * Liefert einen Knoten per ID.
     *
     * @param id Topologie-ID
     * @return Knoten
     */
    public StoryNode node(int id) {
        return nodes.get(id);
    }

    /**
     * Sucht einen Knoten per Schlüssel.
     *
     * @param key Knotenschlüssel
     * @return Knoten oder leer
     */
    public Optional<StoryNode> nodeByKey(String key) {
        return Optional.ofNullable(byKey.get(key));
    }

    /**
     * Liefert die ausgehenden Kanten eines Knotens in kanonischer Reihenfolge.
     *
     * @param nodeId Topologie-ID
     * @return ausgehende Kanten
     */
    public List<ChoiceEdge> outgoing(int nodeId) {
        return outgoing.get(nodeId);
    }

    /**
     * Liefert die eingehenden Kanten eines Knotens.
     *
     * @param nodeId Topologie-ID
     * @return eingehende Kanten
     */
    public List<ChoiceEdge> incoming(int nodeId) {
        return incoming.get(nodeId);
    }

    /**
     * Serialisiert den Graphen kanonisch (siehe {@link StoryGraphCodec#encode(StoryGraph)}).
     *
     * @return Bytes
     */
    public byte[] toBytes() {
        return StoryGraphCodec.encode(this);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof StoryGraph other && nodes.equals(other.nodes) && edges.equals(other.edges);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nodes, edges);
    }

    @Override
    public String toString() {
        return "StoryGraph[nodes=" + nodes.size() + ", edges=" + edges.size() + "]";
    }

    /** Veränderlicher Builder mit kanonischer ID-Vergabe beim {@link #build()}. */
    public static final class Builder {

        private record PendingNode(String key, boolean merge, String label, String sourceFile, int line) {
        }

        private record PendingEdge(String from, String to, ChoiceEdge.Kind kind, String text,
                                   ConditionGuard guard, int line) {
        }

        private static final Comparator<String> NULLS_FIRST = Comparator.nullsFirst(Comparator.naturalOrder());
        private static final Comparator<PendingEdge> EDGE_ORDER = Comparator
                .comparing(PendingEdge::kind)
                .thenComparing(PendingEdge::text, NULLS_FIRST)
                .thenComparing(e -> e.guard() == null ? null : e.guard().source(), NULLS_FIRST)
                .thenComparingInt(PendingEdge::line)
                .thenComparing(PendingEdge::to);

        private final Map<String, PendingNode> nodes = new LinkedHashMap<>();
        private final List<PendingEdge> edges = new ArrayList<>();

        private Builder() {
        }

        /**
         * Fügt einen Szenenknoten hinzu.
         *
         * @param key        eindeutiger Schlüssel
         * @param label      Skript-Label
         * @param sourceFile Quelldatei oder {@code null}
         * @param lineNumber Zeile oder {@code 0}
         * @return dieser Builder
         * @throws IllegalArgumentException bei doppeltem Schlüssel
         */
        public Builder scene(String key, String label, String sourceFile, int lineNumber) {
            add(new PendingNode(Objects.requireNonNull(key, "key"), false,
                    Objects.requireNonNull(label, "label"), sourceFile, lineNumber));
            return this;
        }

        /**
         * Fügt einen Zusammenführungsknoten hinzu.
         *
         * @param key        eindeutiger Schlüssel
         * @param ownerLabel Label der Verzweigung
         * @return dieser Builder
         * @throws IllegalArgumentException bei doppeltem Schlüssel
         */
        public Builder merge(String key, String ownerLabel) {
            add(new PendingNode(Objects.requireNonNull(key, "key"), true,
                    Objects.requireNonNull(ownerLabel, "ownerLabel"), null, 0));
            return this;
        }

        /**
         * Fügt eine Kante hinzu; die Knoten müssen beim {@link #build()} existieren.
         *
         * @param fromKey    Quellschlüssel
         * @param toKey      Zielschlüssel
         * @param kind       Kantenart
         * @param text       Anzeigetext oder {@code null}
         * @param guard      Bedingung oder {@code null}
         * @param lineNumber Quellzeile oder {@code 0}
         * @return dieser Builder
         */
        public Builder edge(String fromKey, String toKey, ChoiceEdge.Kind kind, String text,
                            ConditionGuard guard, int lineNumber) {
            edges.add(new PendingEdge(Objects.requireNonNull(fromKey, "fromKey"),
                    Objects.requireNonNull(toKey, "toKey"), Objects.requireNonNull(kind, "kind"),
                    text, guard, lineNumber));
            return this;
        }

        /**
         * Prüft, ob ein Knotenschlüssel bereits existiert.
         *
         * @param key Schlüssel
         * @return {@code true}, falls vorhanden
         */
        public boolean hasNode(String key) {
            return nodes.containsKey(key);
        }

        /**
         * Baut den Graphen und vergibt die deterministischen Topologie-IDs.
         *
         * @return unveränderlicher Graph
         * @throws IllegalArgumentException bei Kanten auf unbekannte Knoten
         */
        public StoryGraph build() {
            Map<String, List<PendingEdge>> out = new TreeMap<>();
            Map<String, Integer> inDegree = new HashMap<>();
            for (String key : nodes.keySet()) {
                out.put(key, new ArrayList<>());
                inDegree.put(key, 0);
            }
            for (PendingEdge edge : edges) {
                if (!nodes.containsKey(edge.from()) || !nodes.containsKey(edge.to())) {
                    throw new IllegalArgumentException("Kante auf unbekannten Knoten: " + edge);
                }
                out.get(edge.from()).add(edge);
                inDegree.merge(edge.to(), 1, Integer::sum);
            }
            out.values().forEach(list -> list.sort(EDGE_ORDER));

            Map<String, Integer> ids = new LinkedHashMap<>();
            Deque<String> queue = new ArrayDeque<>();
            List<String> sortedKeys = new ArrayList<>(nodes.keySet());
            Collections.sort(sortedKeys);
            for (String key : sortedKeys) {
                if (inDegree.get(key) == 0) {
                    visit(key, ids, queue, out);
                }
            }
            for (String key : sortedKeys) {
                if (!ids.containsKey(key)) {
                    visit(key, ids, queue, out);
                }
            }

            List<StoryNode> builtNodes = new ArrayList<>(ids.size());
            List<ChoiceEdge> builtEdges = new ArrayList<>(edges.size());
            for (Map.Entry<String, Integer> entry : ids.entrySet()) {
                PendingNode p = nodes.get(entry.getKey());
                int id = entry.getValue();
                builtNodes.add(p.merge()
                        ? new MergeJoinNode(id, p.key(), p.label())
                        : new SceneNode(id, p.key(), p.label(), p.sourceFile(), p.line()));
                for (PendingEdge e : out.get(p.key())) {
                    builtEdges.add(new ChoiceEdge(builtEdges.size(), id, ids.get(e.to()), e.kind(), e.text(),
                            e.guard(), e.line()));
                }
            }
            return new StoryGraph(builtNodes, builtEdges);
        }

        private static void visit(String root, Map<String, Integer> ids, Deque<String> queue,
                                  Map<String, List<PendingEdge>> out) {
            if (ids.containsKey(root)) {
                return;
            }
            ids.put(root, ids.size());
            queue.add(root);
            while (!queue.isEmpty()) {
                for (PendingEdge e : out.get(queue.poll())) {
                    if (!ids.containsKey(e.to())) {
                        ids.put(e.to(), ids.size());
                        queue.add(e.to());
                    }
                }
            }
        }

        private void add(PendingNode node) {
            if (nodes.putIfAbsent(node.key(), node) != null) {
                throw new IllegalArgumentException("doppelter Knotenschlüssel: " + node.key());
            }
        }
    }
}
