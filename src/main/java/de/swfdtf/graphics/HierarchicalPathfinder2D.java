package de.swfdtf.graphics;

import de.swfdtf.graphics.GridPathfinder2D.GridCell;
import de.swfdtf.graphics.GridPathfinder2D.GridMap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * HPA*-Pfadsuche ({@code #1140}): Das Gitter wird in Cluster zerlegt, Übergänge an den Clustergrenzen werden zu
 * Portalknoten, deren Wege innerhalb eines Clusters vorberechnet sind. Eine Anfrage verbindet nur Start und Ziel
 * mit ihren Clustern, sucht im Portalgraphen (gewichtetes A*) und liefert sofort den ersten Schritt; spätere
 * Abschnitte verfeinert {@link #refine}. Schrittkosten 10 gerade, 14 diagonal ohne Eckenschneiden.
 * Nach Gitteränderungen neu erzeugen. Nicht thread-sicher.
 */
public final class HierarchicalPathfinder2D {

    private static final int[] DX = {0, 1, 0, -1, 1, 1, -1, -1};
    private static final int[] DY = {-1, 0, 1, 0, -1, 1, 1, -1};
    /** Gewicht der Heuristik: wenig Umweg gegen deutlich weniger Expansionen. */
    private static final double GREED = 1.3;

    /**
     * Ergebnis einer Anfrage.
     *
     * @param firstStep erster Bewegungsvektor in Kacheln ({@code -1..1}), als Kachel kodiert
     * @param portals Start, durchlaufene Portalkacheln, Ziel
     * @param cost Wegkosten
     */
    public record Route(GridCell firstStep, List<GridCell> portals, int cost) {
    }

    private final GridMap grid;
    private final int size;
    private final int width;
    private final int clustersX;
    private int[] nodeCell = new int[1024];
    private int nodes;
    private int[][] edges;
    private int[][] weights;
    private final List<List<Integer>> clusterNodes = new ArrayList<>();
    private final List<int[]> inter = new ArrayList<>();
    private final Local startLocal;
    private final Local goalLocal;
    private final int[] g;
    private final int[] from;
    private final int[] stamp;
    private final int[] closed;
    private final Heap heap = new Heap();
    private int generation;

    /**
     * Berechnet den Portalgraphen.
     *
     * @param grid Gitter
     * @param clusterSize Kantenlänge eines Clusters (≥ 4)
     */
    public HierarchicalPathfinder2D(GridMap grid, int clusterSize) {
        if (clusterSize < 4) {
            throw new IllegalArgumentException("clusterSize muss >= 4 sein");
        }
        this.grid = grid;
        this.size = clusterSize;
        this.width = grid.getWidth();
        this.clustersX = (width + size - 1) / size;
        int clustersY = (grid.getHeight() + size - 1) / size;
        for (int i = 0; i < clustersX * clustersY; i++) {
            clusterNodes.add(new ArrayList<>());
        }
        this.startLocal = new Local();
        this.goalLocal = new Local();
        int[] nodeAt = new int[width * grid.getHeight()];
        Arrays.fill(nodeAt, -1);
        for (int b = size; b < width; b += size) {
            entrances(nodeAt, b, grid.getHeight(), true);
        }
        for (int b = size; b < grid.getHeight(); b += size) {
            entrances(nodeAt, b, width, false);
        }
        connectAll();
        g = new int[nodes + 2];
        from = new int[nodes + 2];
        stamp = new int[nodes + 2];
        closed = new int[nodes + 2];
    }

    private void entrances(int[] nodeAt, int border, int length, boolean vertical) {
        int run = -1;
        for (int i = 0; i <= length; i++) {
            boolean open = i < length && (vertical
                    ? grid.isWalkable(border - 1, i) && grid.isWalkable(border, i)
                    : grid.isWalkable(i, border - 1) && grid.isWalkable(i, border));
            if (run >= 0 && (!open || i % size == 0)) {
                int end = i - 1;
                if (end - run < 6) {
                    transition(nodeAt, border, (run + end) / 2, vertical);
                } else {
                    transition(nodeAt, border, run, vertical);
                    transition(nodeAt, border, end, vertical);
                }
                run = -1;
            }
            if (open && run < 0) {
                run = i;
            }
        }
    }

    private void transition(int[] nodeAt, int border, int i, boolean vertical) {
        int a = node(nodeAt, vertical ? i * width + border - 1 : (border - 1) * width + i);
        int b = node(nodeAt, vertical ? i * width + border : border * width + i);
        inter.add(new int[] {a, b});
    }

    private int node(int[] nodeAt, int cell) {
        if (nodeAt[cell] < 0) {
            if (nodes == nodeCell.length) {
                nodeCell = Arrays.copyOf(nodeCell, nodes * 2);
            }
            nodeCell[nodes] = cell;
            clusterNodes.get(cluster(cell)).add(nodes);
            nodeAt[cell] = nodes++;
        }
        return nodeAt[cell];
    }

    private int cluster(int cell) {
        return cell / width / size * clustersX + cell % width / size;
    }

    private void connectAll() {
        List<List<int[]>> out = new ArrayList<>();
        for (int i = 0; i < nodes; i++) {
            out.add(new ArrayList<>());
        }
        for (int[] pair : inter) {
            out.get(pair[0]).add(new int[] {pair[1], 10});
            out.get(pair[1]).add(new int[] {pair[0], 10});
        }
        for (List<Integer> members : clusterNodes) {
            for (int a : members) {
                startLocal.search(nodeCell[a]);
                for (int b : members) {
                    int d = startLocal.distance(nodeCell[b]);
                    if (a != b && d >= 0) {
                        out.get(a).add(new int[] {b, d});
                    }
                }
            }
        }
        edges = new int[nodes][];
        weights = new int[nodes][];
        for (int i = 0; i < nodes; i++) {
            List<int[]> list = out.get(i);
            edges[i] = new int[list.size()];
            weights[i] = new int[list.size()];
            for (int k = 0; k < list.size(); k++) {
                edges[i][k] = list.get(k)[0];
                weights[i][k] = list.get(k)[1];
            }
        }
    }

    /**
     * Plant eine Route.
     *
     * @param start Start
     * @param goal Ziel
     * @return Route oder {@code null}, wenn unerreichbar
     */
    public Route find(GridCell start, GridCell goal) {
        if (!grid.isWalkable(start.x(), start.y()) || !grid.isWalkable(goal.x(), goal.y())) {
            return null;
        }
        int s = start.y() * width + start.x();
        int t = goal.y() * width + goal.x();
        startLocal.search(s);
        goalLocal.search(t);
        int startNode = nodes;
        int goalNode = nodes + 1;
        generation++;
        heap.clear();
        for (int n : clusterNodes.get(cluster(s))) {
            relax(n, startNode, startLocal.distance(nodeCell[n]), t);
        }
        if (cluster(s) == cluster(t)) {
            relax(goalNode, startNode, startLocal.distance(t), t);
        }
        int goalCluster = cluster(t);
        while (!heap.isEmpty()) {
            int cur = heap.pop();
            if (closed[cur] == generation) {
                continue;
            }
            closed[cur] = generation;
            if (cur == goalNode) {
                return route(start, goal, s);
            }
            for (int k = 0; k < edges[cur].length; k++) {
                relax(edges[cur][k], cur, g[cur] + weights[cur][k], t);
            }
            if (cluster(nodeCell[cur]) == goalCluster) {
                int d = goalLocal.distance(nodeCell[cur]);
                if (d >= 0) {
                    relax(goalNode, cur, g[cur] + d, t);
                }
            }
        }
        return null;
    }

    private void relax(int node, int parent, int cost, int target) {
        if (cost < 0 || closed[node] == generation || stamp[node] == generation && g[node] <= cost) {
            return;
        }
        stamp[node] = generation;
        g[node] = cost;
        from[node] = parent;
        int h = 0;
        if (node < nodes) {
            int dx = Math.abs(nodeCell[node] % width - target % width);
            int dy = Math.abs(nodeCell[node] / width - target / width);
            h = 10 * Math.max(dx, dy) + 4 * Math.min(dx, dy);
        }
        heap.push((long) (cost + GREED * h), node);
    }

    private Route route(GridCell start, GridCell goal, int s) {
        List<GridCell> portals = new ArrayList<>();
        portals.add(goal);
        for (int n = from[nodes + 1]; n != nodes; n = from[n]) {
            portals.add(new GridCell(nodeCell[n] % width, nodeCell[n] / width));
        }
        portals.add(start);
        Collections.reverse(portals);
        GridCell next = portals.stream().filter(c -> !c.equals(start)).findFirst().orElse(start);
        List<GridCell> first = refine(start, next);
        GridCell step = first.size() < 2 ? new GridCell(0, 0)
                : new GridCell(first.get(1).x() - start.x(), first.get(1).y() - start.y());
        return new Route(step, portals, g[nodes + 1]);
    }

    /**
     * Verfeinert einen Abschnitt zwischen zwei aufeinanderfolgenden Portalkacheln.
     *
     * @param a Anfang
     * @param b Ende (im selben Cluster oder direkt benachbart)
     * @return Kacheln von {@code a} bis {@code b}
     */
    public List<GridCell> refine(GridCell a, GridCell b) {
        int s = a.y() * width + a.x();
        int t = b.y() * width + b.x();
        if (cluster(s) != cluster(t)) {
            return List.of(a, b);
        }
        startLocal.search(s);
        List<GridCell> path = new ArrayList<>();
        for (int c = startLocal.index(t); c >= 0; c = startLocal.parent[c]) {
            path.add(new GridCell(startLocal.x0 + c % size, startLocal.y0 + c / size));
        }
        Collections.reverse(path);
        return path;
    }

    /** Dijkstra innerhalb eines Clusters mit Bucket-Warteschlange (Kosten 10/14). */
    private final class Local {
        private final int[] dist = new int[size * size];
        private final int[] parent = new int[size * size];
        private final int[][] bucket = new int[16][size * size * 8];
        private final int[] count = new int[16];
        private int x0;
        private int y0;

        int index(int cell) {
            return (cell / width - y0) * size + cell % width - x0;
        }

        int distance(int cell) {
            int d = dist[index(cell)];
            return d == Integer.MAX_VALUE ? -1 : d;
        }

        void search(int source) {
            x0 = source % width / size * size;
            y0 = source / width / size * size;
            Arrays.fill(dist, Integer.MAX_VALUE);
            int s = index(source);
            dist[s] = 0;
            parent[s] = -1;
            bucket[0][0] = s;
            count[0] = 1;
            int pending = 1;
            for (int d = 0; pending > 0; d++) {
                int slot = d & 15;
                for (int i = 0; i < count[slot]; i++) {
                    int cur = bucket[slot][i];
                    if (dist[cur] != d) {
                        continue;
                    }
                    int x = x0 + cur % size;
                    int y = y0 + cur / size;
                    for (int k = 0; k < 8; k++) {
                        int nx = x + DX[k];
                        int ny = y + DY[k];
                        if (nx < x0 || ny < y0 || nx >= x0 + size || ny >= y0 + size || !grid.isWalkable(nx, ny)
                                || k >= 4 && (!grid.isWalkable(nx, y) || !grid.isWalkable(x, ny))) {
                            continue;
                        }
                        int nb = (ny - y0) * size + nx - x0;
                        int nd = d + (k < 4 ? 10 : 14);
                        if (nd < dist[nb]) {
                            dist[nb] = nd;
                            parent[nb] = cur;
                            bucket[nd & 15][count[nd & 15]++] = nb;
                            pending++;
                        }
                    }
                }
                pending -= count[slot];
                count[slot] = 0;
            }
        }
    }

    /** Binärheap auf primitiven Feldern. */
    private static final class Heap {
        private long[] key = new long[256];
        private int[] value = new int[256];
        private int count;

        boolean isEmpty() {
            return count == 0;
        }

        void clear() {
            count = 0;
        }

        void push(long k, int v) {
            if (count == key.length) {
                key = Arrays.copyOf(key, count * 2);
                value = Arrays.copyOf(value, count * 2);
            }
            int i = count++;
            while (i > 0 && key[(i - 1) / 2] > k) {
                key[i] = key[(i - 1) / 2];
                value[i] = value[(i - 1) / 2];
                i = (i - 1) / 2;
            }
            key[i] = k;
            value[i] = v;
        }

        int pop() {
            int top = value[0];
            long k = key[--count];
            int v = value[count];
            int i = 0;
            while (2 * i + 1 < count) {
                int c = 2 * i + 1;
                if (c + 1 < count && key[c + 1] < key[c]) {
                    c++;
                }
                if (key[c] >= k) {
                    break;
                }
                key[i] = key[c];
                value[i] = value[c];
                i = c;
            }
            key[i] = k;
            value[i] = v;
            return top;
        }
    }
}
