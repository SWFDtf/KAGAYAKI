package de.swfdtf.tools;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.SceneNode;
import de.swfdtf.narrative.StoryGraph;
import de.swfdtf.narrative.StoryNode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Erkennt unerreichbare Szenen, unbeabsichtigte Sackgassen und Fallen in einem {@link StoryGraph} ({@code #4228}).
 *
 * <p>Die Analyse läuft per Breitensuche ab dem Startknoten (erreichbare Knoten) und per iterativem Tarjan-SCC-Verfahren
 * (Zyklen ohne Ausgang). Diagnosen:</p>
 * <ul>
 *   <li>{@value #CODE_UNREACHABLE}: Ein vom Startknoten nicht erreichbarer, in sich zusammenhängender Teilgraph.
 *       Es wird <em>eine</em> Diagnose je Teilgraph gemeldet (ungerichteter Zusammenhang), nicht je Knoten.</li>
 *   <li>{@value #CODE_DEAD_END}: Erreichbarer Knoten ohne ausgehende Kante, der kein Ending ist.</li>
 *   <li>{@value #CODE_TRAP}: Erreichbare Zyklen-Komponente ohne Ausgang und ohne Ending.</li>
 * </ul>
 *
 * <p><b>Ending-Konvention:</b> vJava kennt kein eigenes Ending-Tag. Ein Ending ist eine {@link SceneNode}, deren Label
 * mit {@value #ENDING_PREFIX} beginnt.</p>
 */
public final class StoryReachabilityAnalyzer {

    /** Diagnosecode für unerreichbare Teilgraphen. */
    public static final String CODE_UNREACHABLE = "NAR001";
    /** Diagnosecode für erreichbare Sackgassen ohne Ending. */
    public static final String CODE_DEAD_END = "NAR002";
    /** Diagnosecode für erreichbare Fallen (Zyklus ohne Ausgang und ohne Ending). */
    public static final String CODE_TRAP = "NAR003";
    /** Label-Präfix, das ein Ending kennzeichnet. */
    public static final String ENDING_PREFIX = "ending";

    /**
     * Eine Diagnose der Erreichbarkeitsanalyse.
     *
     * @param code    Diagnosecode, z. B. {@value #CODE_UNREACHABLE}
     * @param nodeKey Schlüssel des ersten betroffenen Knotens
     * @param message menschenlesbare Beschreibung
     */
    public record Diagnostic(String code, String nodeKey, String message) {
        /** Prüft die Komponenten. */
        public Diagnostic {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(nodeKey, "nodeKey");
            Objects.requireNonNull(message, "message");
        }
    }

    /** Nicht instanziierbar. */
    private StoryReachabilityAnalyzer() {
    }

    /**
     * Analysiert den Graphen ab dem Startknoten.
     *
     * @param graph    zu prüfender Graph
     * @param entryKey Schlüssel des Startknotens
     * @return Diagnosen, sortiert nach Code und Knotenschlüssel
     * @throws IllegalArgumentException wenn der Startknoten nicht existiert
     */
    public static List<Diagnostic> analyze(StoryGraph graph, String entryKey) {
        Objects.requireNonNull(graph, "graph");
        StoryNode entry = graph.nodeByKey(Objects.requireNonNull(entryKey, "entryKey"))
                .orElseThrow(() -> new IllegalArgumentException("unbekannter Startknoten: " + entryKey));
        int count = graph.nodes().size();
        boolean[] reachable = reachableFrom(graph, entry.id());
        boolean[] ending = new boolean[count];
        for (StoryNode node : graph.nodes()) {
            ending[node.id()] = node instanceof SceneNode scene && scene.label().startsWith(ENDING_PREFIX);
        }

        List<Diagnostic> out = new ArrayList<>();
        addUnreachable(graph, reachable, out);
        for (StoryNode node : graph.nodes()) {
            int id = node.id();
            if (isScene(node) && reachable[id] && !ending[id] && graph.outgoing(id).isEmpty()) {
                out.add(new Diagnostic(CODE_DEAD_END, node.key(),
                        "Sackgasse ohne Ending: " + node.key()));
            }
        }
        for (int[] component : stronglyConnectedComponents(graph)) {
            if (isTrap(graph, component, reachable, ending)) {
                out.add(new Diagnostic(CODE_TRAP, graph.node(component[0]).key(),
                        "Falle ohne Ending mit " + component.length + " Knoten"));
            }
        }
        out.sort(Comparator.comparing(Diagnostic::code).thenComparing(Diagnostic::nodeKey));
        return List.copyOf(out);
    }

    /**
     * Liefert die vom Startknoten erreichbaren Knoten per Breitensuche.
     *
     * @param graph   Graph
     * @param startId Start-ID
     * @return Feld, true = erreichbar, Index = Knoten-ID
     */
    static boolean[] reachableFrom(StoryGraph graph, int startId) {
        boolean[] seen = new boolean[graph.nodes().size()];
        Deque<Integer> queue = new ArrayDeque<>();
        seen[startId] = true;
        queue.add(startId);
        while (!queue.isEmpty()) {
            int current = queue.poll();
            for (ChoiceEdge edge : graph.outgoing(current)) {
                if (!seen[edge.to()]) {
                    seen[edge.to()] = true;
                    queue.add(edge.to());
                }
            }
        }
        return seen;
    }

    /**
     * Meldet je ungerichtet zusammenhängendem Teilgraph aus unerreichbaren Knoten genau eine Diagnose.
     */
    private static void addUnreachable(StoryGraph graph, boolean[] reachable, List<Diagnostic> out) {
        int count = reachable.length;
        int[] parent = new int[count];
        for (int i = 0; i < count; i++) {
            parent[i] = i;
        }
        for (ChoiceEdge edge : graph.edges()) {
            if (!reachable[edge.from()] && !reachable[edge.to()]) {
                union(parent, edge.from(), edge.to());
            }
        }
        boolean[] reported = new boolean[count];
        for (int i = 0; i < count; i++) {
            if (reachable[i] || !isScene(graph.node(i))) {
                continue;
            }
            int root = find(parent, i);
            if (!reported[root]) {
                reported[root] = true;
                String key = graph.node(i).key();
                out.add(new Diagnostic(CODE_UNREACHABLE, key,
                        "Unerreichbarer Teilgraph ab " + key));
            }
        }
    }

    /** Nur Szenen zählen für Diagnosen; Verbindungsknoten (Merge-Knoten) sind strukturell. */
    private static boolean isScene(StoryNode node) {
        return node instanceof SceneNode;
    }

    private static boolean isTrap(StoryGraph graph, int[] component, boolean[] reachable, boolean[] ending) {
        boolean hasReachable = false;
        boolean hasEnding = false;
        boolean hasCycle = false;
        boolean hasScene = false;
        boolean[] member = new boolean[graph.nodes().size()];
        for (int id : component) {
            member[id] = true;
            hasReachable |= reachable[id];
            hasEnding |= ending[id];
            hasScene |= isScene(graph.node(id));
        }
        for (int id : component) {
            for (ChoiceEdge edge : graph.outgoing(id)) {
                if (!member[edge.to()]) {
                    return false;
                }
                hasCycle |= edge.to() == id || component.length > 1;
            }
        }
        return hasScene && hasReachable && hasCycle && !hasEnding;
    }

    /**
     * Iteratives Tarjan-Verfahren ohne Rekursion, damit große Graphen keinen Stacküberlauf verursachen.
     */
    private static List<int[]> stronglyConnectedComponents(StoryGraph graph) {
        int count = graph.nodes().size();
        int[] index = new int[count];
        int[] low = new int[count];
        boolean[] onStack = new boolean[count];
        Arrays.fill(index, -1);
        Deque<Integer> stack = new ArrayDeque<>();
        List<int[]> result = new ArrayList<>();
        int counter = 0;
        for (int start = 0; start < count; start++) {
            if (index[start] != -1) {
                continue;
            }
            Deque<int[]> call = new ArrayDeque<>();
            call.push(new int[] {start, 0});
            index[start] = low[start] = counter++;
            stack.push(start);
            onStack[start] = true;
            while (!call.isEmpty()) {
                int[] frame = call.peek();
                int v = frame[0];
                List<ChoiceEdge> out = graph.outgoing(v);
                if (frame[1] < out.size()) {
                    int w = out.get(frame[1]++).to();
                    if (index[w] == -1) {
                        index[w] = low[w] = counter++;
                        stack.push(w);
                        onStack[w] = true;
                        call.push(new int[] {w, 0});
                    } else if (onStack[w]) {
                        low[v] = Math.min(low[v], index[w]);
                    }
                } else {
                    call.pop();
                    if (!call.isEmpty()) {
                        int parentNode = call.peek()[0];
                        low[parentNode] = Math.min(low[parentNode], low[v]);
                    }
                    if (low[v] == index[v]) {
                        List<Integer> members = new ArrayList<>();
                        int w;
                        do {
                            w = stack.pop();
                            onStack[w] = false;
                            members.add(w);
                        } while (w != v);
                        result.add(members.stream().mapToInt(Integer::intValue).sorted().toArray());
                    }
                }
            }
        }
        return result;
    }

    private static int find(int[] parent, int value) {
        int current = value;
        while (parent[current] != current) {
            parent[current] = parent[parent[current]];
            current = parent[current];
        }
        return current;
    }

    private static void union(int[] parent, int a, int b) {
        int ra = find(parent, a);
        int rb = find(parent, b);
        if (ra != rb) {
            parent[Math.max(ra, rb)] = Math.min(ra, rb);
        }
    }
}
