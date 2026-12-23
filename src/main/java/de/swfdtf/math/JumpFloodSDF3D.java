package de.swfdtf.math;

import java.util.Arrays;

/**
 * Vorzeichenbehaftetes 3D-Distanzfeld eines Dreiecksnetzes per Jump-Flooding ({@code #1750}).
 *
 * <p>Jede Gitterzelle speichert das nächstgelegene Dreieck. Startwerte sind Abtastpunkte auf den Dreiecken; danach
 * propagiert die Jump-Flooding-Schleife über Sprungweiten {@code N/2, N/4, …, 1} mit 26 Nachbarn je Zelle. Der
 * Abstand wird für das gefundene Dreieck exakt berechnet (Punkt-Dreieck-Abstand). Das Vorzeichen folgt aus der
 * Parität der Schnitte eines Strahls in +x: ungerade bedeutet innen (negativ).</p>
 *
 * <p>Gitterkoordinaten sind Voxelkoordinaten; die Zellmitte von {@code (i, j, k)} liegt bei
 * {@code (i+½, j+½, k+½)}.</p>
 */
public final class JumpFloodSDF3D {

    private static final double SAMPLE_STEP = 0.1;

    private JumpFloodSDF3D() {
    }

    /**
     * Berechnet das vorzeichenbehaftete Distanzfeld.
     *
     * @param tris Dreiecke in Voxelkoordinaten, je Dreieck neun Werte
     * @param nx   Gitter-Auflösung x
     * @param ny   Gitter-Auflösung y
     * @param nz   Gitter-Auflösung z
     * @return Distanzen in Voxeln, Index {@code (k·ny + j)·nx + i}; negativ innen
     * @throws IllegalArgumentException bei ungültigen Dimensionen oder fehlerhaftem Dreiecksarray
     */
    public static float[] build(double[] tris, int nx, int ny, int nz) {
        if (nx <= 0 || ny <= 0 || nz <= 0 || tris.length == 0 || tris.length % 9 != 0) {
            throw new IllegalArgumentException("ungültige Dimensionen oder Dreiecksarray");
        }
        int cells = nx * ny * nz;
        int[] nearest = new int[cells];
        Arrays.fill(nearest, -1);
        seed(tris, nx, ny, nz, nearest);
        int triCount = tris.length / 9;
        int largest = Math.max(nx, Math.max(ny, nz));
        int[] next = new int[cells];
        for (int step = Integer.highestOneBit(largest); step >= 1; step >>= 1) {
            flood(tris, nx, ny, nz, step, nearest, next);
            int[] swap = nearest;
            nearest = next;
            next = swap;
        }
        // Zusätzlicher Durchlauf mit Sprungweite 1 korrigiert Zellen, in denen die Sprungfolge ein Dreieck übersieht.
        flood(tris, nx, ny, nz, 1, nearest, next);
        nearest = next;
        float[] out = new float[cells];
        for (int k = 0; k < nz; k++) {
            for (int j = 0; j < ny; j++) {
                for (int i = 0; i < nx; i++) {
                    int idx = (k * ny + j) * nx + i;
                    Vec3 c = new Vec3(i + 0.5, j + 0.5, k + 0.5);
                    double dist = nearest[idx] < 0 ? Double.POSITIVE_INFINITY
                            : pointTriangleDistance(c, tris, nearest[idx]);
                    boolean inside = parityInside(c, tris, triCount);
                    out[idx] = (float) (inside ? -dist : dist);
                }
            }
        }
        return out;
    }

    /** Exakter Abstand eines Punktes zu einem Dreieck (Ericson, Real-Time Collision Detection). */
    static double pointTriangleDistance(Vec3 p, double[] tris, int tri) {
        Vec3 a = vertex(tris, tri, 0);
        Vec3 b = vertex(tris, tri, 1);
        Vec3 c = vertex(tris, tri, 2);
        return Math.sqrt(closestOnTriangle(p, a, b, c).sub(p).lengthSquared());
    }

    private static Vec3 closestOnTriangle(Vec3 p, Vec3 a, Vec3 b, Vec3 c) {
        Vec3 ab = b.sub(a);
        Vec3 ac = c.sub(a);
        Vec3 ap = p.sub(a);
        double d1 = ab.dot(ap);
        double d2 = ac.dot(ap);
        if (d1 <= 0 && d2 <= 0) {
            return a;
        }
        Vec3 bp = p.sub(b);
        double d3 = ab.dot(bp);
        double d4 = ac.dot(bp);
        if (d3 >= 0 && d4 <= d3) {
            return b;
        }
        double vc = d1 * d4 - d3 * d2;
        if (vc <= 0 && d1 >= 0 && d3 <= 0) {
            return a.addScaled(ab, d1 / (d1 - d3));
        }
        Vec3 cp = p.sub(c);
        double d5 = ab.dot(cp);
        double d6 = ac.dot(cp);
        if (d6 >= 0 && d5 <= d6) {
            return c;
        }
        double vb = d5 * d2 - d1 * d6;
        if (vb <= 0 && d2 >= 0 && d6 <= 0) {
            return a.addScaled(ac, d2 / (d2 - d6));
        }
        double va = d3 * d6 - d5 * d4;
        if (va <= 0 && (d4 - d3) >= 0 && (d5 - d6) >= 0) {
            Vec3 bc = c.sub(b);
            return b.addScaled(bc, (d4 - d3) / ((d4 - d3) + (d5 - d6)));
        }
        double denom = 1.0 / (va + vb + vc);
        double v = vb * denom;
        double w = vc * denom;
        return a.addScaled(ab, v).addScaled(ac, w);
    }

