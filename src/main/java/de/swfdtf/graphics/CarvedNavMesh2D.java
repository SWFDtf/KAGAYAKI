package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * NavMesh mit Obstacle-Carving zur Laufzeit ({@code #1086}).
 *
 * <p>Die Grundfläche wird einmal wie bei {@link NavMesh2D} trianguliert. Ein konvexes Hindernis (Tor, Kiste,
 * eingestürzte Brücke) wird nur aus den berührten Dreiecken ausgestanzt; diese zerfallen dabei in konvexe Teilstücke.
 * Alle übrigen Dreiecke bleiben unverändert. Nachbarschaften (überlappende kollineare Kanten) werden erst bei der
 * Pfadsuche bestimmt, neue Anfragen sehen eine Änderung daher sofort.</p>
 */
public final class CarvedNavMesh2D {

    private static final double EPS = 1.0e-7;

    private final List<double[]> base = new ArrayList<>();
    private final List<List<double[]>> pieces = new ArrayList<>();
    private final List<List<Integer>> neighbors = new ArrayList<>();
    private final Map<Integer, double[]> obstacles = new LinkedHashMap<>();
    private int nextId = 1;

    /**
     * Erzeugt das Mesh.
     *
     * @param outer Außenpolygon als {@code x0, y0, ...}
     * @param holes feste Hindernisse im gleichen Format
     */
    public CarvedNavMesh2D(double[] outer, List<double[]> holes) {
        ConstrainedDelaunay2D.Triangulation mesh = ConstrainedDelaunay2D.triangulate(outer, holes);
        double[] v = mesh.vertices();
        int[] t = mesh.triangles();
        for (int i = 0; i < mesh.triangleCount(); i++) {
            double[] tri = new double[6];
            for (int e = 0; e < 3; e++) {
                tri[2 * e] = v[2 * t[3 * i + e]];
                tri[2 * e + 1] = v[2 * t[3 * i + e] + 1];
            }
            base.add(tri);
            pieces.add(List.of(tri));
            neighbors.add(new ArrayList<>());
        }
        for (int i = 0; i < base.size(); i++) {
            for (int j = i + 1; j < base.size(); j++) {
                if (portal(base.get(i), base.get(j)) != null) {
                    neighbors.get(i).add(j);
                    neighbors.get(j).add(i);
                }
            }
        }
    }

    /**
     * Stanzt ein konvexes Hindernis ein.
     *
     * @param polygon konvexes Polygon als {@code x0, y0, ...} in beliebiger Umlaufrichtung
     * @return Kennung zum Entfernen
     */
    public int addObstacle(double[] polygon) {
        double[] ccw = polygon.clone();
        if (area(ccw) < 0.0) {
            for (int i = 0; i < ccw.length; i += 2) {
                ccw[i] = polygon[ccw.length - 2 - i];
                ccw[i + 1] = polygon[ccw.length - 1 - i];
            }
        }
        int id = nextId++;
        obstacles.put(id, ccw);
        recarve(ccw);
        return id;
    }

    /**
     * Entfernt ein Hindernis und stellt die betroffenen Dreiecke wieder her.
     *
     * @param id Kennung aus {@link #addObstacle}
     * @return {@code true}, wenn das Hindernis existierte
     */
    public boolean removeObstacle(int id) {
        double[] removed = obstacles.remove(id);
        if (removed != null) {
            recarve(removed);
        }
        return removed != null;
    }

    /**
     * Anzahl begehbarer Teilpolygone.
     *
     * @return Anzahl
     */
    public int polygonCount() {
        return pieces.stream().mapToInt(List::size).sum();
    }

    private void recarve(double[] changed) {
        double[] box = bounds(changed);
        for (int t = 0; t < base.size(); t++) {
            if (!intersects(box, bounds(base.get(t)))) {
                continue;
            }
            List<double[]> current = new ArrayList<>(List.of(base.get(t)));
            for (double[] obstacle : obstacles.values()) {
                List<double[]> next = new ArrayList<>();
                for (double[] piece : current) {
                    subtract(piece, obstacle, next);
                }
                current = next;
            }
            pieces.set(t, current);
        }
    }

    private static void subtract(double[] piece, double[] obstacle, List<double[]> out) {
        int n = obstacle.length / 2;
        double[] overlap = piece;
        for (int i = 0; i < n && overlap.length >= 6; i++) {
            overlap = clip(overlap, obstacle, i, true);
        }
        if (overlap.length < 6 || Math.abs(area(overlap)) <= EPS) {
            out.add(piece);
            return;
        }
        double[] rest = piece;
        for (int i = 0; i < n && rest.length >= 6; i++) {
            double[] outside = clip(rest, obstacle, i, false);
            if (outside.length >= 6 && Math.abs(area(outside)) > EPS) {
                out.add(outside);
            }
            rest = clip(rest, obstacle, i, true);
        }
    }

    /** Schneidet ein konvexes Polygon an der Geraden der Hinderniskante {@code edge}. */
    private static double[] clip(double[] poly, double[] obstacle, int edge, boolean inside) {
        int m = obstacle.length / 2;
        double ax = obstacle[2 * edge];
        double ay = obstacle[2 * edge + 1];
        double ex = obstacle[2 * ((edge + 1) % m)] - ax;
        double ey = obstacle[2 * ((edge + 1) % m) + 1] - ay;
        double sign = inside ? 1.0 : -1.0;
        int n = poly.length / 2;
        double[] result = new double[4 * n];
        int size = 0;
        for (int i = 0; i < n; i++) {
            double px = poly[2 * i];
            double py = poly[2 * i + 1];
            double qx = poly[2 * ((i + 1) % n)];
            double qy = poly[2 * ((i + 1) % n) + 1];
            double dp = sign * (ex * (py - ay) - ey * (px - ax));
            double dq = sign * (ex * (qy - ay) - ey * (qx - ax));
            if (dp >= 0.0) {
                result[size++] = px;
                result[size++] = py;
            }
            if (dp > 0.0 && dq < 0.0 || dp < 0.0 && dq > 0.0) {
                double f = dp / (dp - dq);
                result[size++] = px + f * (qx - px);
                result[size++] = py + f * (qy - py);
            }
        }
        return Arrays.copyOf(result, size);
    }

    private static double area(double[] p) {
        double sum = 0.0;
        for (int i = 0, n = p.length; i < n; i += 2) {
            sum += p[i] * p[(i + 3) % n] - p[(i + 2) % n] * p[i + 1];
        }
        return sum / 2.0;
    }

    private static double[] bounds(double[] p) {
        double[] b = {p[0], p[1], p[0], p[1]};
        for (int i = 2; i < p.length; i += 2) {
            b[0] = Math.min(b[0], p[i]);
            b[1] = Math.min(b[1], p[i + 1]);
            b[2] = Math.max(b[2], p[i]);
            b[3] = Math.max(b[3], p[i + 1]);
        }
        return b;
    }

    private static boolean intersects(double[] a, double[] b) {
        return a[0] <= b[2] && b[0] <= a[2] && a[1] <= b[3] && b[1] <= a[3];
    }

    /** Mittelpunkt der gemeinsamen Kantenstrecke zweier Polygone oder {@code null}. */
    private static double[] portal(double[] a, double[] b) {
        for (int i = 0; i < a.length; i += 2) {
            double ax = a[i];
            double ay = a[i + 1];
            double ex = a[(i + 2) % a.length] - ax;
            double ey = a[(i + 3) % a.length] - ay;
            double len = Math.hypot(ex, ey);
            if (len <= EPS) {
                continue;
            }
            for (int j = 0; j < b.length; j += 2) {
                double px = b[j] - ax;
                double py = b[j + 1] - ay;
                double qx = b[(j + 2) % b.length] - ax;
                double qy = b[(j + 3) % b.length] - ay;
                if (Math.abs(ex * py - ey * px) / len > EPS || Math.abs(ex * qy - ey * qx) / len > EPS) {
                    continue;
                }
                double t0 = (px * ex + py * ey) / (len * len);
                double t1 = (qx * ex + qy * ey) / (len * len);
                double from = Math.max(0.0, Math.min(t0, t1));
                double to = Math.min(1.0, Math.max(t0, t1));
                if ((to - from) * len > 1.0e-5) {
                    double mid = (from + to) / 2.0;
                    return new double[] {ax + mid * ex, ay + mid * ey};
                }
            }
        }
        return null;
    }

    private static boolean contains(double[] p, double x, double y) {
        for (int i = 0; i < p.length; i += 2) {
            double ex = p[(i + 2) % p.length] - p[i];
            double ey = p[(i + 3) % p.length] - p[i + 1];
            if (ex * (y - p[i + 1]) - ey * (x - p[i]) < -EPS) {
                return false;
            }
        }
        return true;
    }

    private record Node(int triangle, int piece) {
    }

    private record Step(double priority, double cost, Node node, double x, double y, Step previous) {
    }

    private Node locate(double x, double y) {
        for (int t = 0; t < pieces.size(); t++) {
            for (int p = 0; p < pieces.get(t).size(); p++) {
                if (contains(pieces.get(t).get(p), x, y)) {
                    return new Node(t, p);
                }
            }
        }
        return null;
    }

    /**
     * Sucht einen Pfad über die Kantenmitten der Teilpolygone.
     *
     * @param sx Start-X
     * @param sy Start-Y
     * @param gx Ziel-X
     * @param gy Ziel-Y
     * @return Ergebnis
     */
    public NavMesh2D.PathResult findPath(double sx, double sy, double gx, double gy) {
        Node start = locate(sx, sy);
        Node goal = locate(gx, gy);
        if (start == null || goal == null) {
            return new NavMesh2D.PathResult(false, new double[0]);
        }
        PriorityQueue<Step> open = new PriorityQueue<>((a, b) -> Double.compare(a.priority(), b.priority()));
        Map<Node, Boolean> closed = new HashMap<>();
        open.add(new Step(0.0, 0.0, start, sx, sy, null));
        while (!open.isEmpty()) {
            Step step = open.poll();
            if (closed.putIfAbsent(step.node(), Boolean.TRUE) != null) {
                continue;
            }
            if (step.node().equals(goal)) {
                return new NavMesh2D.PathResult(true, unwind(step, gx, gy));
            }
            expand(step, step.node().triangle(), gx, gy, closed, open);
            for (int t : neighbors.get(step.node().triangle())) {
                expand(step, t, gx, gy, closed, open);
            }
        }
        return new NavMesh2D.PathResult(false, new double[0]);
    }

    private void expand(Step step, int triangle, double gx, double gy, Map<Node, Boolean> closed,
                        PriorityQueue<Step> open) {
        double[] own = pieces.get(step.node().triangle()).get(step.node().piece());
        for (int p = 0; p < pieces.get(triangle).size(); p++) {
            Node next = new Node(triangle, p);
            if (closed.containsKey(next)) {
                continue;
            }
            double[] mid = portal(own, pieces.get(triangle).get(p));
            if (mid != null) {
                double cost = step.cost() + Math.hypot(mid[0] - step.x(), mid[1] - step.y());
                double h = Math.hypot(gx - mid[0], gy - mid[1]);
                open.add(new Step(cost + h, cost, next, mid[0], mid[1], step));
            }
        }
    }

    private static double[] unwind(Step last, double gx, double gy) {
        int n = 1;
        for (Step s = last; s != null; s = s.previous()) {
            n++;
        }
        double[] path = new double[2 * n];
        path[2 * n - 2] = gx;
        path[2 * n - 1] = gy;
        int i = 2 * n - 3;
        for (Step s = last; s != null; s = s.previous()) {
            path[i--] = s.y();
            path[i--] = s.x();
        }
        return path;
    }
}
