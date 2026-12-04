package de.swfdtf.graphics;

import de.swfdtf.graphics.ConstrainedDelaunay2D.Triangulation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * 2D-NavMesh aus einer Constrained-Delaunay-Triangulierung mit Funnel-Pfadglättung ({@code #1045}).
 *
 * <p>Die Suche läuft als A* über den Dreiecksgraphen (Kosten über Kantenmittelpunkte) und zieht den Dreieckskorridor
 * anschließend mit dem Simple-Stupid-Funnel-Algorithmus straff. Wegpunkte sind damit ausschließlich Start, Ziel und
 * Polygonecken, an denen der Pfad abknickt; kollineare Zwischenpunkte werden entfernt.</p>
 */
public final class NavMesh2D {

    private static final double EPS = 1e-9;

    private final Triangulation mesh;
    private final int[] neighbors;

    /**
     * Ergebnis einer Pfadsuche.
     *
     * @param found {@code true}, wenn Start und Ziel in der begehbaren Fläche liegen und verbunden sind
     * @param path  Pfad als {@code x0, y0, x1, y1, ...} inklusive Start und Ziel (leer, wenn nicht gefunden)
     */
    public record PathResult(boolean found, double[] path) {
    }

    /**
     * Erzeugt ein NavMesh aus begehbarem Außenpolygon und Hindernis-Löchern.
     *
     * @param outer Außenpolygon als {@code x0, y0, ...}
     * @param holes Hindernispolygone im gleichen Format
     */
    public NavMesh2D(double[] outer, List<double[]> holes) {
        this(ConstrainedDelaunay2D.triangulate(outer, holes));
    }

    /**
     * Erzeugt ein NavMesh aus einer fertigen Triangulierung.
     *
     * @param mesh Triangulierung
     */
    public NavMesh2D(Triangulation mesh) {
        this.mesh = mesh;
        int n = mesh.triangleCount();
        neighbors = new int[n * 3];
        Arrays.fill(neighbors, -1);
        Map<Long, int[]> open = new HashMap<>();
        for (int t = 0; t < n; t++) {
            for (int e = 0; e < 3; e++) {
                long key = key(a(t, e), a(t, (e + 1) % 3));
                int[] other = open.remove(key);
                if (other == null) {
                    open.put(key, new int[] {t, e});
                } else {
                    neighbors[t * 3 + e] = other[0];
                    neighbors[other[0] * 3 + other[1]] = t;
                }
            }
        }
    }

    /**
     * Zugrunde liegende Triangulierung.
     *
     * @return Triangulierung
     */
    public Triangulation triangulation() {
        return mesh;
    }

    private long key(int a, int b) {
        return (long) Math.min(a, b) * mesh.vertexCount() + Math.max(a, b);
    }

    private int a(int t, int e) {
        return mesh.triangles()[t * 3 + e];
    }

    private double vx(int i) {
        return mesh.vertices()[2 * i];
    }

    private double vy(int i) {
        return mesh.vertices()[2 * i + 1];
    }

    /**
     * Findet das Dreieck, das einen Punkt enthält.
     *
     * @param x X
     * @param y Y
     * @return Dreiecksindex oder {@code -1}
     */
    public int findTriangle(double x, double y) {
        for (int t = 0; t < mesh.triangleCount(); t++) {
            int p = a(t, 0);
            int q = a(t, 1);
            int r = a(t, 2);
            if (side(vx(p), vy(p), vx(q), vy(q), x, y) >= -EPS && side(vx(q), vy(q), vx(r), vy(r), x, y) >= -EPS
                    && side(vx(r), vy(r), vx(p), vy(p), x, y) >= -EPS) {
                return t;
            }
        }
        return -1;
    }

    private static double side(double ax, double ay, double bx, double by, double px, double py) {
        return (bx - ax) * (py - ay) - (by - ay) * (px - ax);
    }

    /**
     * Sucht einen straff gezogenen Pfad.
     *
     * @param sx Start-X
     * @param sy Start-Y
     * @param gx Ziel-X
     * @param gy Ziel-Y
     * @return Ergebnis
     */
    public PathResult findPath(double sx, double sy, double gx, double gy) {
        int start = findTriangle(sx, sy);
        int goal = findTriangle(gx, gy);
        if (start < 0 || goal < 0) {
            return new PathResult(false, new double[0]);
        }
        int[] corridor = corridor(start, goal, sx, sy, gx, gy);
        if (corridor == null) {
            return new PathResult(false, new double[0]);
        }
        return new PathResult(true, funnel(corridor, sx, sy, gx, gy));
    }

    private int[] corridor(int start, int goal, double sx, double sy, double gx, double gy) {
        int n = mesh.triangleCount();
        double[] g = new double[n];
        double[] px = new double[n];
        double[] py = new double[n];
        int[] from = new int[n];
        boolean[] closed = new boolean[n];
        Arrays.fill(g, Double.POSITIVE_INFINITY);
        Arrays.fill(from, -1);
        g[start] = 0.0;
        px[start] = sx;
        py[start] = sy;
        PriorityQueue<double[]> open = new PriorityQueue<>((u, w) -> Double.compare(u[0], w[0]));
        open.add(new double[] {Math.hypot(gx - sx, gy - sy), start});
        while (!open.isEmpty()) {
            int cur = (int) open.poll()[1];
            if (closed[cur]) {
                continue;
            }
            closed[cur] = true;
            if (cur == goal) {
                break;
            }
            for (int e = 0; e < 3; e++) {
                int nb = neighbors[cur * 3 + e];
                if (nb < 0 || closed[nb]) {
                    continue;
                }
                int p = a(cur, e);
                int q = a(cur, (e + 1) % 3);
                double mx = (vx(p) + vx(q)) / 2.0;
                double my = (vy(p) + vy(q)) / 2.0;
                double cost = g[cur] + Math.hypot(mx - px[cur], my - py[cur]);
                if (cost < g[nb]) {
                    g[nb] = cost;
                    px[nb] = mx;
                    py[nb] = my;
                    from[nb] = cur;
                    open.add(new double[] {cost + Math.hypot(gx - mx, gy - my), nb});
                }
            }
        }
        if (!closed[goal]) {
            return null;
        }
        List<Integer> rev = new ArrayList<>();
        for (int t = goal; t >= 0; t = from[t]) {
            rev.add(t);
        }
        int[] result = new int[rev.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = rev.get(result.length - 1 - i);
        }
        return result;
    }

    private double[] funnel(int[] corridor, double sx, double sy, double gx, double gy) {
        int portals = corridor.length + 1;
        double[] lx = new double[portals];
        double[] ly = new double[portals];
        double[] rx = new double[portals];
        double[] ry = new double[portals];
        lx[0] = sx;
        ly[0] = sy;
        rx[0] = sx;
        ry[0] = sy;
        for (int i = 0; i + 1 < corridor.length; i++) {
            for (int e = 0; e < 3; e++) {
                if (neighbors[corridor[i] * 3 + e] == corridor[i + 1]) {
                    // Austritt durch die CCW-Kante p->q: links (in Laufrichtung) liegt q, rechts p.
                    int p = a(corridor[i], e);
                    int q = a(corridor[i], (e + 1) % 3);
                    lx[i + 1] = vx(q);
                    ly[i + 1] = vy(q);
                    rx[i + 1] = vx(p);
                    ry[i + 1] = vy(p);
                    break;
                }
            }
        }
        lx[portals - 1] = gx;
        ly[portals - 1] = gy;
        rx[portals - 1] = gx;
        ry[portals - 1] = gy;

        List<double[]> pts = new ArrayList<>();
        double ax = sx;
        double ay = sy;
        double lpx = sx;
        double lpy = sy;
        double rpx = sx;
        double rpy = sy;
        int apexIdx = 0;
        int leftIdx = 0;
        int rightIdx = 0;
        pts.add(new double[] {sx, sy});
        for (int i = 1; i < portals; i++) {
            if (side(ax, ay, rpx, rpy, rx[i], ry[i]) >= 0.0) {
                if (same(ax, ay, rpx, rpy) || side(ax, ay, lpx, lpy, rx[i], ry[i]) < 0.0) {
                    rpx = rx[i];
                    rpy = ry[i];
                    rightIdx = i;
                } else {
                    pts.add(new double[] {lpx, lpy});
                    ax = lpx;
                    ay = lpy;
                    apexIdx = leftIdx;
                    lpx = ax;
                    lpy = ay;
                    rpx = ax;
                    rpy = ay;
                    leftIdx = apexIdx;
                    rightIdx = apexIdx;
                    i = apexIdx;
                    continue;
                }
            }
            if (side(ax, ay, lpx, lpy, lx[i], ly[i]) <= 0.0) {
                if (same(ax, ay, lpx, lpy) || side(ax, ay, rpx, rpy, lx[i], ly[i]) > 0.0) {
                    lpx = lx[i];
                    lpy = ly[i];
                    leftIdx = i;
                } else {
                    pts.add(new double[] {rpx, rpy});
                    ax = rpx;
                    ay = rpy;
                    apexIdx = rightIdx;
                    lpx = ax;
                    lpy = ay;
                    rpx = ax;
                    rpy = ay;
                    leftIdx = apexIdx;
                    rightIdx = apexIdx;
                    i = apexIdx;
                }
            }
        }
        pts.add(new double[] {gx, gy});
        return simplify(pts);
    }

    private static boolean same(double ax, double ay, double bx, double by) {
        return Math.abs(ax - bx) < EPS && Math.abs(ay - by) < EPS;
    }

    /** Entfernt doppelte und (nahezu) kollineare Zwischenpunkte. */
    private static double[] simplify(List<double[]> pts) {
        List<double[]> out = new ArrayList<>();
        for (double[] p : pts) {
            if (!out.isEmpty() && same(out.get(out.size() - 1)[0], out.get(out.size() - 1)[1], p[0], p[1])) {
                continue;
            }
            while (out.size() >= 2) {
                double[] a = out.get(out.size() - 2);
                double[] b = out.get(out.size() - 1);
                double c = side(a[0], a[1], b[0], b[1], p[0], p[1]);
                double scale = Math.hypot(b[0] - a[0], b[1] - a[1]) * Math.hypot(p[0] - b[0], p[1] - b[1]);
                if (Math.abs(c) <= 1e-9 * Math.max(1.0, scale)) {
                    out.remove(out.size() - 1);
                } else {
                    break;
                }
            }
            out.add(p);
        }
        double[] flat = new double[out.size() * 2];
        for (int i = 0; i < out.size(); i++) {
            flat[2 * i] = out.get(i)[0];
            flat[2 * i + 1] = out.get(i)[1];
        }
        return flat;
    }
}
