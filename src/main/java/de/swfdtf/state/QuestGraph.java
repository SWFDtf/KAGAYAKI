package de.swfdtf.state;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Unveränderlicher, validierter Quest-/Missions-DAG ({@code #4026}): ein {@link NodeKind#START}-Knoten,
 * verzweigende {@link NodeKind#OBJECTIVE}-Knoten und ein oder mehrere {@link NodeKind#ENDING}s, verbunden über
 * {@link Edge}s mit {@link QuestPrecondition}-Gates. Der Validator ({@link Builder#build()}) läuft beim Laden und
 * lehnt Zyklen mit {@link IllegalStateException} (inklusive Zykluspfad) ab.
 *
 * <p>Textformat ({@link #parse(String)}), eine Anweisung je Zeile, {@code #} leitet Kommentare ein:</p>
 * <pre>
 * quest rescue
 * start intro Die Prinzessin ist verschwunden
 * objective find_map Karte finden
 * ending good Gerettet
 * intro -&gt; find_map
 * find_map -&gt; good when has_map &amp;&amp; !alarm
 * </pre>
 */
public final class QuestGraph {

    /** Knotenart. */
    public enum NodeKind {
        /** Einstiegsphase (genau einer). */
        START,
        /** Ziel, das abgeschlossen werden muss, bevor Kanten weiterführen. */
        OBJECTIVE,
        /** Quest-Ende (keine ausgehenden Kanten). */
        ENDING
    }

    /**
     * Knoten.
     *
     * @param id    ID
     * @param kind  Art
     * @param title Anzeigetitel
     */
    public record Node(String id, NodeKind kind, String title) {
        /** Prüft die Komponenten. */
        public Node {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            title = title == null ? "" : title;
        }
    }

    /**
     * Gerichtete Kante.
     *
     * @param from Quellknoten
     * @param to   Zielknoten
     * @param gate Bedingung
     */
    public record Edge(String from, String to, QuestPrecondition gate) {
        /** Prüft die Komponenten. */
        public Edge {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            gate = gate == null ? QuestPrecondition.always() : gate;
        }
    }

    private static final Pattern ID = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern EDGE_LINE = Pattern.compile(
            "^([A-Za-z_][A-Za-z0-9_]*)\\s*->\\s*([A-Za-z_][A-Za-z0-9_]*)(?:\\s+when\\s+(.+))?$");

    private final String id;
    private final Map<String, Node> nodes;
    private final List<Edge> edges;
    private final Map<String, List<Edge>> outgoing;
    private final String startId;

    private QuestGraph(String id, Map<String, Node> nodes, List<Edge> edges, String startId) {
        this.id = id;
        this.nodes = Collections.unmodifiableMap(new LinkedHashMap<>(nodes));
        this.edges = List.copyOf(edges);
        Map<String, List<Edge>> out = new LinkedHashMap<>();
        for (String n : nodes.keySet()) {
            out.put(n, new ArrayList<>());
        }
        for (Edge e : edges) {
            out.get(e.from()).add(e);
        }
        out.replaceAll((k, v) -> List.copyOf(v));
        this.outgoing = Collections.unmodifiableMap(out);
        this.startId = startId;
    }

    /**
     * Erzeugt einen Builder.
     *
     * @param questId Quest-ID
     * @return Builder
     */
    public static Builder builder(String questId) {
        return new Builder(questId);
    }

    /**
     * Lädt und validiert einen Graphen aus dem Textformat.
     *
     * @param text Quelltext
     * @return validierter Graph
     * @throws IllegalArgumentException bei Syntax- oder Strukturfehlern
     * @throws IllegalStateException    bei Zyklen
     */
    public static QuestGraph parse(String text) {
        Builder builder = null;
        String[] lines = text.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            int hash = line.indexOf('#');
            if (hash >= 0) {
                line = line.substring(0, hash);
            }
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }
            String where = " (Zeile " + (i + 1) + ")";
            Matcher edge = EDGE_LINE.matcher(line);
            String[] parts = line.split("\\s+", 3);
            if (edge.matches()) {
                requireBuilder(builder, where).edge(edge.group(1), edge.group(2),
                        QuestPrecondition.parse(edge.group(3)));
            } else if ("quest".equals(parts[0]) && parts.length == 2) {
                if (builder != null) {
                    throw new IllegalArgumentException("Doppelte quest-Anweisung" + where);
                }
                builder = builder(parts[1]);
            } else if (parts.length >= 2 && ("start".equals(parts[0]) || "objective".equals(parts[0])
                    || "ending".equals(parts[0]))) {
                NodeKind kind = NodeKind.valueOf(parts[0].toUpperCase(Locale.ROOT));
                requireBuilder(builder, where).node(parts[1], kind, parts.length == 3 ? parts[2] : "");
            } else {
                throw new IllegalArgumentException("Unbekannte Anweisung" + where + ": " + line);
            }
        }
        return requireBuilder(builder, "").build();
    }

    private static Builder requireBuilder(Builder builder, String where) {
        if (builder == null) {
            throw new IllegalArgumentException("quest-Anweisung fehlt" + where);
        }
        return builder;
    }

    /**
     * Liefert die Quest-ID.
     *
     * @return ID
     */
    public String id() {
        return id;
    }

    /**
     * Liefert den Startknoten.
     *
     * @return Knoten-ID
     */
    public String startId() {
        return startId;
    }

    /**
     * Liefert einen Knoten.
     *
     * @param nodeId Knoten-ID
     * @return Knoten
     * @throws IllegalArgumentException wenn unbekannt
     */
    public Node node(String nodeId) {
        Node n = nodes.get(nodeId);
        if (n == null) {
            throw new IllegalArgumentException("Unbekannter Quest-Knoten: " + nodeId);
        }
        return n;
    }

    /**
     * Liefert alle Knoten in Deklarationsreihenfolge.
     *
     * @return Knoten
     */
    public List<Node> nodes() {
        return List.copyOf(nodes.values());
    }

    /**
     * Liefert alle Kanten in Deklarationsreihenfolge.
     *
     * @return Kanten
     */
    public List<Edge> edges() {
        return edges;
    }

    /**
     * Liefert die ausgehenden Kanten eines Knotens in Deklarationsreihenfolge (Priorität).
     *
     * @param nodeId Knoten-ID
     * @return Kanten
     */
    public List<Edge> outgoing(String nodeId) {
        node(nodeId);
        return outgoing.get(nodeId);
    }

    /**
     * Liefert alle Enden.
     *
     * @return Knoten-IDs
     */
    public List<String> endings() {
        List<String> out = new ArrayList<>();
        for (Node n : nodes.values()) {
            if (n.kind() == NodeKind.ENDING) {
                out.add(n.id());
            }
        }
        return List.copyOf(out);
    }

    /** Builder mit Validierung beim {@link #build()}. */
    public static final class Builder {
        private final String questId;
        private final Map<String, Node> nodes = new LinkedHashMap<>();
        private final List<Edge> edges = new ArrayList<>();

        private Builder(String questId) {
            if (questId == null || !ID.matcher(questId).matches()) {
                throw new IllegalArgumentException("Ungültige Quest-ID: " + questId);
            }
            this.questId = questId;
        }

        /**
         * Fügt einen Knoten hinzu.
         *
         * @param nodeId Knoten-ID
         * @param kind   Art
         * @param title  Titel
         * @return dieser Builder
         */
        public Builder node(String nodeId, NodeKind kind, String title) {
            if (nodeId == null || !ID.matcher(nodeId).matches()) {
                throw new IllegalArgumentException("Ungültige Knoten-ID: " + nodeId);
            }
            if (nodes.putIfAbsent(nodeId, new Node(nodeId, kind, title)) != null) {
                throw new IllegalArgumentException("Doppelter Quest-Knoten: " + nodeId);
            }
            return this;
        }

        /**
         * Fügt eine Kante hinzu.
         *
         * @param from Quelle
         * @param to   Ziel
         * @param gate Bedingung ({@code null} = immer)
         * @return dieser Builder
         */
        public Builder edge(String from, String to, QuestPrecondition gate) {
            edges.add(new Edge(from, to, gate));
            return this;
        }

        /**
         * Validiert und baut den Graphen: bekannte Kantenenden, genau ein Start, mindestens ein Ende, Enden ohne
         * ausgehende Kanten, keine Kanten in den Start, alle Knoten vom Start erreichbar, zyklenfrei.
         *
         * @return Graph
         * @throws IllegalArgumentException bei Strukturfehlern
         * @throws IllegalStateException    bei Zyklen (Meldung enthält den Zykluspfad)
         */
        public QuestGraph build() {
            String start = null;
            boolean hasEnding = false;
            for (Node n : nodes.values()) {
                if (n.kind() == NodeKind.START) {
                    if (start != null) {
                        throw new IllegalArgumentException("Mehr als ein Startknoten: " + start + ", " + n.id());
                    }
                    start = n.id();
                }
                hasEnding |= n.kind() == NodeKind.ENDING;
            }
            if (start == null) {
                throw new IllegalArgumentException("Quest " + questId + " hat keinen Startknoten");
            }
            if (!hasEnding) {
                throw new IllegalArgumentException("Quest " + questId + " hat kein Ende");
            }
            Map<String, List<String>> adjacency = new LinkedHashMap<>();
            for (String n : nodes.keySet()) {
                adjacency.put(n, new ArrayList<>());
            }
            for (Edge e : edges) {
                if (!nodes.containsKey(e.from()) || !nodes.containsKey(e.to())) {
                    throw new IllegalArgumentException("Kante mit unbekanntem Knoten: " + e.from() + " -> "
                            + e.to());
                }
                if (nodes.get(e.from()).kind() == NodeKind.ENDING) {
                    throw new IllegalArgumentException("Ende " + e.from() + " darf keine ausgehenden Kanten haben");
                }
                adjacency.get(e.from()).add(e.to());
            }
            List<String> cycle = findCycle(adjacency);
            if (cycle != null) {
                throw new IllegalStateException("Zyklus im Quest-Graphen " + questId + ": "
                        + String.join(" -> ", cycle));
            }
            for (Edge e : edges) {
                if (e.to().equals(start)) {
                    throw new IllegalArgumentException("Kante in den Startknoten: " + e.from() + " -> " + start);
                }
            }
            List<String> reached = new ArrayList<>();
            reached.add(start);
            for (int i = 0; i < reached.size(); i++) {
                for (String next : adjacency.get(reached.get(i))) {
                    if (!reached.contains(next)) {
                        reached.add(next);
                    }
                }
            }
            for (String n : nodes.keySet()) {
                if (!reached.contains(n)) {
                    throw new IllegalArgumentException("Quest-Knoten unerreichbar: " + n);
                }
            }
            return new QuestGraph(questId, nodes, edges, start);
        }

        private static List<String> findCycle(Map<String, List<String>> adjacency) {
            Map<String, Integer> color = new LinkedHashMap<>();
            for (String n : adjacency.keySet()) {
                if (color.getOrDefault(n, 0) == 0) {
                    List<String> path = new ArrayList<>();
                    List<String> cycle = dfs(n, adjacency, color, path);
                    if (cycle != null) {
                        return cycle;
                    }
                }
            }
            return null;
        }

        private static List<String> dfs(String n, Map<String, List<String>> adjacency, Map<String, Integer> color,
                                        List<String> path) {
            color.put(n, 1);
            path.add(n);
            for (String next : adjacency.get(n)) {
                int c = color.getOrDefault(next, 0);
                if (c == 1) {
                    List<String> cycle = new ArrayList<>(path.subList(path.indexOf(next), path.size()));
                    cycle.add(next);
                    return cycle;
                }
                if (c == 0) {
                    List<String> cycle = dfs(next, adjacency, color, path);
                    if (cycle != null) {
                        return cycle;
                    }
                }
            }
            path.remove(path.size() - 1);
            color.put(n, 2);
            return null;
        }
    }
}
