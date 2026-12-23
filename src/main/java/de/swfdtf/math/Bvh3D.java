package de.swfdtf.math;

/**
 * Bounding-Volume-Hierarchie mit Surface-Area-Heuristic für Strahl-Dreieck-Abfragen ({@code #1699}).
 *
 * <p>Der Aufbau teilt die Dreiecke entlang der längsten Schwerpunktachse in zwölf Bins und wählt die Teilung mit den
 * niedrigsten Kosten {@code A_L·n_L + A_R·n_R}. Die Abfrage liefert den nächsten Treffer; bei exakt gleichem
 * Parameter gewinnt das kleinste Dreiecksindex. Dieselbe Dreiecksroutine wird von {@link #bruteForce} verwendet,
 * dadurch sind Ergebnisse bitgenau identisch.</p>
 */
public final class Bvh3D {

    private static final int BINS = 12;
    private static final int LEAF_MAX = 4;

    private final double[] tris;
    private final int[] order;
    private final double[] nodeMin;
    private final double[] nodeMax;
    private final int[] nodeRight;
    private final int[] nodeStart;
    private final int[] nodeCount;
    private int nodes;

    /**
     * Treffer einer Strahlabfrage.
     *
     * @param t        Parameter entlang des Strahls
     * @param triangle Index des getroffenen Dreiecks
     */
    public record Hit(double t, int triangle) {
    }

    private Bvh3D(double[] tris, int triCount) {
        this.tris = tris;
        this.order = new int[triCount];
        for (int i = 0; i < triCount; i++) {
            order[i] = i;
        }
        int maxNodes = Math.max(1, 2 * triCount);
        this.nodeMin = new double[3 * maxNodes];
        this.nodeMax = new double[3 * maxNodes];
        this.nodeRight = new int[maxNodes];
        this.nodeStart = new int[maxNodes];
        this.nodeCount = new int[maxNodes];
    }

    /**
     * Baut die Hierarchie.
     *
     * @param triangles Eckpunkte, je Dreieck neun Werte {@code x0 y0 z0 x1 y1 z1 x2 y2 z2}
     * @return Hierarchie über alle Dreiecke
     * @throws IllegalArgumentException bei leerer oder nicht durch neun teilbarer Eingabe
     */
    public static Bvh3D build(double[] triangles) {
        if (triangles.length == 0 || triangles.length % 9 != 0) {
            throw new IllegalArgumentException("Dreiecksarray braucht ein Vielfaches von 9 Werten");
        }
        Bvh3D bvh = new Bvh3D(triangles, triangles.length / 9);
        bvh.nodes = 0;
        bvh.buildNode(0, bvh.order.length);
        return bvh;
    }

    /**
     * Nächster Treffer des Strahls.
     *
     * @param origin Strahlursprung
     * @param dir    Strahlrichtung (nicht normiert erlaubt)
     * @return Treffer oder {@code null}, wenn der Strahl keine Fläche trifft
     */
    public Hit raycast(Vec3 origin, Vec3 dir) {
        Hit best = null;
        int[] stack = new int[64];
        int sp = 0;
        stack[sp++] = 0;
        while (sp > 0) {
            int node = stack[--sp];
            double tEnter = slab(node, origin, dir, best == null ? Double.POSITIVE_INFINITY : best.t());
            if (Double.isNaN(tEnter)) {
                continue;
            }
            if (nodeCount[node] > 0) {
                for (int k = 0; k < nodeCount[node]; k++) {
                    int tri = order[nodeStart[node] + k];
                    double t = intersect(tri, origin, dir);
                    if (!Double.isNaN(t) && isBetter(t, tri, best)) {
                        best = new Hit(t, tri);
                    }
                }
            } else {
                stack[sp++] = nodeRight[node];
                stack[sp++] = node + 1;
            }
        }
        return best;
    }

    /**
     * Referenzabfrage ohne Hierarchie: prüft alle Dreiecke mit derselben Routine.
     *
     * @param triangles Eckpunkte wie bei {@link #build}
     * @param origin    Strahlursprung
     * @param dir       Strahlrichtung
     * @return nächster Treffer oder {@code null}
     */
    public static Hit bruteForce(double[] triangles, Vec3 origin, Vec3 dir) {
        Hit best = null;
        int count = triangles.length / 9;
        for (int tri = 0; tri < count; tri++) {
            double t = intersectArray(triangles, tri, origin, dir);
            if (!Double.isNaN(t) && isBetter(t, tri, best)) {
                best = new Hit(t, tri);
            }
        }
        return best;
    }

