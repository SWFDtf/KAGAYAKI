package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Bounding-Volume-Hierarchie über Dreiecke für den {@link PathTracedLightmapBaker} ({@code #4643}): Median-Split an
 * der längsten Achse, Blätter mit höchstens zwei Dreiecken, iterative Traversierung mit Stack. Doppelte Genauigkeit.
 */
public final class LightmapBvh {

    private static final int LEAF_SIZE = 2;
    private static final double EPS = 1e-12;

    private final double[] tris;
    private final int[] order;
    private double[] bounds = new double[6 * 16];
    private int[] left = new int[16];
    private int[] right = new int[16];
    private int[] first = new int[16];
    private int[] count = new int[16];
    private int nodes;

    /**
     * Baut die Hierarchie.
     *
     * @param triangles Dreiecke, je 9 Doubles ({@code v0, v1, v2} mit je x, y, z)
     */
    public LightmapBvh(double[] triangles) {
        if (triangles.length % 9 != 0 || triangles.length == 0) {
            throw new IllegalArgumentException("Dreiecksdaten müssen ein Vielfaches von 9 und nicht leer sein");
        }
        this.tris = triangles.clone();
        int n = triangles.length / 9;
        this.order = new int[n];
        for (int i = 0; i < n; i++) {
            order[i] = i;
        }
        build(0, n);
    }

    private int allocate() {
        if (nodes == left.length) {
            int cap = nodes * 2;
            bounds = Arrays.copyOf(bounds, cap * 6);
            left = Arrays.copyOf(left, cap);
            right = Arrays.copyOf(right, cap);
            first = Arrays.copyOf(first, cap);
            count = Arrays.copyOf(count, cap);
        }
        return nodes++;
    }

    private double centroid(int tri, int axis) {
        int b = tri * 9;
        return (tris[b + axis] + tris[b + 3 + axis] + tris[b + 6 + axis]) / 3.0;
    }

    private int build(int begin, int end) {
        int node = allocate();
        double[] b = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE,
            -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (int i = begin; i < end; i++) {
            int t = order[i] * 9;
            for (int v = 0; v < 3; v++) {
                for (int a = 0; a < 3; a++) {
                    double c = tris[t + v * 3 + a];
                    b[a] = Math.min(b[a], c);
                    b[a + 3] = Math.max(b[a + 3], c);
                }
            }
        }
        System.arraycopy(b, 0, bounds, node * 6, 6);
        if (end - begin <= LEAF_SIZE) {
            first[node] = begin;
            count[node] = end - begin;
            left[node] = -1;
            right[node] = -1;
            return node;
        }
        int axis = 0;
        for (int a = 1; a < 3; a++) {
            if (b[a + 3] - b[a] > b[axis + 3] - b[axis]) {
                axis = a;
            }
        }
        final int ax = axis;
        Integer[] boxed = new Integer[end - begin];
        for (int i = 0; i < boxed.length; i++) {
            boxed[i] = order[begin + i];
        }
        Arrays.sort(boxed, (p, q) -> Double.compare(centroid(p, ax), centroid(q, ax)));
        for (int i = 0; i < boxed.length; i++) {
            order[begin + i] = boxed[i];
        }
        int mid = (begin + end) >>> 1;
        count[node] = 0;
        int l = build(begin, mid);
        int r = build(mid, end);
        left[node] = l;
        right[node] = r;
        return node;
    }

    /**
     * Liefert die Zahl der Dreiecke.
     *
     * @return Anzahl
     */
    public int triangleCount() {
        return tris.length / 9;
    }

    /**
     * Liefert die Zahl der Knoten.
     *
     * @return Anzahl
     */
    public int nodeCount() {
        return nodes;
    }

    private double hitTriangle(int tri, double ox, double oy, double oz, double dx, double dy, double dz) {
        int b = tri * 9;
        double e1x = tris[b + 3] - tris[b];
        double e1y = tris[b + 4] - tris[b + 1];
        double e1z = tris[b + 5] - tris[b + 2];
        double e2x = tris[b + 6] - tris[b];
        double e2y = tris[b + 7] - tris[b + 1];
        double e2z = tris[b + 8] - tris[b + 2];
        double px = dy * e2z - dz * e2y;
        double py = dz * e2x - dx * e2z;
        double pz = dx * e2y - dy * e2x;
        double det = e1x * px + e1y * py + e1z * pz;
        if (Math.abs(det) < EPS) {
            return Double.NaN;
        }
        double inv = 1.0 / det;
        double tx = ox - tris[b];
        double ty = oy - tris[b + 1];
        double tz = oz - tris[b + 2];
        double u = (tx * px + ty * py + tz * pz) * inv;
        if (u < 0 || u > 1) {
            return Double.NaN;
        }
        double qx = ty * e1z - tz * e1y;
        double qy = tz * e1x - tx * e1z;
        double qz = tx * e1y - ty * e1x;
        double v = (dx * qx + dy * qy + dz * qz) * inv;
        if (v < 0 || u + v > 1) {
            return Double.NaN;
        }
        return (e2x * qx + e2y * qy + e2z * qz) * inv;
    }

    private boolean hitBox(int node, double ox, double oy, double oz, double ix, double iy, double iz, double tMax) {
        int o = node * 6;
        double t0 = 0;
        double t1 = tMax;
        double a = (bounds[o] - ox) * ix;
        double c = (bounds[o + 3] - ox) * ix;
        t0 = Math.max(t0, Math.min(a, c));
        t1 = Math.min(t1, Math.max(a, c));
        a = (bounds[o + 1] - oy) * iy;
        c = (bounds[o + 4] - oy) * iy;
        t0 = Math.max(t0, Math.min(a, c));
        t1 = Math.min(t1, Math.max(a, c));
        a = (bounds[o + 2] - oz) * iz;
        c = (bounds[o + 5] - oz) * iz;
        t0 = Math.max(t0, Math.min(a, c));
        t1 = Math.min(t1, Math.max(a, c));
        return t0 <= t1;
    }

    /**
     * Sucht das nächste Dreieck entlang eines Strahls.
     *
     * @param ox Ursprung x
     * @param oy Ursprung y
     * @param oz Ursprung z
     * @param dx Richtung x (normalisiert)
     * @param dy Richtung y
     * @param dz Richtung z
     * @param tMax maximale Strahllänge
     * @param outT {@code outT[0]} erhält die Trefferdistanz
     * @return Dreiecksindex oder -1
     */
    public int closestHit(double ox, double oy, double oz, double dx, double dy, double dz, double tMax,
                          double[] outT) {
        return traverse(ox, oy, oz, dx, dy, dz, tMax, outT, false);
    }

    /**
     * Prüft, ob entlang des Strahls irgendein Dreieck liegt.
     *
     * @param ox Ursprung x
     * @param oy Ursprung y
     * @param oz Ursprung z
     * @param dx Richtung x
     * @param dy Richtung y
     * @param dz Richtung z
     * @param tMax maximale Strahllänge
     * @return {@code true} bei Verdeckung
     */
    public boolean occluded(double ox, double oy, double oz, double dx, double dy, double dz, double tMax) {
        return traverse(ox, oy, oz, dx, dy, dz, tMax, null, true) >= 0;
    }

    private int traverse(double ox, double oy, double oz, double dx, double dy, double dz, double tMaxIn,
                         double[] outT, boolean anyHit) {
        double ix = dx == 0 ? 1e300 : 1.0 / dx;
        double iy = dy == 0 ? 1e300 : 1.0 / dy;
        double iz = dz == 0 ? 1e300 : 1.0 / dz;
        double tMax = tMaxIn;
        int best = -1;
        int[] stack = new int[64];
        int sp = 0;
        stack[sp++] = 0;
        while (sp > 0) {
            int node = stack[--sp];
            if (!hitBox(node, ox, oy, oz, ix, iy, iz, tMax)) {
                continue;
            }
            if (left[node] < 0) {
                for (int i = first[node]; i < first[node] + count[node]; i++) {
                    int tri = order[i];
                    double t = hitTriangle(tri, ox, oy, oz, dx, dy, dz);
                    if (t > 1e-9 && t < tMax) {
                        tMax = t;
                        best = tri;
                        if (anyHit) {
                            return best;
                        }
                    }
                }
            } else {
                stack[sp++] = right[node];
                stack[sp++] = left[node];
            }
        }
        if (best >= 0 && outT != null) {
            outT[0] = tMax;
        }
        return best;
    }

    /**
     * Referenz ohne Hierarchie (alle Dreiecke) zur Prüfung der Traversierung.
     *
     * @param ox Ursprung x
     * @param oy Ursprung y
     * @param oz Ursprung z
     * @param dx Richtung x
     * @param dy Richtung y
     * @param dz Richtung z
     * @param tMax maximale Strahllänge
     * @param outT {@code outT[0]} erhält die Trefferdistanz
     * @return Dreiecksindex oder -1
     */
    public int closestHitBruteForce(double ox, double oy, double oz, double dx, double dy, double dz, double tMax,
                                    double[] outT) {
        int best = -1;
        double limit = tMax;
        for (int tri = 0; tri < triangleCount(); tri++) {
            double t = hitTriangle(tri, ox, oy, oz, dx, dy, dz);
            if (t > 1e-9 && t < limit) {
                limit = t;
                best = tri;
            }
        }
        if (best >= 0) {
            outT[0] = limit;
        }
        return best;
    }
}
