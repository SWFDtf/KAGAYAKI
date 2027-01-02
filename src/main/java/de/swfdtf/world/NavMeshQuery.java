package de.swfdtf.world;

import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * Pfadsuche auf einem NavMesh: A* über den Polygon-Graphen mit anschließender Glättung durch den
 * Simple-Stupid-Funnel-Algorithmus über die Portal-Kanten ({@code #4434}).
 *
 * <p>Der Graph hat je Polygon einen Knoten; Kanten sind die Nachbarschaften. Die Pfadkosten laufen über die
 * Portalmittelpunkte (wie bei Detour), die Heuristik ist die euklidische Distanz zum Ziel. Aus dem Polygon-Korridor
 * entstehen Portale (links/rechts, orientierungsunabhängig bestimmt); der Funnel liefert den kürzesten Weg durch den
 * Korridor, dessen Wegpunkte ausschließlich Portalecken sind.</p>
 *
 * <p><b>Agentenradius:</b> Jede Portalecke an einer Wand wird um den Radius von den angrenzenden Wänden nach innen
 * versetzt (Gehrung: Schnittpunkt der um {@code radius} versetzten Wandgeraden, bei nur einer Wand entlang ihrer
 * Normalen). Der Funnel läuft über diese versetzten Ecken, die Wegpunkte und Segmente bleiben dadurch außerhalb der
 * um den Radius aufgeweiteten Hindernispolygone. Ist ein Portal zu schmal, wird es auf seinen Mittelpunkt
 * reduziert. Doppelte und kollineare Zwischenpunkte werden entfernt.</p>
 */
public final class NavMeshQuery {

    /**
     * Ergebnis einer Pfadsuche.
     *
     * @param found     {@code true}, wenn Start und Ziel verbunden sind
     * @param waypoints geglätteter Pfad inklusive Start und Ziel (leer, wenn nicht gefunden)
     * @param polygons  Polygon-Korridor von Start- zu Zielpolygon
     */
    public record PathResult(boolean found, List<Vec3> waypoints, int[] polygons) {
    }

    private static final int NONE = -1;

    private final float[] verts;
    private final int[][] polys;
    private final int[][] neighbors;
    private final List<List<double[]>> wallDirections;
    private final double[][] centroids;
    private final NavArea[] areas;

    /**
     * Erzeugt eine Abfrage über beliebigen Polygondaten.
     *
     * @param verts     Vertices {@code xyz}
     * @param polys     Eckindizes je Polygon (konvex, Orientierung beliebig)
     * @param neighbors Nachbarpolygon je Kante (Kante {@code k} = Ecke {@code k} → {@code k+1}); negativ = Wand
     */
    public NavMeshQuery(float[] verts, int[][] polys, int[][] neighbors) {
        this.verts = verts.clone();
        this.polys = polys.clone();
        this.neighbors = neighbors.clone();
        this.areas = new NavArea[polys.length];
        Arrays.fill(areas, NavArea.GROUND);
        int vertexCount = verts.length / 3;
        wallDirections = new ArrayList<>(vertexCount);
        for (int i = 0; i < vertexCount; i++) {
            wallDirections.add(new ArrayList<>(2));
        }
        centroids = new double[polys.length][2];
        for (int p = 0; p < polys.length; p++) {
            int n = polys[p].length;
            for (int k = 0; k < n; k++) {
                int v0 = polys[p][k];
                centroids[p][0] += x(v0) / n;
                centroids[p][1] += z(v0) / n;
            }
        }
        for (int p = 0; p < polys.length; p++) {
            int n = polys[p].length;
            for (int k = 0; k < n; k++) {
                if (neighbors[p][k] >= 0) {
                    continue;
                }
                int v0 = polys[p][k];
                int v1 = polys[p][(k + 1) % n];
                double ex = x(v1) - x(v0);
                double ez = z(v1) - z(v0);
                double len = Math.hypot(ex, ez);
                if (len < 1e-12) {
                    continue;
                }
                double nx = -ez / len;
                double nz = ex / len;
                // Normale zeigt zur Polygonmitte (ins Begehbare)
                if (nx * (centroids[p][0] - x(v0)) + nz * (centroids[p][1] - z(v0)) < 0) {
                    nx = -nx;
                    nz = -nz;
                }
                wallDirections.get(v0).add(new double[] {nx, nz});
                wallDirections.get(v1).add(new double[] {nx, nz});
            }
        }
    }

    /**
     * Erzeugt eine Abfrage über einem gebauten {@link PolyMesh}.
     *
     * @param mesh NavMesh
     * @return Abfrage
     */
    public static NavMeshQuery of(PolyMesh mesh) {
        float[] v = new float[mesh.vertexCount() * 3];
        for (int i = 0; i < mesh.vertexCount(); i++) {
            float[] w = mesh.vertexWorld(i);
            System.arraycopy(w, 0, v, i * 3, 3);
        }
        int[][] polys = new int[mesh.polygonCount()][];
        int[][] nbrs = new int[mesh.polygonCount()][];
        for (int p = 0; p < polys.length; p++) {
            polys[p] = mesh.polygon(p);
            nbrs[p] = Arrays.copyOf(mesh.neighbors(p), polys[p].length);
        }
        return new NavMeshQuery(v, polys, nbrs);
    }

    /**
     * Baut eine Abfrage aus konvexen Polygonen; Nachbarn sind Polygone mit gemeinsamer Kante ({@code #4461}).
     *
     * @param verts Vertices als {@code x,y,z}-Tripel
     * @param polys Vertex-Indizes je Polygon
     * @return Abfrage
     */
    public static NavMeshQuery fromPolygons(float[] verts, int[][] polys) {
        Map<Long, int[]> open = new HashMap<>();
        int[][] nbrs = new int[polys.length][];
        for (int p = 0; p < polys.length; p++) {
            int n = polys[p].length;
            nbrs[p] = new int[n];
            Arrays.fill(nbrs[p], NONE);
            for (int k = 0; k < n; k++) {
                int a = polys[p][k];
                int b = polys[p][(k + 1) % n];
                long key = (long) Math.min(a, b) << 32 | Math.max(a, b);
                int[] other = open.remove(key);
                if (other == null) {
                    open.put(key, new int[] {p, k});
                } else {
                    nbrs[p][k] = other[0];
                    nbrs[other[0]][other[1]] = p;
                }
            }
        }
        return new NavMeshQuery(verts, polys, nbrs);
    }

    /**
     * Anzahl der Polygone.
     *
     * @return Anzahl
     */
    public int polygonCount() {
        return polys.length;
    }

    /**
     * Fläche eines Polygons ({@code #4461}).
     *
     * @param polygon Polygon
     * @return Flächenart
     */
    public NavArea area(int polygon) {
        return areas[polygon];
    }

    /**
     * Weist einem Polygon eine Flächenart zu ({@code #4461}).
     *
     * @param polygon Polygon
     * @param area    Flächenart
     */
    public void setArea(int polygon, NavArea area) {
        areas[polygon] = Objects.requireNonNull(area, "area");
    }

    float[] rawVerts() {
        return verts;
    }

    int[][] rawPolys() {
        return polys;
    }

    int[][] rawNeighbors() {
        return neighbors;
    }

    private double x(int v) {
        return verts[v * 3];
    }

    private double y(int v) {
        return verts[v * 3 + 1];
    }

    private double z(int v) {
        return verts[v * 3 + 2];
    }

    /**
     * Polygon, das den Punkt in der XZ-Ebene enthält.
     *
     * @param px X
     * @param py Y (wählt bei überlappenden Ebenen das nächstliegende Polygon)
     * @param pz Z
     * @return Polygonindex oder {@code -1}
     */
    public int findPolygon(double px, double py, double pz) {
        int best = NONE;
        double bestDy = Double.MAX_VALUE;
        for (int p = 0; p < polys.length; p++) {
            if (!contains(p, px, pz)) {
                continue;
            }
            double avg = 0;
            for (int v : polys[p]) {
                avg += y(v);
            }
            double dy = Math.abs(avg / polys[p].length - py);
            if (dy < bestDy) {
                bestDy = dy;
                best = p;
            }
        }
        return best;
    }

    private boolean contains(int p, double px, double pz) {
        int n = polys[p].length;
        boolean pos = false;
        boolean neg = false;
        for (int k = 0; k < n; k++) {
            int a = polys[p][k];
            int b = polys[p][(k + 1) % n];
            double c = (x(b) - x(a)) * (pz - z(a)) - (z(b) - z(a)) * (px - x(a));
            if (c > 1e-9) {
                pos = true;
            } else if (c < -1e-9) {
                neg = true;
            }
        }
        return !(pos && neg);
    }

    /**
     * Sucht einen geglätteten Pfad.
     *
     * @param start       Startposition
     * @param end         Zielposition
     * @param agentRadius Agentenradius (nicht negativ)
     * @return Ergebnis ({@code found == false}, wenn Start/Ziel außerhalb des Meshes oder nicht verbunden)
     */
    public PathResult findPath(Vec3 start, Vec3 end, double agentRadius) {
        return findPath(start, end, agentRadius, NavQueryFilter.DEFAULT);
    }

    /**
     * Wie {@link #findPath(Vec3, Vec3, double)} mit Flächenkosten und ausgeschlossenen Flächen ({@code #4461}).
     *
     * @param start       Start
     * @param end         Ziel
     * @param agentRadius Abstand zu Wandecken
     * @param filter      Kosten und Ausschlüsse
     * @return Pfad
     */
    public PathResult findPath(Vec3 start, Vec3 end, double agentRadius, NavQueryFilter filter) {
        int sp = findPolygon(start.x(), start.y(), start.z());
        int ep = findPolygon(end.x(), end.y(), end.z());
        if (sp == NONE || ep == NONE || filter.excludes(areas[sp]) || filter.excludes(areas[ep])) {
            return new PathResult(false, List.of(), new int[0]);
        }
        int[] corridor = astar(sp, ep, start, end, filter);
        if (corridor == null) {
            return new PathResult(false, List.of(), new int[0]);
        }
        return new PathResult(true, funnel(corridor, start, end, agentRadius), corridor);
    }

    private int[] astar(int sp, int ep, Vec3 start, Vec3 end, NavQueryFilter filter) {
        double cheapest = filter.cheapest();
        int n = polys.length;
        double[] g = new double[n];
        int[] parent = new int[n];
        double[][] pos = new double[n][];
        boolean[] closed = new boolean[n];
        Arrays.fill(g, Double.MAX_VALUE);
        Arrays.fill(parent, NONE);
        g[sp] = 0.0;
        pos[sp] = new double[] {start.x(), start.z()};
        PriorityQueue<double[]> open = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        open.add(new double[] {cheapest * Math.hypot(start.x() - end.x(), start.z() - end.z()), sp});
        while (!open.isEmpty()) {
            int cur = (int) open.poll()[1];
            if (closed[cur]) {
                continue;
            }
            closed[cur] = true;
            if (cur == ep) {
                List<Integer> path = new ArrayList<>();
                for (int p = ep; p != NONE; p = parent[p]) {
                    path.add(p);
                }
                Collections.reverse(path);
                return path.stream().mapToInt(Integer::intValue).toArray();
            }
            int m = polys[cur].length;
            for (int k = 0; k < m; k++) {
                int nb = neighbors[cur][k];
                if (nb < 0 || closed[nb] || filter.excludes(areas[nb])) {
                    continue;
                }
                int a = polys[cur][k];
                int b = polys[cur][(k + 1) % m];
                double[] mid = {(x(a) + x(b)) / 2.0, (z(a) + z(b)) / 2.0};
                double ng = g[cur]
                        + filter.cost(areas[cur]) * Math.hypot(mid[0] - pos[cur][0], mid[1] - pos[cur][1]);
                if (nb == ep) {
                    ng += filter.cost(areas[nb]) * Math.hypot(end.x() - mid[0], end.z() - mid[1]);
                }
                if (ng < g[nb]) {
                    g[nb] = ng;
                    parent[nb] = cur;
                    pos[nb] = mid;
                    double h = nb == ep ? 0 : cheapest * Math.hypot(mid[0] - end.x(), mid[1] - end.z());
                    open.add(new double[] {ng + h, nb});
                }
            }
        }
        return null;
    }

    private List<Vec3> funnel(int[] corridor, Vec3 start, Vec3 end, double radius) {
        int count = corridor.length - 1;
        double[][] left = new double[count + 2][];
        double[][] right = new double[count + 2][];
        left[0] = new double[] {start.x(), start.y(), start.z()};
        right[0] = left[0];
        for (int i = 0; i < count; i++) {
            int p = corridor[i];
            int q = corridor[i + 1];
            int k = edgeTo(p, q);
            int m = polys[p].length;
            int a = polys[p][k];
            int b = polys[p][(k + 1) % m];
            double dx = centroids[q][0] - centroids[p][0];
            double dz = centroids[q][1] - centroids[p][1];
            double midX = (x(a) + x(b)) / 2.0;
            double midZ = (z(a) + z(b)) / 2.0;
            // a ist links, wenn es gegen den Uhrzeigersinn (cross > 0) zur Laufrichtung liegt.
            boolean aLeft = dx * (z(a) - midZ) - dz * (x(a) - midX) > 0;
            int lv = aLeft ? a : b;
            int rv = aLeft ? b : a;
            double[] ml = offsetPoint(lv, radius);
            double[] mr = offsetPoint(rv, radius);
            double ux = x(rv) - x(lv);
            double uz = z(rv) - z(lv);
            double ulen2 = ux * ux + uz * uz;
            double tl = ((ml[0] - x(lv)) * ux + (ml[2] - z(lv)) * uz) / ulen2;
            double tr = ((mr[0] - x(lv)) * ux + (mr[2] - z(lv)) * uz) / ulen2;
            if (tl >= tr) {
                // Portal zu schmal für den Agenten: durch die Mitte
                ml = new double[] {(x(lv) + x(rv)) / 2.0, (y(lv) + y(rv)) / 2.0, (z(lv) + z(rv)) / 2.0};
                mr = ml;
            }
            left[i + 1] = ml;
            right[i + 1] = mr;
        }
        double[] goal = {end.x(), end.y(), end.z()};
        left[count + 1] = goal;
        right[count + 1] = goal;

        List<Vec3> path = new ArrayList<>();
        double[] apex = left[0];
        double[] portalLeft = left[0];
        double[] portalRight = right[0];
        int apexIndex = 0;
        int leftIndex = 0;
        int rightIndex = 0;
        path.add(toVec(apex));
        for (int i = 1; i <= count + 1; i++) {
            double[] l = left[i];
            double[] r = right[i];
            // rechte Seite enger ziehen
            if (cross(apex, portalRight, r) >= 0) {
                if (same(apex, portalRight) || cross(apex, portalLeft, r) < 0) {
                    portalRight = r;
                    rightIndex = i;
                } else {
                    path.add(toVec(portalLeft));
                    apex = portalLeft;
                    apexIndex = leftIndex;
                    portalLeft = apex;
                    portalRight = apex;
                    leftIndex = apexIndex;
                    rightIndex = apexIndex;
                    i = apexIndex;
                    continue;
                }
            }
            // linke Seite enger ziehen
            if (cross(apex, portalLeft, l) <= 0) {
                if (same(apex, portalLeft) || cross(apex, portalRight, l) > 0) {
                    portalLeft = l;
                    leftIndex = i;
                } else {
                    path.add(toVec(portalRight));
                    apex = portalRight;
                    apexIndex = rightIndex;
                    portalLeft = apex;
                    portalRight = apex;
                    leftIndex = apexIndex;
                    rightIndex = apexIndex;
                    i = apexIndex;
                }
            }
        }
        Vec3 last = toVec(goal);
        if (path.size() == 0 || !samePoint(path.get(path.size() - 1), last)) {
            path.add(last);
        }
        return withoutCollinear(path);
    }

    private static List<Vec3> withoutCollinear(List<Vec3> path) {
        List<Vec3> out = new ArrayList<>();
        for (Vec3 v : path) {
            if (out.isEmpty() || !samePoint(out.get(out.size() - 1), v)) {
                out.add(v);
            }
        }
        for (int i = out.size() - 2; i >= 1; i--) {
            Vec3 a = out.get(i - 1);
            Vec3 b = out.get(i);
            Vec3 c = out.get(i + 1);
            double ux = b.x() - a.x();
            double uz = b.z() - a.z();
            double vx = c.x() - b.x();
            double vz = c.z() - b.z();
            double cr = ux * vz - uz * vx;
            if (Math.abs(cr) < 1e-9 * Math.max(1.0, Math.hypot(ux, uz) * Math.hypot(vx, vz))
                    && ux * vx + uz * vz > 0.0) {
                out.remove(i);
            }
        }
        return out;
    }

    /** Orientierte Fläche: {@code (a→b) × (a→c)} in der XZ-Ebene. */
    private static double cross(double[] a, double[] b, double[] c) {
        return (b[0] - a[0]) * (c[2] - a[2]) - (b[2] - a[2]) * (c[0] - a[0]);
    }

    private static boolean same(double[] a, double[] b) {
        return Math.abs(a[0] - b[0]) < 1e-9 && Math.abs(a[2] - b[2]) < 1e-9;
    }

    private static boolean samePoint(Vec3 a, Vec3 b) {
        return Math.abs(a.x() - b.x()) < 1e-9 && Math.abs(a.z() - b.z()) < 1e-9;
    }

    private static Vec3 toVec(double[] p) {
        return new Vec3(p[0], p[1], p[2]);
    }

    private int edgeTo(int p, int q) {
        for (int k = 0; k < neighbors[p].length; k++) {
            if (neighbors[p][k] == q) {
                return k;
            }
        }
        throw new IllegalStateException("polygons are not adjacent");
    }

    /**
     * Ecke, um den Agentenradius von den angrenzenden Wänden nach innen versetzt (Gehrung: Schnittpunkt der um
     * {@code radius} versetzten Wandgeraden).
     */
    private double[] offsetPoint(int vertex, double radius) {
        List<double[]> walls = wallDirections.get(vertex);
        double[] p = {x(vertex), y(vertex), z(vertex)};
        if (radius <= 0.0 || walls.isEmpty()) {
            return p;
        }
        double[] n1 = walls.get(0);
        double[] n2 = null;
        for (double[] w : walls) {
            if (n1[0] * w[0] + n1[1] * w[1] < 0.9999) {
                n2 = w;
                break;
            }
        }
        if (n2 == null) {
            p[0] += radius * n1[0];
            p[2] += radius * n1[1];
            return p;
        }
        double denom = 1.0 + n1[0] * n2[0] + n1[1] * n2[1];
        if (denom < 1e-6) {
            return p;
        }
        p[0] += radius * (n1[0] + n2[0]) / denom;
        p[2] += radius * (n1[1] + n2[1]) / denom;
        return p;
    }
}