    /** Ordnung der Treffer: kleinerer Parameter gewinnt, bei Gleichstand das kleinere Dreiecksindex. */
    private static boolean isBetter(double t, int tri, Hit best) {
        return best == null || t < best.t() || (t == best.t() && tri < best.triangle());
    }

    private int buildNode(int start, int end) {
        int node = nodes++;
        double[] lo = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
        double[] hi = {Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
        double[] clo = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
        double[] chi = {Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (int i = start; i < end; i++) {
            int tri = order[i];
            for (int k = 0; k < 3; k++) {
                double a = tris[9 * tri + k];
                double b = tris[9 * tri + 3 + k];
                double c = tris[9 * tri + 6 + k];
                lo[k] = Math.min(lo[k], Math.min(a, Math.min(b, c)));
                hi[k] = Math.max(hi[k], Math.max(a, Math.max(b, c)));
                double centroid = (a + b + c) / 3.0;
                clo[k] = Math.min(clo[k], centroid);
                chi[k] = Math.max(chi[k], centroid);
            }
        }
        for (int k = 0; k < 3; k++) {
            nodeMin[3 * node + k] = lo[k];
            nodeMax[3 * node + k] = hi[k];
        }
        int count = end - start;
        if (count <= LEAF_MAX) {
            makeLeaf(node, start, count);
            return node;
        }
        int axis = 0;
        for (int k = 1; k < 3; k++) {
            if (chi[k] - clo[k] > chi[axis] - clo[axis]) {
                axis = k;
            }
        }
        double extent = chi[axis] - clo[axis];
        if (extent <= 0.0) {
            makeLeaf(node, start, count);
            return node;
        }
        int mid = partitionSah(start, end, axis, clo[axis], extent);
        if (mid <= start || mid >= end) {
            mid = (start + end) >>> 1;
        }
        nodeCount[node] = 0;
        buildNode(start, mid);
        nodeRight[node] = buildNode(mid, end);
        return node;
    }

    private void makeLeaf(int node, int start, int count) {
        nodeStart[node] = start;
        nodeCount[node] = count;
    }

    private int partitionSah(int start, int end, int axis, double clo, double extent) {
        int[] binCount = new int[BINS];
        double[][] binLo = new double[BINS][3];
        double[][] binHi = new double[BINS][3];
        for (int b = 0; b < BINS; b++) {
            for (int k = 0; k < 3; k++) {
                binLo[b][k] = Double.POSITIVE_INFINITY;
                binHi[b][k] = Double.NEGATIVE_INFINITY;
            }
        }
        for (int i = start; i < end; i++) {
            int tri = order[i];
            int b = binOf(tri, axis, clo, extent);
            binCount[b]++;
            for (int k = 0; k < 3; k++) {
                double a = tris[9 * tri + k];
                double bb = tris[9 * tri + 3 + k];
                double c = tris[9 * tri + 6 + k];
                binLo[b][k] = Math.min(binLo[b][k], Math.min(a, Math.min(bb, c)));
                binHi[b][k] = Math.max(binHi[b][k], Math.max(a, Math.max(bb, c)));
            }
        }
        double bestCost = Double.POSITIVE_INFINITY;
        int bestSplit = -1;
        for (int s = 0; s < BINS - 1; s++) {
            double[] l = emptyLo();
            double[] lh = emptyHi();
            double[] r = emptyLo();
            double[] rh = emptyHi();
            int nl = 0;
            int nr = 0;
            for (int b = 0; b < BINS; b++) {
                if (b <= s) {
                    nl += binCount[b];
                    mergeBox(l, lh, binLo[b], binHi[b], binCount[b]);
                } else {
                    nr += binCount[b];
                    mergeBox(r, rh, binLo[b], binHi[b], binCount[b]);
                }
            }
            if (nl == 0 || nr == 0) {
                continue;
            }
            double cost = area(l, lh) * nl + area(r, rh) * nr;
            if (cost < bestCost) {
                bestCost = cost;
                bestSplit = s;
            }
        }
        if (bestSplit < 0) {
            return (start + end) >>> 1;
        }
        int lo = start;
        int hi = end - 1;
        while (lo <= hi) {
            if (binOf(order[lo], axis, clo, extent) <= bestSplit) {
                lo++;
            } else {
                int tmp = order[lo];
                order[lo] = order[hi];
                order[hi] = tmp;
                hi--;
            }
        }
        return lo;
    }

    private int binOf(int tri, int axis, double clo, double extent) {
        double centroid = (tris[9 * tri + axis] + tris[9 * tri + 3 + axis] + tris[9 * tri + 6 + axis]) / 3.0;
        int b = (int) (BINS * (centroid - clo) / extent);
        return Math.max(0, Math.min(BINS - 1, b));
    }

    private static double[] emptyLo() {
        return new double[] {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
    }

    private static double[] emptyHi() {
        return new double[] {Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
    }

    private static void mergeBox(double[] lo, double[] hi, double[] blo, double[] bhi, int count) {
        if (count == 0) {
            return;
        }
        for (int k = 0; k < 3; k++) {
            lo[k] = Math.min(lo[k], blo[k]);
            hi[k] = Math.max(hi[k], bhi[k]);
        }
    }

    private static double area(double[] lo, double[] hi) {
        double dx = hi[0] - lo[0];
        double dy = hi[1] - lo[1];
        double dz = hi[2] - lo[2];
        return 2.0 * (dx * dy + dy * dz + dz * dx);
    }

    /** Slab-Test gegen den Knoten; liefert den Eintrittsparameter oder NaN bei Verfehlen oder Pruning. */
    private double slab(int node, Vec3 o, Vec3 d, double bestT) {
        double tmin = 0.0;
        double tmax = bestT;
        for (int k = 0; k < 3; k++) {
            double inv = 1.0 / component(d, k);
            double t0 = (nodeMin[3 * node + k] - component(o, k)) * inv;
            double t1 = (nodeMax[3 * node + k] - component(o, k)) * inv;
            if (t0 > t1) {
                double tmp = t0;
                t0 = t1;
                t1 = tmp;
            }
            tmin = Math.max(tmin, t0);
            tmax = Math.min(tmax, t1);
            if (tmin > tmax) {
                return Double.NaN;
            }
        }
        return tmin;
    }

    private double intersect(int tri, Vec3 o, Vec3 d) {
        return intersectArray(tris, tri, o, d);
    }

    /** Möller-Trumbore für Dreieck {@code tri}; liefert {@code t > 0} oder NaN. */
    private static double intersectArray(double[] v, int tri, Vec3 o, Vec3 d) {
        int b = 9 * tri;
        double e1x = v[b + 3] - v[b];
        double e1y = v[b + 4] - v[b + 1];
        double e1z = v[b + 5] - v[b + 2];
        double e2x = v[b + 6] - v[b];
        double e2y = v[b + 7] - v[b + 1];
        double e2z = v[b + 8] - v[b + 2];
        Vec3 p = d.cross(new Vec3(e2x, e2y, e2z));
        double det = e1x * p.x() + e1y * p.y() + e1z * p.z();
        if (Math.abs(det) < 1e-14) {
            return Double.NaN;
        }
        double inv = 1.0 / det;
        double sx = o.x() - v[b];
        double sy = o.y() - v[b + 1];
        double sz = o.z() - v[b + 2];
        double u = (sx * p.x() + sy * p.y() + sz * p.z()) * inv;
        if (u < 0.0 || u > 1.0) {
            return Double.NaN;
        }
        Vec3 q = new Vec3(sx, sy, sz).cross(new Vec3(e1x, e1y, e1z));
        double w = (d.x() * q.x() + d.y() * q.y() + d.z() * q.z()) * inv;
        if (w < 0.0 || u + w > 1.0) {
            return Double.NaN;
        }
        double t = (e2x * q.x() + e2y * q.y() + e2z * q.z()) * inv;
        return t > 0.0 ? t : Double.NaN;
    }

    private static double component(Vec3 v, int k) {
        return k == 0 ? v.x() : (k == 1 ? v.y() : v.z());
    }
}