    private static void seed(double[] tris, int nx, int ny, int nz, int[] nearest) {
        int triCount = tris.length / 9;
        for (int t = 0; t < triCount; t++) {
            Vec3 a = vertex(tris, t, 0);
            Vec3 b = vertex(tris, t, 1);
            Vec3 c = vertex(tris, t, 2);
            double edge = Math.max(a.sub(b).length(), Math.max(b.sub(c).length(), c.sub(a).length()));
            int n = Math.max(1, (int) Math.ceil(edge / SAMPLE_STEP));
            for (int u = 0; u <= n; u++) {
                for (int v = 0; v <= n - u; v++) {
                    double s = (double) u / n;
                    double r = (double) v / n;
                    Vec3 p = a.scale(1.0 - s - r).add(b.scale(s)).add(c.scale(r));
                    int i = (int) Math.floor(p.x());
                    int j = (int) Math.floor(p.y());
                    int k = (int) Math.floor(p.z());
                    if (i < 0 || j < 0 || k < 0 || i >= nx || j >= ny || k >= nz) {
                        continue;
                    }
                    int idx = (k * ny + j) * nx + i;
                    if (nearest[idx] < 0 || closerTo(p, tris, t, nearest[idx])) {
                        nearest[idx] = t;
                    }
                }
            }
        }
    }

    private static void flood(double[] tris, int nx, int ny, int nz, int step, int[] cur, int[] out) {
        for (int k = 0; k < nz; k++) {
            for (int j = 0; j < ny; j++) {
                for (int i = 0; i < nx; i++) {
                    int idx = (k * ny + j) * nx + i;
                    int best = cur[idx];
                    Vec3 c = new Vec3(i + 0.5, j + 0.5, k + 0.5);
                    for (int dz = -step; dz <= step; dz += step) {
                        for (int dy = -step; dy <= step; dy += step) {
                            for (int dx = -step; dx <= step; dx += step) {
                                int qi = i + dx;
                                int qj = j + dy;
                                int qk = k + dz;
                                if (qi < 0 || qj < 0 || qk < 0 || qi >= nx || qj >= ny || qk >= nz) {
                                    continue;
                                }
                                int cand = cur[(qk * ny + qj) * nx + qi];
                                if (cand >= 0 && (best < 0 || pointTriangleDistance(c, tris, cand)
                                        < pointTriangleDistance(c, tris, best))) {
                                    best = cand;
                                }
                            }
                        }
                    }
                    out[idx] = best;
                }
            }
        }
    }

    private static boolean closerTo(Vec3 p, double[] tris, int a, int b) {
        Vec3 pa = closestOnTriangle(p, vertex(tris, a, 0), vertex(tris, a, 1), vertex(tris, a, 2));
        Vec3 pb = closestOnTriangle(p, vertex(tris, b, 0), vertex(tris, b, 1), vertex(tris, b, 2));
        return pa.sub(p).lengthSquared() < pb.sub(p).lengthSquared();
    }

    /** Paritätstest: Strahl in +x von der Zellmitte, Anzahl Schnitte ungerade bedeutet innen. */
    private static boolean parityInside(Vec3 c, double[] tris, int triCount) {
        Vec3 dir = new Vec3(1.0, 0.0, 0.0);
        int crossings = 0;
        for (int t = 0; t < triCount; t++) {
            if (rayHits(c, dir, tris, t)) {
                crossings++;
            }
        }
        return (crossings & 1) == 1;
    }

    private static boolean rayHits(Vec3 o, Vec3 d, double[] tris, int t) {
        Vec3 a = vertex(tris, t, 0);
        Vec3 e1 = vertex(tris, t, 1).sub(a);
        Vec3 e2 = vertex(tris, t, 2).sub(a);
        Vec3 p = d.cross(e2);
        double det = e1.dot(p);
        if (Math.abs(det) < 1e-12) {
            return false;
        }
        double inv = 1.0 / det;
        Vec3 s = o.sub(a);
        double u = s.dot(p) * inv;
        if (u < 0.0 || u > 1.0) {
            return false;
        }
        Vec3 q = s.cross(e1);
        double v = d.dot(q) * inv;
        if (v < 0.0 || u + v > 1.0) {
            return false;
        }
        return e2.dot(q) * inv > 0.0;
    }

    private static Vec3 vertex(double[] tris, int tri, int corner) {
        int b = 9 * tri + 3 * corner;
        return new Vec3(tris[b], tris[b + 1], tris[b + 2]);
    }
}
