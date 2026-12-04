package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Constrained-Delaunay-Triangulierung begehbarer Polygone mit Löchern ({@code #1045}).
 *
 * <p>Vorgehen: Löcher werden über sichtbare Brücken mit dem Außenpolygon verbunden, der entstehende Ring wird per
 * Ear-Clipping trianguliert, anschließend werden alle nicht erzwungenen Kanten per Lawson-Flip lokal Delaunay-
 * konform gemacht. Die Polygon- und Lochkanten bleiben als Constraints unverändert Dreieckskanten. Das Ergebnis
 * enthält ausschließlich Dreiecke innerhalb der begehbaren Fläche; Eckpunkte sind ausschließlich die Eingabepunkte.</p>
 *
 * <p>Voraussetzungen: einfache Polygone ohne Überschneidung und ohne drei aufeinanderfolgende kollineare Punkte;
 * Löcher liegen vollständig im Außenpolygon und berühren weder es noch einander.</p>
 */
public final class ConstrainedDelaunay2D {

    private static final double EPS = 1e-9;

    /**
     * Ergebnis der Triangulierung.
     *
     * @param vertices    Punkte als {@code x0, y0, x1, y1, ...} (zuerst Außenpolygon, dann die Löcher der Reihe nach)
     * @param triangles   Dreiecke als Indextripel gegen den Uhrzeigersinn (mathematisch positiv)
     * @param constrained Constraint-Kanten als Schlüssel {@code min * vertexCount + max}
     */
    public record Triangulation(double[] vertices, int[] triangles, Set<Long> constrained) {

        /**
         * Anzahl der Punkte.
         *
         * @return Punktanzahl
         */
        public int vertexCount() {
            return vertices.length / 2;
        }

        /**
         * Anzahl der Dreiecke.
         *
         * @return Dreiecksanzahl
         */
        public int triangleCount() {
            return triangles.length / 3;
        }

        /**
         * Prüft, ob eine Kante erzwungen (Polygon- oder Lochkante) ist.
         *
         * @param a erster Punktindex
         * @param b zweiter Punktindex
         * @return {@code true} bei Constraint-Kante
         */
        public boolean isConstrained(int a, int b) {
            return constrained.contains(edgeKey(a, b, vertexCount()));
        }
    }

    private ConstrainedDelaunay2D() {
    }

    /**
     * Trianguliert eine begehbare Fläche.
     *
     * @param outer Außenpolygon als {@code x0, y0, x1, y1, ...} (beliebige Orientierung)
     * @param holes Löcher im gleichen Format (beliebige Orientierung)
     * @return Triangulierung
     * @throws IllegalArgumentException bei weniger als drei Punkten je Polygon
     * @throws IllegalStateException    bei degenerierter Eingabe, die sich nicht triangulieren lässt
     */
    public static Triangulation triangulate(double[] outer, List<double[]> holes) {
        List<double[]> rings = new ArrayList<>();
        rings.add(orient(outer, true));
        for (double[] h : holes) {
            rings.add(orient(h, false));
        }
        int total = 0;
        for (double[] r : rings) {
            total += r.length / 2;
        }
        double[] v = new double[total * 2];
        List<int[]> ringIdx = new ArrayList<>();
        int off = 0;
        for (double[] r : rings) {
            int n = r.length / 2;
            System.arraycopy(r, 0, v, off * 2, r.length);
            int[] idx = new int[n];
            for (int i = 0; i < n; i++) {
                idx[i] = off + i;
            }
            ringIdx.add(idx);
            off += n;
        }
        Set<Long> constrained = new HashSet<>();
        List<int[]> segments = new ArrayList<>();
        for (int[] idx : ringIdx) {
            for (int i = 0; i < idx.length; i++) {
                int a = idx[i];
                int b = idx[(i + 1) % idx.length];
                constrained.add(edgeKey(a, b, total));
                segments.add(new int[] {a, b});
            }
        }
        List<Integer> ring = bridge(v, ringIdx, segments);
        List<int[]> tris = earClip(v, ring);
        legalize(v, tris, constrained, total);
        int[] flat = new int[tris.size() * 3];
        for (int i = 0; i < tris.size(); i++) {
            System.arraycopy(tris.get(i), 0, flat, i * 3, 3);
        }
        return new Triangulation(v, flat, constrained);
    }

    private static long edgeKey(int a, int b, int n) {
        return (long) Math.min(a, b) * n + Math.max(a, b);
    }

    private static double[] orient(double[] poly, boolean ccw) {
        int n = poly.length / 2;
        if (n < 3) {
            throw new IllegalArgumentException("Polygon braucht mindestens drei Punkte");
        }
        double area = 0.0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            area += poly[2 * i] * poly[2 * j + 1] - poly[2 * j] * poly[2 * i + 1];
        }
        if (area > 0.0 == ccw) {
            return poly.clone();
        }
        double[] r = new double[poly.length];
        for (int i = 0; i < n; i++) {
            r[2 * i] = poly[2 * (n - 1 - i)];
            r[2 * i + 1] = poly[2 * (n - 1 - i) + 1];
        }
        return r;
    }

    private static double cross(double[] v, int a, int b, int c) {
        return (v[2 * b] - v[2 * a]) * (v[2 * c + 1] - v[2 * a + 1])
                - (v[2 * b + 1] - v[2 * a + 1]) * (v[2 * c] - v[2 * a]);
    }

    private static boolean samePos(double[] v, int a, int b) {
        return v[2 * a] == v[2 * b] && v[2 * a + 1] == v[2 * b + 1];
    }

    // ---- Löcher verbinden ----

    private static List<Integer> bridge(double[] v, List<int[]> ringIdx, List<int[]> segments) {
        List<Integer> ring = new ArrayList<>();
        for (int i : ringIdx.get(0)) {
            ring.add(i);
        }
        List<int[]> holes = new ArrayList<>(ringIdx.subList(1, ringIdx.size()));
        holes.sort((p, q) -> Double.compare(maxX(v, q), maxX(v, p)));
        for (int[] hole : holes) {
            int h = hole[0];
            for (int i : hole) {
                if (v[2 * i] > v[2 * h]) {
                    h = i;
                }
            }
            int hPos = 0;
            while (hole[hPos] != h) {
                hPos++;
            }
            final int hv = h;
            List<Integer> cand = new ArrayList<>(new HashSet<>(ring));
            cand.sort((p, q) -> Double.compare(dist2(v, hv, p), dist2(v, hv, q)));
            boolean done = false;
            for (int c : cand) {
                if (!visible(v, segments, ringIdx, hv, c)) {
                    continue;
                }
                int k = occurrence(v, ring, c, hv);
                if (k < 0) {
                    continue;
                }
                List<Integer> next = new ArrayList<>(ring.subList(0, k + 1));
                for (int j = 0; j <= hole.length; j++) {
                    next.add(hole[(hPos + j) % hole.length]);
                }
                next.add(c);
                next.addAll(ring.subList(k + 1, ring.size()));
                ring = next;
                segments.add(new int[] {c, hv});
                done = true;
                break;
            }
            if (!done) {
                throw new IllegalStateException("Loch lässt sich nicht mit dem Außenpolygon verbinden");
            }
        }
        return ring;
    }

    private static double maxX(double[] v, int[] idx) {
        double m = Double.NEGATIVE_INFINITY;
        for (int i : idx) {
            m = Math.max(m, v[2 * i]);
        }
        return m;
    }

    private static double dist2(double[] v, int a, int b) {
        double dx = v[2 * a] - v[2 * b];
        double dy = v[2 * a + 1] - v[2 * b + 1];
        return dx * dx + dy * dy;
    }

    private static boolean visible(double[] v, List<int[]> segments, List<int[]> ringIdx, int h, int c) {
        for (int[] s : segments) {
            if (s[0] == h || s[0] == c || s[1] == h || s[1] == c) {
                continue;
            }
            if (properCross(v, h, c, s[0], s[1])) {
                return false;
            }
        }
        for (int i = 0; i < v.length / 2; i++) {
            if (i != h && i != c && onSegment(v, h, c, i)) {
                return false;
            }
        }
        double mx = (v[2 * h] + v[2 * c]) / 2.0;
        double my = (v[2 * h + 1] + v[2 * c + 1]) / 2.0;
        if (!insideRing(v, ringIdx.get(0), mx, my)) {
            return false;
        }
        for (int i = 1; i < ringIdx.size(); i++) {
            if (insideRing(v, ringIdx.get(i), mx, my)) {
                return false;
            }
        }
        return true;
    }

    private static boolean properCross(double[] v, int a, int b, int c, int d) {
        double d1 = cross(v, a, b, c);
        double d2 = cross(v, a, b, d);
        double d3 = cross(v, c, d, a);
        double d4 = cross(v, c, d, b);
        return d1 * d2 < 0.0 && d3 * d4 < 0.0;
    }

    private static boolean onSegment(double[] v, int a, int b, int p) {
        if (Math.abs(cross(v, a, b, p)) > EPS) {
            return false;
        }
        double dot = (v[2 * p] - v[2 * a]) * (v[2 * b] - v[2 * a])
                + (v[2 * p + 1] - v[2 * a + 1]) * (v[2 * b + 1] - v[2 * a + 1]);
        return dot > 0.0 && dot < dist2(v, a, b);
    }

    private static boolean insideRing(double[] v, int[] idx, double px, double py) {
        boolean in = false;
        for (int i = 0, j = idx.length - 1; i < idx.length; j = i++) {
            double xi = v[2 * idx[i]];
            double yi = v[2 * idx[i] + 1];
            double xj = v[2 * idx[j]];
            double yj = v[2 * idx[j] + 1];
            if (yi > py != yj > py && px < (xj - xi) * (py - yi) / (yj - yi) + xi) {
                in = !in;
            }
        }
        return in;
    }

    /** Position im Ring, an der die Richtung zu {@code h} im Innenwinkel von {@code c} liegt. */
    private static int occurrence(double[] v, List<Integer> ring, int c, int h) {
        int n = ring.size();
        for (int k = 0; k < n; k++) {
            if (ring.get(k) != c) {
                continue;
            }
            int p = ring.get((k + n - 1) % n);
            int q = ring.get((k + 1) % n);
            boolean convex = cross(v, p, c, q) > 0.0;
            boolean in = convex
                    ? cross(v, p, c, h) > 0.0 && cross(v, c, q, h) > 0.0
                    : !(cross(v, q, c, h) >= 0.0 && cross(v, c, p, h) >= 0.0);
            if (in) {
                return k;
            }
        }
        return -1;
    }

    // ---- Ear-Clipping ----

    private static List<int[]> earClip(double[] v, List<Integer> ringIn) {
        List<Integer> ring = new ArrayList<>(ringIn);
        List<int[]> tris = new ArrayList<>();
        while (ring.size() > 3) {
            int n = ring.size();
            int found = -1;
            for (int i = 0; i < n && found < 0; i++) {
                int a = ring.get((i + n - 1) % n);
                int b = ring.get(i);
                int c = ring.get((i + 1) % n);
                if (cross(v, a, b, c) <= EPS || containsOther(v, ring, i, a, b, c)) {
                    continue;
                }
                found = i;
            }
            if (found < 0) {
                throw new IllegalStateException("Polygon degeneriert: kein Ear gefunden");
            }
            tris.add(new int[] {ring.get((found + n - 1) % n), ring.get(found), ring.get((found + 1) % n)});
            ring.remove(found);
        }
        if (cross(v, ring.get(0), ring.get(1), ring.get(2)) > EPS) {
            tris.add(new int[] {ring.get(0), ring.get(1), ring.get(2)});
        }
        return tris;
    }

    private static boolean containsOther(double[] v, List<Integer> ring, int at, int a, int b, int c) {
        int n = ring.size();
        for (int j = 0; j < n; j++) {
            if (j == at || j == (at + n - 1) % n || j == (at + 1) % n) {
                continue;
            }
            int p = ring.get(j);
            if (samePos(v, p, a) || samePos(v, p, b) || samePos(v, p, c)) {
                continue;
            }
            if (cross(v, a, b, p) >= -EPS && cross(v, b, c, p) >= -EPS && cross(v, c, a, p) >= -EPS) {
                return true;
            }
        }
        return false;
    }

    // ---- Delaunay-Flips ----

    private static void legalize(double[] v, List<int[]> tris, Set<Long> constrained, int n) {
        for (int pass = 0; pass < 100_000; pass++) {
            Map<Long, int[]> edges = new HashMap<>();
            for (int t = 0; t < tris.size(); t++) {
                int[] tri = tris.get(t);
                for (int e = 0; e < 3; e++) {
                    long key = edgeKey(tri[e], tri[(e + 1) % 3], n);
                    int[] slot = edges.computeIfAbsent(key, k -> new int[] {-1, -1});
                    slot[slot[0] < 0 ? 0 : 1] = t;
                }
            }
            boolean[] dirty = new boolean[tris.size()];
            boolean flipped = false;
            for (Map.Entry<Long, int[]> en : edges.entrySet()) {
                int[] pair = en.getValue();
                if (pair[1] < 0 || constrained.contains(en.getKey()) || dirty[pair[0]] || dirty[pair[1]]) {
                    continue;
                }
                if (tryFlip(v, tris, pair[0], pair[1])) {
                    dirty[pair[0]] = true;
                    dirty[pair[1]] = true;
                    flipped = true;
                }
            }
            if (!flipped) {
                return;
            }
        }
        throw new IllegalStateException("Delaunay-Flips konvergieren nicht");
    }

    private static boolean tryFlip(double[] v, List<int[]> tris, int t1, int t2) {
        int[] a = tris.get(t1);
        int[] b = tris.get(t2);
        int s0 = -1;
        int s1 = -1;
        int c = -1;
        for (int i = 0; i < 3; i++) {
            if (a[i] == b[0] || a[i] == b[1] || a[i] == b[2]) {
                if (s0 < 0) {
                    s0 = a[i];
                } else {
                    s1 = a[i];
                }
            } else {
                c = a[i];
            }
        }
        int d = -1;
        for (int i = 0; i < 3; i++) {
            if (b[i] != s0 && b[i] != s1) {
                d = b[i];
            }
        }
        if (s1 < 0 || c < 0 || d < 0) {
            return false;
        }
        // Quad muss streng konvex sein: Diagonale c-d trennt s0 und s1 streng.
        if (cross(v, c, d, s0) * cross(v, c, d, s1) >= 0.0) {
            return false;
        }
        int p = s0;
        int q = s1;
        if (cross(v, p, q, c) < 0.0) {
            int tmp = p;
            p = q;
            q = tmp;
        }
        if (inCircle(v, p, q, c, d) <= EPS) {
            return false;
        }
        int[] n1 = {c, p, d};
        int[] n2 = {c, d, q};
        tris.set(t1, orientCcw(v, n1));
        tris.set(t2, orientCcw(v, n2));
        return true;
    }

    private static int[] orientCcw(double[] v, int[] t) {
        if (cross(v, t[0], t[1], t[2]) < 0.0) {
            return new int[] {t[0], t[2], t[1]};
        }
        return t;
    }

    /** Positiv, wenn {@code d} streng im Umkreis des CCW-Dreiecks {@code a, b, c} liegt. */
    private static double inCircle(double[] v, int a, int b, int c, int d) {
        double ax = v[2 * a] - v[2 * d];
        double ay = v[2 * a + 1] - v[2 * d + 1];
        double bx = v[2 * b] - v[2 * d];
        double by = v[2 * b + 1] - v[2 * d + 1];
        double cx = v[2 * c] - v[2 * d];
        double cy = v[2 * c + 1] - v[2 * d + 1];
        return (ax * ax + ay * ay) * (bx * cy - cx * by)
                - (bx * bx + by * by) * (ax * cy - cx * ay)
                + (cx * cx + cy * cy) * (ax * by - bx * ay);
    }
}
