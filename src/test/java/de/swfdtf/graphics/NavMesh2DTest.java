package de.swfdtf.graphics;

import de.swfdtf.graphics.ConstrainedDelaunay2D.Triangulation;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #1045}: Constrained Delaunay, Funnel-Pfadglättung um drei konkave Hindernisse. */
class NavMesh2DTest {

    private static final double[] ROOM = {0, 0, 1000, 0, 1000, 600, 0, 600};
    /** L-förmiges (konkaves) Hindernis. */
    private static final double[] OBSTACLE_L = {210, 120, 330, 124, 334, 330, 268, 326, 272, 214, 207, 208};
    /** Auf dem Kopf stehendes U (zwei konkave Ecken). */
    private static final double[] OBSTACLE_U = {470, 180, 640, 185, 645, 400, 580, 396, 575, 265, 535, 262, 530, 402,
        466, 398};
    /** Pfeilspitze (konkave Ecke). */
    private static final double[] OBSTACLE_ARROW = {760, 230, 850, 190, 940, 235, 900, 300, 850, 262, 805, 298};

    private static List<double[]> obstacles() {
        return List.of(OBSTACLE_L, OBSTACLE_U, OBSTACLE_ARROW);
    }

    private static double area(double[] p) {
        double a = 0.0;
        int n = p.length / 2;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            a += p[2 * i] * p[2 * j + 1] - p[2 * j] * p[2 * i + 1];
        }
        return a / 2.0;
    }

    private static double cross(double ax, double ay, double bx, double by, double cx, double cy) {
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
    }

    @Test
    void triangulationIsConstrainedDelaunayAndCoversExactlyTheWalkableArea() {
        Triangulation t = ConstrainedDelaunay2D.triangulate(ROOM, obstacles());
        double[] v = t.vertices();
        double sum = 0.0;
        for (int i = 0; i < t.triangleCount(); i++) {
            int a = t.triangles()[3 * i];
            int b = t.triangles()[3 * i + 1];
            int c = t.triangles()[3 * i + 2];
            double ar = cross(v[2 * a], v[2 * a + 1], v[2 * b], v[2 * b + 1], v[2 * c], v[2 * c + 1]) / 2.0;
            assertTrue(ar > 0.0, "Dreieck " + i + " muss CCW sein");
            sum += ar;
        }
        double expected = area(ROOM);
        for (double[] o : obstacles()) {
            expected -= Math.abs(area(o));
        }
        assertEquals(expected, sum, 1e-6);
        assertEquals(4 + 6 + 8 + 6, t.vertexCount());

        // Constraints als Dreieckskanten vorhanden
        java.util.Set<Long> present = new java.util.HashSet<>();
        for (int i = 0; i < t.triangleCount(); i++) {
            for (int e = 0; e < 3; e++) {
                int a = t.triangles()[3 * i + e];
                int b = t.triangles()[3 * i + (e + 1) % 3];
                present.add((long) Math.min(a, b) * t.vertexCount() + Math.max(a, b));
            }
        }
        assertEquals(24, t.constrained().size());
        assertTrue(present.containsAll(t.constrained()));

        // Delaunay-Eigenschaft aller nicht erzwungenen Kanten (lokal)
        int checked = 0;
        for (int i = 0; i < t.triangleCount(); i++) {
            for (int j = i + 1; j < t.triangleCount(); j++) {
                int[] shared = sharedEdge(t, i, j);
                if (shared == null || t.isConstrained(shared[0], shared[1])) {
                    continue;
                }
                int opp = opposite(t, j, shared);
                int a = t.triangles()[3 * i];
                int b = t.triangles()[3 * i + 1];
                int c = t.triangles()[3 * i + 2];
                assertFalse(inCircle(v, a, b, c, opp) > 1e-6, "Kante nicht Delaunay: Dreiecke " + i + "/" + j);
                checked++;
            }
        }
        assertTrue(checked > 20);
    }

    private static int[] sharedEdge(Triangulation t, int i, int j) {
        int[] common = new int[2];
        int n = 0;
        for (int p = 0; p < 3; p++) {
            for (int q = 0; q < 3; q++) {
                if (t.triangles()[3 * i + p] == t.triangles()[3 * j + q]) {
                    if (n < 2) {
                        common[n] = t.triangles()[3 * i + p];
                    }
                    n++;
                }
            }
        }
        return n == 2 ? common : null;
    }

    private static int opposite(Triangulation t, int tri, int[] edge) {
        for (int p = 0; p < 3; p++) {
            int vtx = t.triangles()[3 * tri + p];
            if (vtx != edge[0] && vtx != edge[1]) {
                return vtx;
            }
        }
        throw new IllegalStateException();
    }

    private static double inCircle(double[] v, int a, int b, int c, int d) {
        double ax = v[2 * a] - v[2 * d];
        double ay = v[2 * a + 1] - v[2 * d + 1];
        double bx = v[2 * b] - v[2 * d];
        double by = v[2 * b + 1] - v[2 * d + 1];
        double cx = v[2 * c] - v[2 * d];
        double cy = v[2 * c + 1] - v[2 * d + 1];
        return (ax * ax + ay * ay) * (bx * cy - cx * by) - (bx * bx + by * by) * (ax * cy - cx * ay)
                + (cx * cx + cy * cy) * (ax * by - bx * ay);
    }

    @Test
    void pathAroundThreeConcaveObstaclesTouchesOnlyConvexCornersWithoutRedundantBends() {
        NavMesh2D mesh = new NavMesh2D(ROOM, obstacles());
        double[][][] queries = {
            {{30, 250}, {970, 420}}, {{30, 150}, {970, 150}}, {{30, 450}, {970, 100}}, {{20, 300}, {980, 300}},
            {{60, 40}, {950, 560}}, {{600, 590}, {300, 20}}};
        for (double[][] q : queries) {
            NavMesh2D.PathResult r = mesh.findPath(q[0][0], q[0][1], q[1][0], q[1][1]);
            assertTrue(r.found());
            double[] p = r.path();
            int n = p.length / 2;
            assertTrue(n >= 2);
            assertEquals(q[0][0], p[0], 0.0);
            assertEquals(q[1][1], p[2 * n - 1], 0.0);
            for (int i = 1; i < n - 1; i++) {
                assertTrue(isConvexObstacleCorner(p[2 * i], p[2 * i + 1]),
                        "Wegpunkt " + i + " (" + p[2 * i] + "," + p[2 * i + 1] + ") ist keine konvexe Hindernisecke");
                double c = cross(p[2 * i - 2], p[2 * i - 1], p[2 * i], p[2 * i + 1], p[2 * i + 2], p[2 * i + 3]);
                assertTrue(Math.abs(c) > 1e-6, "redundanter Knick bei Wegpunkt " + i);
            }
            double best = shortestViaVisibilityGraph(q[0], q[1]);
            double len = length(p);
            assertTrue(len >= best - 1e-6, "kürzer als das globale Optimum ist unmöglich");
            assertTrue(len <= best * 1.25, "Korridor-A* liegt höchstens 25 % über dem Optimum: " + len + " vs " + best);
        }
    }

    @Test
    void pathAroundObstaclesActuallyBendsAtObstacles() {
        NavMesh2D mesh = new NavMesh2D(ROOM, obstacles());
        double[] p = mesh.findPath(20, 300, 980, 300).path();
        assertTrue(p.length / 2 >= 4, "drei Hindernisse in der Linie erzwingen mehrere Knicke");
        // keine Wegsegment-Mitte liegt in einem Hindernis
        for (int i = 0; i + 3 < p.length; i += 2) {
            if (sameObstacleEdge(new double[] {p[i], p[i + 1]}, new double[] {p[i + 2], p[i + 3]})) {
                continue;
            }
            double mx = (p[i] + p[i + 2]) / 2.0;
            double my = (p[i + 1] + p[i + 3]) / 2.0;
            for (double[] o : obstacles()) {
                assertFalse(inside(o, mx, my));
            }
        }
    }

    @Test
    void pointsInsideObstaclesOrOutsideTheRoomAreNotFound() {
        NavMesh2D mesh = new NavMesh2D(ROOM, obstacles());
        assertFalse(mesh.findPath(500, 300, 900, 500).found());
        assertFalse(mesh.findPath(30, 250, 1200, 250).found());
        NavMesh2D.PathResult straight = mesh.findPath(30, 500, 970, 520);
        assertTrue(straight.found());
        assertEquals(4, straight.path().length, "freie Sicht: nur Start und Ziel");
    }

    // ---- Oracle ----

    private static boolean isConvexObstacleCorner(double px, double py) {
        for (double[] o : obstacles()) {
            int n = o.length / 2;
            double sign = Math.signum(area(o));
            for (int i = 0; i < n; i++) {
                if (o[2 * i] == px && o[2 * i + 1] == py) {
                    int a = (i + n - 1) % n;
                    int b = (i + 1) % n;
                    return cross(o[2 * a], o[2 * a + 1], px, py, o[2 * b], o[2 * b + 1]) * sign > 0.0;
                }
            }
        }
        return false;
    }

    private static double length(double[] p) {
        double s = 0.0;
        for (int i = 0; i + 3 < p.length; i += 2) {
            s += Math.hypot(p[i + 2] - p[i], p[i + 3] - p[i + 1]);
        }
        return s;
    }

    private static boolean inside(double[] poly, double px, double py) {
        boolean in = false;
        int n = poly.length / 2;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = poly[2 * i];
            double yi = poly[2 * i + 1];
            double xj = poly[2 * j];
            double yj = poly[2 * j + 1];
            if (yi > py != yj > py && px < (xj - xi) * (py - yi) / (yj - yi) + xi) {
                in = !in;
            }
        }
        return in;
    }

    private static boolean properCross(double[] a, double[] b, double[] c, double[] d) {
        double d1 = cross(a[0], a[1], b[0], b[1], c[0], c[1]);
        double d2 = cross(a[0], a[1], b[0], b[1], d[0], d[1]);
        double d3 = cross(c[0], c[1], d[0], d[1], a[0], a[1]);
        double d4 = cross(c[0], c[1], d[0], d[1], b[0], b[1]);
        return d1 * d2 < 0.0 && d3 * d4 < 0.0;
    }

    private static boolean sameObstacleEdge(double[] a, double[] b) {
        for (double[] o : obstacles()) {
            int n = o.length / 2;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                double[] p = {o[2 * i], o[2 * i + 1]};
                double[] q = {o[2 * j], o[2 * j + 1]};
                if (Arrays.equals(a, p) && Arrays.equals(b, q) || Arrays.equals(a, q) && Arrays.equals(b, p)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean visible(double[] a, double[] b) {
        if (sameObstacleEdge(a, b)) {
            return true;
        }
        for (double[] o : obstacles()) {
            int n = o.length / 2;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                if (properCross(a, b, new double[] {o[2 * i], o[2 * i + 1]}, new double[] {o[2 * j], o[2 * j + 1]})) {
                    return false;
                }
            }
            if (inside(o, (a[0] + b[0]) / 2.0, (a[1] + b[1]) / 2.0)) {
                return false;
            }
        }
        return true;
    }

    private static double shortestViaVisibilityGraph(double[] s, double[] g) {
        List<double[]> nodes = new ArrayList<>();
        nodes.add(s);
        nodes.add(g);
        for (double[] o : obstacles()) {
            for (int i = 0; i < o.length / 2; i++) {
                nodes.add(new double[] {o[2 * i], o[2 * i + 1]});
            }
        }
        double[] dist = new double[nodes.size()];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        dist[0] = 0.0;
        PriorityQueue<double[]> pq = new PriorityQueue<>((x, y) -> Double.compare(x[0], y[0]));
        pq.add(new double[] {0.0, 0});
        while (!pq.isEmpty()) {
            double[] top = pq.poll();
            int u = (int) top[1];
            if (top[0] > dist[u]) {
                continue;
            }
            for (int w = 0; w < nodes.size(); w++) {
                if (w == u || !visible(nodes.get(u), nodes.get(w))) {
                    continue;
                }
                double nd = dist[u] + Math.hypot(nodes.get(w)[0] - nodes.get(u)[0], nodes.get(w)[1] - nodes.get(u)[1]);
                if (nd < dist[w]) {
                    dist[w] = nd;
                    pq.add(new double[] {nd, w});
                }
            }
        }
        return dist[1];
    }
}
