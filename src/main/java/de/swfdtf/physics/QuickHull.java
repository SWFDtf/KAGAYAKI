package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 3D-QuickHull ({@code #3647}): erzeugt aus einer beliebigen Punktwolke die minimale konvexe Hülle als
 * {@link HullMesh} (Half-Edge-Struktur).
 *
 * <p>Ablauf: Start-Tetraeder aus Extrempunkten, danach wird je Fläche mit Außenpunkten der entfernteste Punkt
 * („Auge“) gewählt, die vom Auge sichtbaren Flächen entfernt und der Horizont mit einem Dreiecksfächer
 * geschlossen. Außenpunkte entfernter Flächen werden auf die neuen Flächen verteilt. Abschließend werden
 * benachbarte Dreiecke, deren Ecken alle innerhalb des Epsilons in der Ebene eines Ausgangsdreiecks liegen, zu einem
 * Polygon verschmolzen (Epsilon-Coplanar-Merging); Ecken, die nur auf zwei Flächen liegen (kollinear), entfallen.</p>
 */
public final class QuickHull {

    /** Relatives Standard-Epsilon (bezogen auf die Summe der größten Koordinatenbeträge). */
    public static final double DEFAULT_RELATIVE_EPSILON = 1.0e-9;

    private static final int[] NO_POINTS = new int[0];

    private final double[] p;
    private final int n;
    private final double eps;
    private final List<Face> faces = new ArrayList<>();
    private int stamp;

    private static final class Face {
        final int[] v = new int[3];
        final Face[] adj = new Face[3];
        double nx;
        double ny;
        double nz;
        double off;
        int[] out = NO_POINTS;
        int outCount;
        int far = -1;
        double farDist;
        boolean dead;
        int mark;
        int region = -1;

        void addOutside(int point, double dist) {
            if (outCount == out.length) {
                out = Arrays.copyOf(out, Math.max(8, outCount * 2));
            }
            out[outCount++] = point;
            if (dist > farDist || far < 0) {
                far = point;
                farDist = dist;
            }
        }
    }

    private QuickHull(double[] xyz, int count, double eps) {
        this.p = xyz;
        this.n = count;
        this.eps = eps;
    }

    /**
     * Berechnet die konvexe Hülle mit dem Standard-Epsilon.
     *
     * @param points mindestens vier nicht komplanare Punkte
     * @return Hülle
     * @throws IllegalArgumentException bei weniger als vier Punkten oder entarteter (flacher) Wolke
     */
    public static HullMesh build(List<Vec3> points) {
        double[] xyz = new double[points.size() * 3];
        for (int i = 0; i < points.size(); i++) {
            Vec3 v = points.get(i);
            xyz[3 * i] = v.x();
            xyz[3 * i + 1] = v.y();
            xyz[3 * i + 2] = v.z();
        }
        return build(xyz, points.size(), DEFAULT_RELATIVE_EPSILON);
    }

    /**
     * Berechnet die konvexe Hülle aus einem flachen Koordinatenfeld.
     *
     * @param xyz             Koordinaten {@code x0, y0, z0, x1, ...}
     * @param count           Punktzahl
     * @param relativeEpsilon Epsilon relativ zur Summe der größten Koordinatenbeträge
     * @return Hülle
     * @throws IllegalArgumentException bei weniger als vier Punkten oder entarteter (flacher) Wolke
     */
    public static HullMesh build(double[] xyz, int count, double relativeEpsilon) {
        if (count < 4) {
            throw new IllegalArgumentException("at least four points are required");
        }
        double mx = 0;
        double my = 0;
        double mz = 0;
        for (int i = 0; i < count; i++) {
            mx = Math.max(mx, Math.abs(xyz[3 * i]));
            my = Math.max(my, Math.abs(xyz[3 * i + 1]));
            mz = Math.max(mz, Math.abs(xyz[3 * i + 2]));
        }
        double eps = relativeEpsilon * (mx + my + mz);
        return new QuickHull(xyz, count, eps).run();
    }

    private HullMesh run() {
        int[] simplex = initialSimplex();
        createSimplex(simplex);
        boolean[] used = new boolean[n];
        for (int s : simplex) {
            used[s] = true;
        }
        List<Face> initial = new ArrayList<>(faces);
        for (int i = 0; i < n; i++) {
            if (used[i]) {
                continue;
            }
            for (Face f : initial) {
                double d = f.nx * p[3 * i] + f.ny * p[3 * i + 1] + f.nz * p[3 * i + 2] - f.off;
                if (d > eps) {
                    f.addOutside(i, d);
                    break;
                }
            }
        }
        for (int i = 0; i < faces.size(); i++) {
            Face f = faces.get(i);
            if (!f.dead && f.outCount > 0) {
                addPoint(f);
            }
        }
        return mergeAndBuild();
    }

    // ---------------------------------------------------------------------------------------------------------
    // Start-Tetraeder
    // ---------------------------------------------------------------------------------------------------------

    private int[] initialSimplex() {
        int[] min = new int[3];
        int[] max = new int[3];
        for (int i = 1; i < n; i++) {
            for (int a = 0; a < 3; a++) {
                if (p[3 * i + a] < p[3 * min[a] + a]) {
                    min[a] = i;
                }
                if (p[3 * i + a] > p[3 * max[a] + a]) {
                    max[a] = i;
                }
            }
        }
        int[] extremes = {min[0], max[0], min[1], max[1], min[2], max[2]};
        int i0 = -1;
        int i1 = -1;
        double best = -1;
        for (int x : extremes) {
            for (int y : extremes) {
                double d = dist2(x, y);
                if (d > best) {
                    best = d;
                    i0 = x;
                    i1 = y;
                }
            }
        }
        if (!(best > eps * eps)) {
            throw new IllegalArgumentException("degenerate point cloud (all points coincide)");
        }
        double ex = p[3 * i1] - p[3 * i0];
        double ey = p[3 * i1 + 1] - p[3 * i0 + 1];
        double ez = p[3 * i1 + 2] - p[3 * i0 + 2];
        double el = Math.sqrt(ex * ex + ey * ey + ez * ez);
        ex /= el;
        ey /= el;
        ez /= el;
        int i2 = -1;
        best = -1;
        for (int i = 0; i < n; i++) {
            double dx = p[3 * i] - p[3 * i0];
            double dy = p[3 * i + 1] - p[3 * i0 + 1];
            double dz = p[3 * i + 2] - p[3 * i0 + 2];
            double t = dx * ex + dy * ey + dz * ez;
            double qx = dx - t * ex;
            double qy = dy - t * ey;
            double qz = dz - t * ez;
            double d = qx * qx + qy * qy + qz * qz;
            if (d > best) {
                best = d;
                i2 = i;
            }
        }
        if (!(Math.sqrt(best) > eps)) {
            throw new IllegalArgumentException("degenerate point cloud (all points are collinear)");
        }
        double ax = ex;
        double ay = ey;
        double az = ez;
        double bx = p[3 * i2] - p[3 * i0];
        double by = p[3 * i2 + 1] - p[3 * i0 + 1];
        double bz = p[3 * i2 + 2] - p[3 * i0 + 2];
        double nx = ay * bz - az * by;
        double ny = az * bx - ax * bz;
        double nz = ax * by - ay * bx;
        double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= nl;
        ny /= nl;
        nz /= nl;
        int i3 = -1;
        best = -1;
        for (int i = 0; i < n; i++) {
            double d = Math.abs(nx * (p[3 * i] - p[3 * i0]) + ny * (p[3 * i + 1] - p[3 * i0 + 1])
                    + nz * (p[3 * i + 2] - p[3 * i0 + 2]));
            if (d > best) {
                best = d;
                i3 = i;
            }
        }
        if (!(best > eps)) {
            throw new IllegalArgumentException("degenerate point cloud (all points are coplanar)");
        }
        return new int[] {i0, i1, i2, i3};
    }

    private double dist2(int a, int b) {
        double dx = p[3 * a] - p[3 * b];
        double dy = p[3 * a + 1] - p[3 * b + 1];
        double dz = p[3 * a + 2] - p[3 * b + 2];
        return dx * dx + dy * dy + dz * dz;
    }

    private void createSimplex(int[] s) {
        int v0 = s[0];
        int v1 = s[1];
        int v2 = s[2];
        int v3 = s[3];
        Face probe = newFace(v0, v1, v2);
        if (probe.nx * p[3 * v3] + probe.ny * p[3 * v3 + 1] + probe.nz * p[3 * v3 + 2] - probe.off > 0) {
            int t = v1;
            v1 = v2;
            v2 = t;
        }
        faces.clear();
        newFace(v0, v1, v2);
        newFace(v1, v0, v3);
        newFace(v2, v1, v3);
        newFace(v0, v2, v3);
        Map<Long, Face> byEdge = new HashMap<>();
        for (Face f : faces) {
            for (int i = 0; i < 3; i++) {
                byEdge.put(edgeKey(f.v[i], f.v[(i + 1) % 3]), f);
            }
        }
        for (Face f : faces) {
            for (int i = 0; i < 3; i++) {
                f.adj[i] = byEdge.get(edgeKey(f.v[(i + 1) % 3], f.v[i]));
            }
        }
    }

    private static long edgeKey(int from, int to) {
        return ((long) from << 32) | (to & 0xFFFF_FFFFL);
    }

    private Face newFace(int a, int b, int c) {
        Face f = new Face();
        f.v[0] = a;
        f.v[1] = b;
        f.v[2] = c;
        double ux = p[3 * b] - p[3 * a];
        double uy = p[3 * b + 1] - p[3 * a + 1];
        double uz = p[3 * b + 2] - p[3 * a + 2];
        double wx = p[3 * c] - p[3 * a];
        double wy = p[3 * c + 1] - p[3 * a + 1];
        double wz = p[3 * c + 2] - p[3 * a + 2];
        double nx = uy * wz - uz * wy;
        double ny = uz * wx - ux * wz;
        double nz = ux * wy - uy * wx;
        double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l > 0) {
            nx /= l;
            ny /= l;
            nz /= l;
        }
        f.nx = nx;
        f.ny = ny;
        f.nz = nz;
        f.off = nx * p[3 * a] + ny * p[3 * a + 1] + nz * p[3 * a + 2];
        faces.add(f);
        return f;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Hauptschleife
    // ---------------------------------------------------------------------------------------------------------

    private double dist(Face f, int point) {
        return f.nx * p[3 * point] + f.ny * p[3 * point + 1] + f.nz * p[3 * point + 2] - f.off;
    }

    private void addPoint(Face start) {
        int eye = start.far;
        stamp++;
        List<Face> visible = new ArrayList<>();
        List<Object[]> horizon = new ArrayList<>();
        ArrayDeque<Face> stack = new ArrayDeque<>();
        start.mark = stamp;
        visible.add(start);
        stack.push(start);
        while (!stack.isEmpty()) {
            Face f = stack.pop();
            for (int i = 0; i < 3; i++) {
                Face nb = f.adj[i];
                if (nb.mark == stamp) {
                    continue;
                }
                if (dist(nb, eye) > eps) {
                    nb.mark = stamp;
                    visible.add(nb);
                    stack.push(nb);
                } else {
                    horizon.add(new Object[] {f.v[i], f.v[(i + 1) % 3], nb});
                }
            }
        }
        Map<Integer, Face> byStart = new HashMap<>(horizon.size() * 2);
        List<Face> created = new ArrayList<>(horizon.size());
        for (Object[] h : horizon) {
            int a = (Integer) h[0];
            int b = (Integer) h[1];
            Face nb = (Face) h[2];
            Face nf = newFace(a, b, eye);
            nf.adj[0] = nb;
            for (int k = 0; k < 3; k++) {
                if (nb.v[k] == b && nb.v[(k + 1) % 3] == a) {
                    nb.adj[k] = nf;
                    break;
                }
            }
            byStart.put(a, nf);
            created.add(nf);
        }
        for (Face nf : created) {
            Face afterB = byStart.get(nf.v[1]);
            Face beforeA = null;
            for (Face other : created) {
                if (other.v[1] == nf.v[0]) {
                    beforeA = other;
                    break;
                }
            }
            if (afterB == null || beforeA == null) {
                throw new IllegalStateException("hull horizon is not a closed loop (numerical degeneracy)");
            }
            nf.adj[1] = afterB;
            nf.adj[2] = beforeA;
        }
        for (Face f : visible) {
            f.dead = true;
            for (int i = 0; i < f.outCount; i++) {
                int q = f.out[i];
                if (q == eye) {
                    continue;
                }
                for (Face nf : created) {
                    double d = dist(nf, q);
                    if (d > eps) {
                        nf.addOutside(q, d);
                        break;
                    }
                }
            }
            f.out = NO_POINTS;
            f.outCount = 0;
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Coplanar-Merging und Half-Edge-Aufbau
    // ---------------------------------------------------------------------------------------------------------

    private HullMesh mergeAndBuild() {
        List<Face> alive = new ArrayList<>();
        for (Face f : faces) {
            if (!f.dead) {
                alive.add(f);
            }
        }
        List<int[]> loops = new ArrayList<>();
        List<Vec3> normals = new ArrayList<>();
        List<Double> offsets = new ArrayList<>();
        int regionId = 0;
        for (Face seed : alive) {
            if (seed.region != -1) {
                continue;
            }
            List<Face> region = new ArrayList<>();
            seed.region = regionId;
            region.add(seed);
            for (int k = 0; k < region.size(); k++) {
                Face f = region.get(k);
                for (int i = 0; i < 3; i++) {
                    Face nb = f.adj[i];
                    if (nb.region == -1 && coplanar(seed, nb)) {
                        nb.region = regionId;
                        region.add(nb);
                    }
                }
            }
            int[] loop = region.size() == 1 ? seed.v.clone() : boundaryLoop(region, regionId);
            if (loop == null) {
                // Rand nicht zu einer einfachen Schleife zusammensetzbar: Dreiecke einzeln ausgeben.
                for (Face f : region) {
                    f.region = -2;
                    loops.add(f.v.clone());
                    normals.add(new Vec3(f.nx, f.ny, f.nz));
                    offsets.add(f.off);
                }
            } else {
                loops.add(loop);
                normals.add(new Vec3(seed.nx, seed.ny, seed.nz));
                offsets.add(seed.off);
            }
            regionId++;
        }
        // Ecken, die nur auf genau zwei Flächen liegen, sind kollinear und entfallen.
        int[] degree = new int[n];
        for (int[] loop : loops) {
            for (int v : loop) {
                degree[v]++;
            }
        }
        List<int[]> reduced = new ArrayList<>(loops.size());
        for (int[] loop : loops) {
            int keep = 0;
            for (int v : loop) {
                if (degree[v] != 2) {
                    keep++;
                }
            }
            if (keep == loop.length) {
                reduced.add(loop);
                continue;
            }
            int[] out = new int[keep];
            int k = 0;
            for (int v : loop) {
                if (degree[v] != 2) {
                    out[k++] = v;
                }
            }
            reduced.add(out);
        }
        int[] renumber = new int[n];
        Arrays.fill(renumber, -1);
        List<Vec3> verts = new ArrayList<>();
        int[][] finalLoops = new int[reduced.size()][];
        for (int f = 0; f < reduced.size(); f++) {
            int[] loop = reduced.get(f).clone();
            for (int i = 0; i < loop.length; i++) {
                int v = loop[i];
                if (renumber[v] < 0) {
                    renumber[v] = verts.size();
                    verts.add(new Vec3(p[3 * v], p[3 * v + 1], p[3 * v + 2]));
                }
                loop[i] = renumber[v];
            }
            finalLoops[f] = loop;
        }
        return new HullMesh(verts.toArray(new Vec3[0]), finalLoops, normals.toArray(new Vec3[0]),
                offsets.stream().mapToDouble(Double::doubleValue).toArray());
    }

    private boolean coplanar(Face seed, Face other) {
        for (int i = 0; i < 3; i++) {
            if (Math.abs(dist(seed, other.v[i])) > eps) {
                return false;
            }
        }
        return true;
    }

    /** Setzt die Randkanten einer Region zu einer einfachen Schleife zusammen; {@code null}, wenn nicht möglich. */
    private int[] boundaryLoop(List<Face> region, int regionId) {
        Map<Integer, Integer> successor = new HashMap<>();
        int edges = 0;
        for (Face f : region) {
            for (int i = 0; i < 3; i++) {
                if (f.adj[i].region != regionId) {
                    if (successor.put(f.v[i], f.v[(i + 1) % 3]) != null) {
                        return null;
                    }
                    edges++;
                }
            }
        }
        if (edges < 3) {
            return null;
        }
        int startVertex = successor.keySet().iterator().next();
        int[] loop = new int[edges];
        int v = startVertex;
        for (int i = 0; i < edges; i++) {
            loop[i] = v;
            Integer nextV = successor.get(v);
            if (nextV == null) {
                return null;
            }
            v = nextV;
        }
        return v == startVertex ? loop : null;
    }
}
