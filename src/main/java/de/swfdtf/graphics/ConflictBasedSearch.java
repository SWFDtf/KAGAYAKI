package de.swfdtf.graphics;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Conflict-Based Search (CBS) für kollisionsfreie Multi-Agent-Pfade auf einem Zellengitter (Ziel {@code #1216}).
 *
 * <p>Die Niedrigebenen-Suche ist eine zeitexpandierte Breitensuche über {@code (Zelle, Tick)} mit Vertex- und
 * Kanten-Constraints. Ein Agent bleibt nach Ankunft am Ziel stehen; ein Ziel ist nur gültig, wenn danach keine
 * Constraint mehr auf dieses Ziel wirkt. Die Hochebene verzweigt am ersten Konflikt (gleiche Zelle oder Tausch
 * über eine Kante) und minimiert die Summe der Ankunftszeiten. Dadurch ist die Lösung optimal unter diesem Modell.
 */
public final class ConflictBasedSearch {

    /** Verbot, dass ein Agent zu einem Zeitpunkt eine Zelle betritt. */
    record VertexConstraint(int agent, int cell, int tick) {
    }

    /** Verbot, dass ein Agent zwischen {@code tick} und {@code tick + 1} von {@code from} nach {@code to} wechselt. */
    record EdgeConstraint(int agent, int from, int to, int tick) {
    }

    /** Hochebenen-Knoten mit Constraint-Menge und zugehöriger Lösung. */
    private record Node(Set<VertexConstraint> vertex, Set<EdgeConstraint> edge, int[][] paths, int cost) {
    }

    private ConflictBasedSearch() {
    }

    /**
     * Sucht optimale konfliktfreie Pfade für alle Agenten.
     *
     * @param width Gitterbreite in Zellen
     * @param height Gitterhöhe in Zellen
     * @param walkable Begehbarkeit je Zelle, Index {@code y * width + x}
     * @param starts Startzellen der Agenten
     * @param goals Zielzellen der Agenten
     * @param maxNodes Obergrenze für expandierte Hochebenen-Knoten
     * @return Pfade je Agent als Zellindizes pro Tick, ab Ankunft mit dem Ziel aufgefüllt; leer bei Abbruch
     * @throws IllegalArgumentException bei inkonsistenten Eingaben
     */
    public static Optional<int[][]> solve(int width, int height, boolean[] walkable, int[] starts, int[] goals,
                                          int maxNodes) {
        if (width <= 0 || height <= 0 || walkable.length != width * height) {
            throw new IllegalArgumentException("Gitter und Begehbarkeit passen nicht zusammen");
        }
        if (starts.length != goals.length || starts.length == 0) {
            throw new IllegalArgumentException("Start- und Zielanzahl müssen gleich und nicht leer sein");
        }
        int agents = starts.length;
        int[][] root = new int[agents][];
        for (int a = 0; a < agents; a++) {
            Optional<int[]> path = lowLevel(width, height, walkable, a, starts[a], goals[a],
                    Set.of(), Set.of());
            if (path.isEmpty()) {
                return Optional.empty();
            }
            root[a] = path.get();
        }
        Set<VertexConstraint> noVertex = new HashSet<>();
        Set<EdgeConstraint> noEdge = new HashSet<>();
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingInt(Node::cost)
                .thenComparingInt(n -> n.vertex().size() + n.edge().size()));
        open.add(new Node(noVertex, noEdge, pad(root, goals), sumOfCosts(root, goals)));
        int expanded = 0;
        while (!open.isEmpty() && expanded < maxNodes) {
            Node node = open.poll();
            expanded++;
            int[] conflict = firstConflict(node.paths(), goals);
            if (conflict == null) {
                return Optional.of(node.paths());
            }
            for (int side = 0; side < 2; side++) {
                int agent = conflict[side];
                Set<VertexConstraint> vertex = new HashSet<>(node.vertex());
                Set<EdgeConstraint> edge = new HashSet<>(node.edge());
                if (conflict[4] == 0) {
                    vertex.add(new VertexConstraint(agent, conflict[2], conflict[5]));
                } else {
                    if (side == 0) {
                        edge.add(new EdgeConstraint(agent, conflict[2], conflict[3], conflict[5]));
                    } else {
                        edge.add(new EdgeConstraint(agent, conflict[3], conflict[2], conflict[5]));
                    }
                }
                int[][] paths = node.paths().clone();
                Optional<int[]> repaired = lowLevel(width, height, walkable, agent, starts[agent], goals[agent],
                        vertex, edge);
                if (repaired.isEmpty()) {
                    continue;
                }
                paths[agent] = repaired.get();
                int[][] padded = pad(paths, goals);
                open.add(new Node(vertex, edge, padded, sumOfCosts(paths, goals)));
            }
        }
        return Optional.empty();
    }

    /**
     * Berechnet die Summe der Ankunftszeiten aller Agenten.
     *
     * @param paths Pfade je Agent
     * @param goals Zielzellen
     * @return Summe der ersten Ticks, an denen ein Agent sein Ziel erreicht
     */
    public static int sumOfCosts(int[][] paths, int[] goals) {
        int sum = 0;
        for (int a = 0; a < paths.length; a++) {
            sum += arrival(paths[a], goals[a]);
        }
        return sum;
    }

    private static int arrival(int[] path, int goal) {
        for (int t = 0; t < path.length; t++) {
            if (path[t] == goal) {
                return t;
            }
        }
        return path.length;
    }

    /**
     * Füllt alle Pfade auf die gemeinsame Länge auf; nach Ankunft bleibt der Agent am Ziel stehen.
     *
     * @param paths Pfade je Agent
     * @param goals Zielzellen
     * @return aufgefüllte Pfade
     */
    private static int[][] pad(int[][] paths, int[] goals) {
        int length = 0;
        for (int[] p : paths) {
            length = Math.max(length, p.length);
        }
        int[][] out = new int[paths.length][length];
        for (int a = 0; a < paths.length; a++) {
            for (int t = 0; t < length; t++) {
                out[a][t] = t < paths[a].length ? paths[a][t] : goals[a];
            }
        }
        return out;
    }

    /**
     * Sucht den ersten Konflikt. Rückgabe {@code {agentA, agentB, cellA, cellB, typ, tick}}; typ 0 = Vertex mit
     * {@code cellA == cellB}, typ 1 = Kantentausch mit {@code cellA} = Zelle von A zu Tick {@code tick}.
     *
     * @param paths aufgefüllte Pfade
     * @param goals Zielzellen
     * @return Konfliktbeschreibung oder {@code null}
     */
    private static int[] firstConflict(int[][] paths, int[] goals) {
        int agents = paths.length;
        int length = paths[0].length;
        for (int t = 0; t < length; t++) {
            for (int a = 0; a < agents; a++) {
                for (int b = a + 1; b < agents; b++) {
                    if (paths[a][t] == paths[b][t]) {
                        return new int[] {a, b, paths[a][t], paths[b][t], 0, t};
                    }
                    if (t + 1 < length && paths[a][t] == paths[b][t + 1] && paths[b][t] == paths[a][t + 1]) {
                        return new int[] {a, b, paths[a][t], paths[b][t], 1, t};
                    }
                }
            }
        }
        return null;
    }

    /**
     * Niedrigebenen-Suche für einen Agenten unter Constraints.
     *
     * @param width Gitterbreite
     * @param height Gitterhöhe
     * @param walkable Begehbarkeit
     * @param agent Agentenindex
     * @param start Startzelle
     * @param goal Zielzelle
     * @param vertex Vertex-Constraints (alle Agenten)
     * @param edge Kanten-Constraints (alle Agenten)
     * @return Pfad mit Ziel als letztem Element oder leer
     */
    private static Optional<int[]> lowLevel(int width, int height, boolean[] walkable, int agent, int start,
                                            int goal, Set<VertexConstraint> vertex, Set<EdgeConstraint> edge) {
        int cells = width * height;
        int maxTick = 0;
        int lastGoalTick = -1;
        for (VertexConstraint c : vertex) {
            if (c.agent() == agent) {
                maxTick = Math.max(maxTick, c.tick());
                if (c.cell() == goal) {
                    lastGoalTick = Math.max(lastGoalTick, c.tick());
                }
            }
        }
        for (EdgeConstraint c : edge) {
            if (c.agent() == agent) {
                maxTick = Math.max(maxTick, c.tick() + 1);
            }
        }
        int horizon = 2 * cells + maxTick + 2;
        int[] parent = new int[(horizon + 1) * cells];
        Arrays.fill(parent, -1);
        parent[start] = start;
        int[] dx = {1, -1, 0, 0};
        int[] dy = {0, 0, 1, -1};
        for (int t = 0; t < horizon; t++) {
            for (int cell = 0; cell < cells; cell++) {
                if (parent[t * cells + cell] < 0) {
                    continue;
                }
                int x = cell % width;
                int y = cell / width;
                for (int option = -1; option < 4; option++) {
                    int next;
                    if (option == -1) {
                        next = cell;
                    } else {
                        int nx = x + dx[option];
                        int ny = y + dy[option];
                        if (nx < 0 || ny < 0 || nx >= width || ny >= height) {
                            continue;
                        }
                        next = ny * width + nx;
                    }
                    if (!walkable[next] || parent[(t + 1) * cells + next] >= 0) {
                        continue;
                    }
                    if (forbiddenVertex(vertex, agent, next, t + 1)) {
                        continue;
                    }
                    if (next != cell && forbiddenEdge(edge, agent, cell, next, t)) {
                        continue;
                    }
                    parent[(t + 1) * cells + next] = cell;
                    if (next == goal && t + 1 > lastGoalTick) {
                        return Optional.of(reconstruct(parent, cells, goal, t + 1));
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static boolean forbiddenVertex(Set<VertexConstraint> vertex, int agent, int cell, int tick) {
        return vertex.contains(new VertexConstraint(agent, cell, tick));
    }

    private static boolean forbiddenEdge(Set<EdgeConstraint> edge, int agent, int from, int to, int tick) {
        return edge.contains(new EdgeConstraint(agent, from, to, tick));
    }

    private static int[] reconstruct(int[] parent, int cells, int goal, int arrivalTick) {
        int[] path = new int[arrivalTick + 1];
        int cell = goal;
        for (int t = arrivalTick; t >= 0; t--) {
            path[t] = cell;
            if (t > 0) {
                cell = parent[t * cells + cell];
            }
        }
        return path;
    }

    /**
     * Berechnet die optimale Summe der Ankunftszeiten per Dijkstra über gemeinsame Zustände (Referenz für Tests).
     *
     * <p>Ein Agent am Ziel bleibt dort stehen. Konflikte sind gleiche Zelle und Kantentausch. Die Kosten je Schritt
     * zählen die Agenten, die vor dem Schritt noch nicht am Ziel sind.
     *
     * @param width Gitterbreite
     * @param height Gitterhöhe
     * @param walkable Begehbarkeit
     * @param starts Startzellen (zwei Agenten)
     * @param goals Zielzellen (zwei Agenten)
     * @return minimale Summe der Ankunftszeiten, oder {@code -1} wenn unlösbar
     */
    public static int jointOptimalSumOfCosts(int width, int height, boolean[] walkable, int[] starts, int[] goals) {
        int cells = width * height;
        int[] dist = new int[cells * cells];
        Arrays.fill(dist, Integer.MAX_VALUE);
        PriorityQueue<int[]> queue = new PriorityQueue<>(Comparator.comparingInt(s -> s[0]));
        int startState = starts[0] * cells + starts[1];
        dist[startState] = 0;
        queue.add(new int[] {0, startState});
        int[] dx = {0, 1, -1, 0, 0};
        int[] dy = {0, 0, 0, 1, -1};
        while (!queue.isEmpty()) {
            int[] top = queue.poll();
            int cost = top[0];
            int state = top[1];
            if (cost > dist[state]) {
                continue;
            }
            int a = state / cells;
            int b = state % cells;
            if (a == goals[0] && b == goals[1]) {
                return cost;
            }
            int stepCost = (a != goals[0] ? 1 : 0) + (b != goals[1] ? 1 : 0);
            for (int oa = 0; oa < 5; oa++) {
                int na = nextCell(width, height, walkable, a, oa, dx, dy, goals[0]);
                if (na < 0) {
                    continue;
                }
                for (int ob = 0; ob < 5; ob++) {
                    int nb = nextCell(width, height, walkable, b, ob, dx, dy, goals[1]);
                    if (nb < 0 || na == nb || (na == b && nb == a)) {
                        continue;
                    }
                    int ns = na * cells + nb;
                    int nc = cost + stepCost;
                    if (nc < dist[ns]) {
                        dist[ns] = nc;
                        queue.add(new int[] {nc, ns});
                    }
                }
            }
        }
        return -1;
    }

    private static int nextCell(int width, int height, boolean[] walkable, int cell, int option,
                                int[] dx, int[] dy, int goal) {
        if (cell == goal) {
            return option == 0 ? cell : -1;
        }
        if (option == 0) {
            return cell;
        }
        int x = cell % width + dx[option];
        int y = cell / width + dy[option];
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return -1;
        }
        int next = y * width + x;
        return walkable[next] ? next : -1;
    }

    /**
     * Prüft, ob zwei Pfade keinen Konflikt haben (Vertex- oder Kantentausch).
     *
     * @param paths aufgefüllte Pfade
     * @return {@code true}, wenn kein Konflikt existiert
     */
    public static boolean isConflictFree(int[][] paths) {
        int length = paths[0].length;
        for (int t = 0; t < length; t++) {
            for (int a = 0; a < paths.length; a++) {
                for (int b = a + 1; b < paths.length; b++) {
                    if (paths[a][t] == paths[b][t]) {
                        return false;
                    }
                    if (t + 1 < length && paths[a][t] == paths[b][t + 1] && paths[b][t] == paths[a][t + 1]) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
