package de.swfdtf.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Hierarchischer HPA*-Pathfinder ({@code #4435}) auf einem 8-Nachbarn-Gitter ohne Ecken-Schneiden.
 *
 * <p>Die Karte wird in quadratische Cluster (Vorgabe 64×64 Zellen = 64 m bei 1 m Zellgröße) zerlegt. Jeder
 * Durchgang zwischen zwei Nachbarclustern wird zu einem Portal-Knotenpaar (kurze Durchgänge: Mitte, lange: beide
 * Enden). Im Vorlauf werden die Distanzen zwischen allen Portalen eines Clusters per begrenzter Dijkstra-Suche
 * berechnet (parallel je Cluster) und als Intra-Cluster-Kanten gespeichert. Eine Anfrage verbindet Start und Ziel
 * mit den Portalen ihres Clusters, sucht per A* im abstrakten Graphen und verfeinert den Pfad je Cluster.
 * Kosten sind ganzzahlig ({@value #STRAIGHT} gerade, {@value #DIAGONAL} diagonal).</p>
 *
 * <p>Nach dem Konstruktor unveränderlich und damit thread-sicher für parallele Anfragen. Der Pfad ist gültig,
 * aber (wie bei HPA* üblich) nicht zwingend kostenminimal.</p>
 */
public final class HpaStarPathfinder {

    /** Kosten eines geraden Schritts. */
    public static final int STRAIGHT = 10;
    /** Kosten eines diagonalen Schritts. */
    public static final int DIAGONAL = 14;
    /** Standard-Clustergröße in Zellen. */
    public static final int DEFAULT_CLUSTER_SIZE = 64;

    private static final int[] DX = {0, 1, 0, -1, 1, 1, -1, -1};
    private static final int[] DY = {-1, 0, 1, 0, -1, 1, 1, -1};
    private static final int LONG_ENTRANCE = 6;

    /**
     * Ergebnis einer Pfadsuche.
     *
     * @param cells    Zellindizes ({@code y * width + x}) von Start bis Ziel, {@code null} wenn kein Pfad existiert
     * @param cost     Gesamtkosten des Pfads (0 ohne Pfad)
     * @param expanded Anzahl expandierter Knoten (abstrakte und Zellknoten, inkl. Verfeinerung)
     */
    public record PathResult(int[] cells, int cost, int expanded) {

        /**
         * Prüft, ob ein Pfad gefunden wurde.
         *
         * @return {@code true} bei gefundenem Pfad
         */
        public boolean found() {
            return cells != null;
        }
    }

    private final int width;
    private final int height;
    private final int clusterSize;
    private final int clustersX;
    private final boolean[] walkable;
    private final int[] nodeCell;
    private final int[][] adjTo;
    private final int[][] adjCost;
    private final int[][] clusterNodes;

    /**
     * Baut den Cluster-Graphen (Vorberechnung).
     *
     * @param width       Kartenbreite in Zellen
     * @param height      Kartenhöhe in Zellen
     * @param walkable    begehbare Zellen, {@code y * width + x}; wird nicht kopiert und darf nicht mehr
     *                    verändert werden
     * @param clusterSize Clusterkantenlänge in Zellen (mindestens 2)
     */
    public HpaStarPathfinder(int width, int height, boolean[] walkable, int clusterSize) {
        if (width < 1 || height < 1 || walkable.length != width * height || clusterSize < 2) {
            throw new IllegalArgumentException("invalid grid");
        }
        this.width = width;
        this.height = height;
        this.walkable = walkable;
        this.clusterSize = clusterSize;
        this.clustersX = (width + clusterSize - 1) / clusterSize;
        int clustersY = (height + clusterSize - 1) / clusterSize;
        Map<Integer, Integer> cellToNode = new HashMap<>();
        List<Integer> cells = new ArrayList<>();
        List<int[]> interEdges = new ArrayList<>();
        for (int cy = 0; cy < clustersY; cy++) {
            for (int cx = 0; cx < clustersX; cx++) {
                if (cx + 1 < clustersX) {
                    int x = (cx + 1) * clusterSize - 1;
                    scanBorder(cy * clusterSize, Math.min(height, (cy + 1) * clusterSize), true, x, cellToNode, cells,
                            interEdges);
                }
                if (cy + 1 < clustersY) {
                    int y = (cy + 1) * clusterSize - 1;
                    scanBorder(cx * clusterSize, Math.min(width, (cx + 1) * clusterSize), false, y, cellToNode, cells,
                            interEdges);
                }
            }
        }
        int n = cells.size();
        nodeCell = new int[n];
        List<List<Integer>> perCluster = new ArrayList<>();
        for (int i = 0; i < clustersX * clustersY; i++) {
            perCluster.add(new ArrayList<>());
        }
        for (int i = 0; i < n; i++) {
            nodeCell[i] = cells.get(i);
            perCluster.get(clusterOf(nodeCell[i])).add(i);
        }
        clusterNodes = new int[perCluster.size()][];
        for (int i = 0; i < clusterNodes.length; i++) {
            clusterNodes[i] = perCluster.get(i).stream().mapToInt(Integer::intValue).toArray();
        }
        IntList[] to = new IntList[n];
        IntList[] cost = new IntList[n];
        for (int i = 0; i < n; i++) {
            to[i] = new IntList();
            cost[i] = new IntList();
        }
        for (int[] e : interEdges) {
            to[e[0]].add(e[1]);
            cost[e[0]].add(STRAIGHT);
            to[e[1]].add(e[0]);
            cost[e[1]].add(STRAIGHT);
        }
        int[][] intra = new int[clusterNodes.length][];
        IntStream.range(0, clusterNodes.length).parallel().forEach(c -> intra[c] = intraEdges(c));
        for (int[] triples : intra) {
            for (int i = 0; i < triples.length; i += 3) {
                to[triples[i]].add(triples[i + 1]);
                cost[triples[i]].add(triples[i + 2]);
            }
        }
        adjTo = new int[n][];
        adjCost = new int[n][];
        for (int i = 0; i < n; i++) {
            adjTo[i] = to[i].toArray();
            adjCost[i] = cost[i].toArray();
        }
    }

    /**
     * Anzahl der Portal-Knoten des abstrakten Graphen.
     *
     * @return Knotenanzahl
     */
    public int portalCount() {
        return nodeCell.length;
    }

    /**
     * Hierarchische Pfadsuche.
     *
     * @param sx Start-X
     * @param sy Start-Y
     * @param gx Ziel-X
     * @param gy Ziel-Y
     * @return Ergebnis (ohne Pfad, wenn Start/Ziel blockiert oder nicht verbunden)
     */
    public PathResult findPath(int sx, int sy, int gx, int gy) {
        if (!inside(sx, sy) || !inside(gx, gy) || !walkable[sy * width + sx] || !walkable[gy * width + gx]) {
            return new PathResult(null, 0, 0);
        }
        int sc = clusterOf(sy * width + sx);
        int gc = clusterOf(gy * width + gx);
        if (sc == gc) {
            int[] r = clusterRect(sc);
            PathResult local = search(r[0], r[1], r[2], r[3], sx, sy, gx, gy);
            if (local.found()) {
                return local;
            }
        }
        int expanded = 0;
        int[] sr = clusterRect(sc);
        int[] sdist = new int[(sr[2] - sr[0] + 1) * (sr[3] - sr[1] + 1)];
        expanded += dijkstra(sr, sx, sy, sdist);
        int[] gr = clusterRect(gc);
        int[] gdist = new int[(gr[2] - gr[0] + 1) * (gr[3] - gr[1] + 1)];
        expanded += dijkstra(gr, gx, gy, gdist);
        int n = nodeCell.length;
        int start = n;
        int goal = n + 1;
        int[] goalCost = new int[n + 2];
        Arrays.fill(goalCost, -1);
        for (int node : clusterNodes[gc]) {
            goalCost[node] = gdist[localIndex(gr, nodeCell[node])];
        }
        int[] g = new int[n + 2];
        Arrays.fill(g, Integer.MAX_VALUE);
        int[] parent = new int[n + 2];
        Arrays.fill(parent, -1);
        boolean[] closed = new boolean[n + 2];
        LongHeap open = new LongHeap();
        g[start] = 0;
        open.push(pack(0, start));
        while (!open.isEmpty()) {
            long top = open.pop();
            int node = (int) top;
            if (closed[node]) {
                continue;
            }
            closed[node] = true;
            expanded++;
            if (node == goal) {
                break;
            }
            if (node == start) {
                for (int cn : clusterNodes[sc]) {
                    int d = sdist[localIndex(sr, nodeCell[cn])];
                    if (d >= 0) {
                        relax(open, g, parent, cn, node, d, nodeCell[cn], gx, gy);
                    }
                }
                continue;
            }
            for (int i = 0; i < adjTo[node].length; i++) {
                relax(open, g, parent, adjTo[node][i], node, g[node] + adjCost[node][i], nodeCell[adjTo[node][i]],
                        gx, gy);
            }
            if (goalCost[node] >= 0) {
                relax(open, g, parent, goal, node, g[node] + goalCost[node], gy * width + gx, gx, gy);
            }
        }
        if (g[goal] == Integer.MAX_VALUE) {
            return new PathResult(null, 0, expanded);
        }
        List<Integer> abstractPath = new ArrayList<>();
        for (int cur = goal; cur != -1; cur = parent[cur]) {
            abstractPath.add(0, cur);
        }
        IntList cells = new IntList();
        cells.add(sy * width + sx);
        int[] expandedRef = {0};
        for (int i = 1; i < abstractPath.size(); i++) {
            int prevCell = cells.get(cells.size() - 1);
            int node = abstractPath.get(i);
            int cell = node == goal ? gy * width + gx : nodeCell[node];
            if (clusterOf(prevCell) == clusterOf(cell)) {
                int[] r = clusterRect(clusterOf(cell));
                PathResult seg = search(r[0], r[1], r[2], r[3], prevCell % width, prevCell / width, cell % width,
                        cell / width);
                expandedRef[0] += seg.expanded();
                for (int k = 1; k < seg.cells().length; k++) {
                    cells.add(seg.cells()[k]);
                }
            } else {
                cells.add(cell);
            }
        }
        int[] path = cells.toArray();
        return new PathResult(path, pathCost(path), expanded + expandedRef[0]);
    }

    /**
     * Flache A*-Suche über die gesamte Karte (Referenz für Vergleiche).
     *
     * @param sx Start-X
     * @param sy Start-Y
     * @param gx Ziel-X
     * @param gy Ziel-Y
     * @return Ergebnis mit kostenminimalem Pfad
     */
    public PathResult findPathFlat(int sx, int sy, int gx, int gy) {
        if (!inside(sx, sy) || !inside(gx, gy) || !walkable[sy * width + sx] || !walkable[gy * width + gx]) {
            return new PathResult(null, 0, 0);
        }
        return search(0, 0, width - 1, height - 1, sx, sy, gx, gy);
    }

    private boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    private int clusterOf(int cell) {
        return (cell / width / clusterSize) * clustersX + (cell % width) / clusterSize;
    }

    private int[] clusterRect(int cluster) {
        int cx = cluster % clustersX;
        int cy = cluster / clustersX;
        return new int[] {cx * clusterSize, cy * clusterSize, Math.min(width, (cx + 1) * clusterSize) - 1,
            Math.min(height, (cy + 1) * clusterSize) - 1};
    }

    private int localIndex(int[] rect, int cell) {
        return (cell / width - rect[1]) * (rect[2] - rect[0] + 1) + (cell % width - rect[0]);
    }

    private int pathCost(int[] path) {
        int c = 0;
        for (int i = 1; i < path.length; i++) {
            int dx = Math.abs(path[i] % width - path[i - 1] % width);
            int dy = Math.abs(path[i] / width - path[i - 1] / width);
            c += dx + dy == 2 ? DIAGONAL : STRAIGHT;
        }
        return c;
    }

    private static long pack(int f, int id) {
        return ((long) f << 32) | (id & 0xFFFFFFFFL);
    }

    private int octile(int cell, int gx, int gy) {
        int dx = Math.abs(cell % width - gx);
        int dy = Math.abs(cell / width - gy);
        return STRAIGHT * (dx + dy) - (2 * STRAIGHT - DIAGONAL) * Math.min(dx, dy);
    }

    private void relax(LongHeap open, int[] g, int[] parent, int to, int from, int newCost, int toCell, int gx,
                       int gy) {
        if (newCost < g[to]) {
            g[to] = newCost;
            parent[to] = from;
            open.push(pack(newCost + octile(toCell, gx, gy), to));
        }
    }

    private void scanBorder(int from, int to, boolean vertical, int line, Map<Integer, Integer> cellToNode,
                            List<Integer> cells, List<int[]> interEdges) {
        int runStart = -1;
        for (int i = from; i <= to; i++) {
            boolean open = false;
            if (i < to) {
                int a = vertical ? i * width + line : line * width + i;
                int b = vertical ? a + 1 : a + width;
                open = walkable[a] && walkable[b];
            }
            if (open && runStart < 0) {
                runStart = i;
            } else if (!open && runStart >= 0) {
                int len = i - runStart;
                if (len < LONG_ENTRANCE) {
                    addEntrance(runStart + len / 2, vertical, line, cellToNode, cells, interEdges);
                } else {
                    addEntrance(runStart, vertical, line, cellToNode, cells, interEdges);
                    addEntrance(i - 1, vertical, line, cellToNode, cells, interEdges);
                }
                runStart = -1;
            }
        }
    }

    private void addEntrance(int pos, boolean vertical, int line, Map<Integer, Integer> cellToNode,
                             List<Integer> cells, List<int[]> interEdges) {
        int a = vertical ? pos * width + line : line * width + pos;
        int b = vertical ? a + 1 : a + width;
        int na = cellToNode.computeIfAbsent(a, k -> {
            cells.add(k);
            return cells.size() - 1;
        });
        int nb = cellToNode.computeIfAbsent(b, k -> {
            cells.add(k);
            return cells.size() - 1;
        });
        interEdges.add(new int[] {na, nb});
    }

    private int[] intraEdges(int cluster) {
        int[] nodes = clusterNodes[cluster];
        int[] rect = clusterRect(cluster);
        int[] dist = new int[(rect[2] - rect[0] + 1) * (rect[3] - rect[1] + 1)];
        IntList out = new IntList();
        for (int a : nodes) {
            dijkstra(rect, nodeCell[a] % width, nodeCell[a] / width, dist);
            for (int b : nodes) {
                int d = dist[localIndex(rect, nodeCell[b])];
                if (a != b && d >= 0) {
                    out.add(a);
                    out.add(b);
                    out.add(d);
                }
            }
        }
        return out.toArray();
    }

    private boolean canStep(int x, int y, int d, int[] rect) {
        int nx = x + DX[d];
        int ny = y + DY[d];
        if (nx < rect[0] || ny < rect[1] || nx > rect[2] || ny > rect[3] || !walkable[ny * width + nx]) {
            return false;
        }
        return d < 4 || (walkable[y * width + nx] && walkable[ny * width + x]);
    }

    /** Dijkstra im Rechteck; füllt {@code dist} (−1 = unerreicht), liefert expandierte Zellen. */
    private int dijkstra(int[] rect, int sx, int sy, int[] dist) {
        Arrays.fill(dist, -1);
        int rw = rect[2] - rect[0] + 1;
        boolean[] closed = new boolean[dist.length];
        LongHeap heap = new LongHeap();
        int si = (sy - rect[1]) * rw + (sx - rect[0]);
        dist[si] = 0;
        heap.push(pack(0, si));
        int expanded = 0;
        while (!heap.isEmpty()) {
            long top = heap.pop();
            int idx = (int) top;
            if (closed[idx]) {
                continue;
            }
            closed[idx] = true;
            expanded++;
            int x = rect[0] + idx % rw;
            int y = rect[1] + idx / rw;
            for (int d = 0; d < 8; d++) {
                if (canStep(x, y, d, rect)) {
                    int ni = (y + DY[d] - rect[1]) * rw + (x + DX[d] - rect[0]);
                    int nc = dist[idx] + (d < 4 ? STRAIGHT : DIAGONAL);
                    if (!closed[ni] && (dist[ni] < 0 || nc < dist[ni])) {
                        dist[ni] = nc;
                        heap.push(pack(nc, ni));
                    }
                }
            }
        }
        return expanded;
    }

    /** A* innerhalb eines Rechtecks (Cluster oder ganze Karte). */
    private PathResult search(int rx0, int ry0, int rx1, int ry1, int sx, int sy, int gx, int gy) {
        int[] rect = {rx0, ry0, rx1, ry1};
        int rw = rx1 - rx0 + 1;
        int size = rw * (ry1 - ry0 + 1);
        int[] g = new int[size];
        Arrays.fill(g, Integer.MAX_VALUE);
        byte[] parentDir = new byte[size];
        boolean[] closed = new boolean[size];
        LongHeap open = new LongHeap();
        int si = (sy - ry0) * rw + (sx - rx0);
        int gi = (gy - ry0) * rw + (gx - rx0);
        g[si] = 0;
        open.push(pack(octile(sy * width + sx, gx, gy), si));
        int expanded = 0;
        while (!open.isEmpty()) {
            int idx = (int) open.pop();
            if (closed[idx]) {
                continue;
            }
            closed[idx] = true;
            expanded++;
            if (idx == gi) {
                break;
            }
            int x = rx0 + idx % rw;
            int y = ry0 + idx / rw;
            for (int d = 0; d < 8; d++) {
                if (canStep(x, y, d, rect)) {
                    int ni = (y + DY[d] - ry0) * rw + (x + DX[d] - rx0);
                    int nc = g[idx] + (d < 4 ? STRAIGHT : DIAGONAL);
                    if (!closed[ni] && nc < g[ni]) {
                        g[ni] = nc;
                        parentDir[ni] = (byte) (d + 1);
                        open.push(pack(nc + octile((y + DY[d]) * width + x + DX[d], gx, gy), ni));
                    }
                }
            }
        }
        if (g[gi] == Integer.MAX_VALUE) {
            return new PathResult(null, 0, expanded);
        }
        IntList rev = new IntList();
        int x = gx;
        int y = gy;
        rev.add(y * width + x);
        while (x != sx || y != sy) {
            int d = parentDir[(y - ry0) * rw + (x - rx0)] - 1;
            x -= DX[d];
            y -= DY[d];
            rev.add(y * width + x);
        }
        int[] path = rev.toArray();
        for (int i = 0, j = path.length - 1; i < j; i++, j--) {
            int t = path[i];
            path[i] = path[j];
            path[j] = t;
        }
        return new PathResult(path, g[gi], expanded);
    }

    /** Wachsende int-Liste. */
    private static final class IntList {
        private int[] data = new int[8];
        private int size;

        void add(int v) {
            if (size == data.length) {
                data = Arrays.copyOf(data, size * 2);
            }
            data[size++] = v;
        }

        int get(int i) {
            return data[i];
        }

        int size() {
            return size;
        }

        int[] toArray() {
            return Arrays.copyOf(data, size);
        }
    }

    /** Binärer Min-Heap über {@code long}-Schlüssel (Priorität in den oberen 32 Bit). */
    private static final class LongHeap {
        private long[] a = new long[64];
        private int size;

        boolean isEmpty() {
            return size == 0;
        }

        void push(long v) {
            if (size == a.length) {
                a = Arrays.copyOf(a, size * 2);
            }
            int i = size++;
            while (i > 0) {
                int p = (i - 1) >>> 1;
                if (a[p] <= v) {
                    break;
                }
                a[i] = a[p];
                i = p;
            }
            a[i] = v;
        }

        long pop() {
            long top = a[0];
            long v = a[--size];
            int i = 0;
            while (true) {
                int c = 2 * i + 1;
                if (c >= size) {
                    break;
                }
                if (c + 1 < size && a[c + 1] < a[c]) {
                    c++;
                }
                if (a[c] >= v) {
                    break;
                }
                a[i] = a[c];
                i = c;
            }
            a[i] = v;
            return top;
        }
    }
}
