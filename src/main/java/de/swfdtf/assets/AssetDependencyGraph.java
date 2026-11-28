package de.swfdtf.assets;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Gerichteter, azyklischer Abhängigkeitsgraph zwischen Quellen, Importeinstellungen, Importschritten und
 * Artefakten ({@code #5625}).
 *
 * <p>Eine Kante {@code from → to} bedeutet „{@code to} hängt von {@code from} ab“. Typische Struktur:
 * {@code SOURCE(a) → IMPORT(a)}, {@code SETTINGS(a) → IMPORT(a)}, {@code IMPORT(a) → ARTIFACT(a, name)} und für
 * deklarierte Asset-Abhängigkeiten {@code IMPORT(tileset) → IMPORT(map)}. {@link #invalidate(Collection)} liefert
 * die transitive Hülle der Abhängigen in deterministischer topologischer Reihenfolge. Zyklen werden beim
 * Einfügen abgelehnt. Nicht thread-sicher.</p>
 */
public final class AssetDependencyGraph {

    /** Knotenart. */
    public enum Kind {
        /** Quelldatei eines Assets. */
        SOURCE,
        /** Importeinstellungen eines Assets. */
        SETTINGS,
        /** Importschritt eines Assets. */
        IMPORT,
        /** Erzeugtes Artefakt eines Assets. */
        ARTIFACT
    }

    /**
     * Knoten des Graphen.
     *
     * @param kind Knotenart
     * @param guid zugehöriges Asset
     * @param name Artefaktname (leer für andere Knotenarten)
     */
    public record Node(Kind kind, AssetGuid guid, String name) implements Comparable<Node> {

        /**
         * Prüft die Komponenten.
         *
         * @param kind Knotenart
         * @param guid zugehöriges Asset
         * @param name Artefaktname (leer außer bei {@link Kind#ARTIFACT})
         */
        public Node {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(guid, "guid");
            Objects.requireNonNull(name, "name");
            if ((kind == Kind.ARTIFACT) == name.isEmpty()) {
                throw new IllegalArgumentException("Nur ARTIFACT-Knoten tragen einen Namen");
            }
        }

        /**
         * Quellknoten.
         *
         * @param guid Asset
         * @return Knoten
         */
        public static Node source(AssetGuid guid) {
            return new Node(Kind.SOURCE, guid, "");
        }

        /**
         * Einstellungsknoten.
         *
         * @param guid Asset
         * @return Knoten
         */
        public static Node settings(AssetGuid guid) {
            return new Node(Kind.SETTINGS, guid, "");
        }

        /**
         * Importknoten.
         *
         * @param guid Asset
         * @return Knoten
         */
        public static Node importOf(AssetGuid guid) {
            return new Node(Kind.IMPORT, guid, "");
        }

        /**
         * Artefaktknoten.
         *
         * @param guid Asset
         * @param name Artefaktname
         * @return Knoten
         */
        public static Node artifact(AssetGuid guid, String name) {
            return new Node(Kind.ARTIFACT, guid, name);
        }

        @Override
        public int compareTo(Node other) {
            int cmp = guid.compareTo(other.guid);
            if (cmp != 0) {
                return cmp;
            }
            cmp = kind.compareTo(other.kind);
            return cmp != 0 ? cmp : name.compareTo(other.name);
        }
    }

    private final Map<Node, Set<Node>> dependents = new HashMap<>();
    private final Map<Node, Set<Node>> inputs = new HashMap<>();

    /** Erstellt einen leeren Graphen. */
    public AssetDependencyGraph() {
    }

    /**
     * Fügt einen Knoten ohne Kanten hinzu.
     *
     * @param node Knoten
     */
    public void addNode(Node node) {
        dependents.computeIfAbsent(Objects.requireNonNull(node, "node"), ignored -> new TreeSet<>());
        inputs.computeIfAbsent(node, ignored -> new TreeSet<>());
    }

    /**
     * Fügt eine Kante hinzu ({@code to} hängt von {@code from} ab).
     *
     * @param from Eingabe
     * @param to Abhängiger
     * @throws IllegalArgumentException wenn die Kante einen Zyklus erzeugen würde
     */
    public void addEdge(Node from, Node to) {
        if (from.equals(to) || reaches(to, from)) {
            throw new IllegalArgumentException("Kante würde Zyklus erzeugen: " + from + " -> " + to);
        }
        addNode(from);
        addNode(to);
        dependents.get(from).add(to);
        inputs.get(to).add(from);
    }

    /**
     * Ersetzt alle eingehenden Kanten eines Knotens atomar (bei Zyklus bleibt der alte Zustand erhalten).
     *
     * @param target Knoten
     * @param newInputs neue Eingaben
     * @throws IllegalArgumentException wenn eine Eingabe einen Zyklus erzeugen würde
     */
    public void replaceInputs(Node target, Collection<Node> newInputs) {
        addNode(target);
        List<Node> old = new ArrayList<>(inputs.get(target));
        for (Node input : old) {
            removeEdge(input, target);
        }
        try {
            for (Node input : newInputs) {
                addEdge(input, target);
            }
        } catch (IllegalArgumentException ex) {
            for (Node input : List.copyOf(inputs.get(target))) {
                removeEdge(input, target);
            }
            for (Node input : old) {
                addEdge(input, target);
            }
            throw ex;
        }
    }

    /**
     * Entfernt eine Kante, falls vorhanden.
     *
     * @param from Eingabe
     * @param to Abhängiger
     */
    public void removeEdge(Node from, Node to) {
        Set<Node> out = dependents.get(from);
        if (out != null) {
            out.remove(to);
        }
        Set<Node> in = inputs.get(to);
        if (in != null) {
            in.remove(from);
        }
    }

    /**
     * Entfernt einen Knoten samt aller Kanten.
     *
     * @param node Knoten
     */
    public void removeNode(Node node) {
        Set<Node> out = dependents.remove(node);
        if (out != null) {
            for (Node dependent : out) {
                inputs.get(dependent).remove(node);
            }
        }
        Set<Node> in = inputs.remove(node);
        if (in != null) {
            for (Node input : in) {
                dependents.get(input).remove(node);
            }
        }
    }

    /**
     * Prüft, ob ein Knoten existiert.
     *
     * @param node Knoten
     * @return {@code true}, falls vorhanden
     */
    public boolean contains(Node node) {
        return dependents.containsKey(node);
    }

    /**
     * Liefert die direkten Abhängigen eines Knotens.
     *
     * @param node Knoten
     * @return sortierte, unveränderliche Menge
     */
    public Set<Node> dependentsOf(Node node) {
        return Collections.unmodifiableSet(new TreeSet<>(dependents.getOrDefault(node, Set.of())));
    }

    /**
     * Liefert die direkten Eingaben eines Knotens.
     *
     * @param node Knoten
     * @return sortierte, unveränderliche Menge
     */
    public Set<Node> inputsOf(Node node) {
        return Collections.unmodifiableSet(new TreeSet<>(inputs.getOrDefault(node, Set.of())));
    }

    /**
     * Liefert die Anzahl der Knoten.
     *
     * @return Knotenzahl
     */
    public int nodeCount() {
        return dependents.size();
    }

    /**
     * Liefert die Anzahl der Kanten.
     *
     * @return Kantenzahl
     */
    public int edgeCount() {
        int count = 0;
        for (Set<Node> out : dependents.values()) {
            count += out.size();
        }
        return count;
    }

    /**
     * Berechnet die transitiv betroffenen Knoten (inklusive der geänderten selbst) in topologischer Reihenfolge;
     * gleichrangige Knoten werden nach ihrer natürlichen Ordnung sortiert.
     *
     * @param changed geänderte Knoten (unbekannte werden ignoriert)
     * @return betroffene Knoten, Eingaben stets vor ihren Abhängigen
     */
    public List<Node> invalidate(Collection<Node> changed) {
        Set<Node> affected = new TreeSet<>();
        Deque<Node> work = new ArrayDeque<>();
        for (Node node : changed) {
            if (contains(node) && affected.add(node)) {
                work.add(node);
            }
        }
        while (!work.isEmpty()) {
            for (Node dependent : dependents.get(work.poll())) {
                if (affected.add(dependent)) {
                    work.add(dependent);
                }
            }
        }
        Map<Node, Integer> indegree = new TreeMap<>();
        for (Node node : affected) {
            int count = 0;
            for (Node input : inputs.get(node)) {
                if (affected.contains(input)) {
                    count++;
                }
            }
            indegree.put(node, count);
        }
        PriorityQueue<Node> ready = new PriorityQueue<>();
        indegree.forEach((node, count) -> {
            if (count == 0) {
                ready.add(node);
            }
        });
        List<Node> order = new ArrayList<>(affected.size());
        while (!ready.isEmpty()) {
            Node node = ready.poll();
            order.add(node);
            for (Node dependent : dependents.get(node)) {
                if (indegree.merge(dependent, -1, Integer::sum) == 0) {
                    ready.add(dependent);
                }
            }
        }
        return Collections.unmodifiableList(order);
    }

    /**
     * Liefert die neu zu importierenden Assets (betroffene {@link Kind#IMPORT}-Knoten) in topologischer
     * Reihenfolge.
     *
     * @param changed geänderte Knoten
     * @return GUIDs der betroffenen Importschritte
     */
    public List<AssetGuid> importsAffectedBy(Collection<Node> changed) {
        List<AssetGuid> out = new ArrayList<>();
        for (Node node : invalidate(changed)) {
            if (node.kind() == Kind.IMPORT) {
                out.add(node.guid());
            }
        }
        return Collections.unmodifiableList(out);
    }

    private boolean reaches(Node start, Node goal) {
        if (!contains(start)) {
            return false;
        }
        Set<Node> seen = new TreeSet<>();
        Deque<Node> work = new ArrayDeque<>();
        work.add(start);
        while (!work.isEmpty()) {
            Node node = work.poll();
            if (node.equals(goal)) {
                return true;
            }
            if (seen.add(node)) {
                work.addAll(dependents.getOrDefault(node, Set.of()));
            }
        }
        return false;
    }
}
