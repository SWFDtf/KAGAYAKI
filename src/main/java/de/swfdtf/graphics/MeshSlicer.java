package de.swfdtf.graphics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Schneidet geschlossene 3D-Dreiecksmeshes an Ebenen und schließt die Schnittflächen mit UV-Deckeln
 * ({@code #1723}); Voronoi-Zerlegung entsteht durch wiederholtes Schneiden an Mittelsenkrechten-Ebenen.
 *
 * <p>Eckpunkte werden positionsgleich verschweißt, Schnittpunkte je Kante nur einmal erzeugt. Konvexe und einfach
 * konkave Querschnitte (auch mehrere getrennte Schleifen) sind abgedeckt; Querschnitte mit Löchern (Schleife in
 * Schleife) werden mit {@link UnsupportedOperationException} abgelehnt.</p>
 */
public final class MeshSlicer {

    private static final double EPS = 1e-7;

    /**
     * Mesh mit UVs je Dreiecks-Ecke.
     *
     * @param positions         verschweißte Positionen {@code x,y,z}
     * @param indices           Dreiecks-Indizes (außen gegen den Uhrzeigersinn)
     * @param cornerUvs         {@code u,v} je Index, gleiche Reihenfolge wie {@code indices}
     * @param capFirstTriangle  erstes Deckel-Dreieck des letzten Schnitts
     */
    public record Piece(double[] positions, int[] indices, double[] cornerUvs, int capFirstTriangle) {

        /**
         * Anzahl Dreiecke.
         *
         * @return Anzahl
         */
        public int triangleCount() {
            return indices.length / 3;
        }

        /**
         * Prüft, ob jede gerichtete Kante genau eine Gegenkante hat (geschlossene, orientierte Mannigfaltigkeit).
         *
         * @return {@code true}, wenn wasserdicht
         */
        public boolean isWatertight() {
            Map<Long, Integer> edges = new HashMap<>();
            for (int t = 0; t < indices.length; t += 3) {
                for (int e = 0; e < 3; e++) {
                    edges.merge(key(indices[t + e], indices[t + (e + 1) % 3]), 1, Integer::sum);
                }
            }
            for (Map.Entry<Long, Integer> e : edges.entrySet()) {
                int a = (int) (e.getKey() >> 32);
                int b = e.getKey().intValue();
                if (e.getValue() != 1 || edges.getOrDefault(key(b, a), 0) != 1) {
                    return false;
                }
            }
            return !edges.isEmpty();
        }

        /**
         * Eingeschlossenes Volumen (Divergenzsatz).
         *
         * @return Volumen, positiv bei Außenorientierung
         */
        public double volume() {
            double v = 0;
            for (int t = 0; t < indices.length; t += 3) {
                int a = indices[t] * 3;
                int b = indices[t + 1] * 3;
                int c = indices[t + 2] * 3;
                double[] p = positions;
                v += p[a] * (p[b + 1] * p[c + 2] - p[b + 2] * p[c + 1])
                        - p[a + 1] * (p[b] * p[c + 2] - p[b + 2] * p[c])
                        + p[a + 2] * (p[b] * p[c + 1] - p[b + 1] * p[c]);
            }
            return v / 6;
        }
    }

    /**
     * Ergebnis eines Schnitts; eine leere Seite ist {@code null}.
     *
     * @param positive Teil auf der Normalenseite
     * @param negative Teil auf der Gegenseite
     */
    public record Cut(Piece positive, Piece negative) {
    }

    private MeshSlicer() {
    }

    /**
     * Baut ein verschweißtes Ausgangsmesh.
     *
     * @param positions Positionen {@code x,y,z}
     * @param indices   Dreiecks-Indizes
     * @param uvs       {@code u,v} je Position oder {@code null}
     * @return verschweißtes Mesh
     */
    public static Piece weld(float[] positions, int[] indices, float[] uvs) {
        Map<String, Integer> ids = new HashMap<>();
        List<double[]> points = new ArrayList<>();
        int[] remap = new int[positions.length / 3];
        for (int i = 0; i < remap.length; i++) {
            double[] p = {positions[i * 3], positions[i * 3 + 1], positions[i * 3 + 2]};
            String k = Math.round(p[0] * 1e5) + "," + Math.round(p[1] * 1e5) + "," + Math.round(p[2] * 1e5);
            remap[i] = ids.computeIfAbsent(k, x -> {
                points.add(p);
                return points.size() - 1;
            });
        }
        Builder b = new Builder();
        for (int t = 0; t + 2 < indices.length; t += 3) {
            int[] v = new int[3];
            double[][] uv = new double[3][2];
            for (int c = 0; c < 3; c++) {
                v[c] = remap[indices[t + c]];
                if (uvs != null) {
                    uv[c] = new double[]{uvs[indices[t + c] * 2], uvs[indices[t + c] * 2 + 1]};
                }
            }
            if (v[0] != v[1] && v[1] != v[2] && v[0] != v[2]) {
                b.add(v[0], v[1], v[2], uv[0], uv[1], uv[2]);
            }
        }
        return b.build(points, b.tri.size() / 3);
    }

    /**
     * Schneidet ein geschlossenes Mesh an der Ebene {@code n·x = d}.
     *
     * @param mesh Ausgangsmesh
     * @param nx   Normale X
     * @param ny   Normale Y
     * @param nz   Normale Z
     * @param d    Ebenenabstand
     * @return beide Teile
     */
    public static Cut slice(Piece mesh, double nx, double ny, double nz, double d) {
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (!(len > 0)) {
            throw new IllegalArgumentException("Normale darf nicht null sein");
        }
        double[] n = {nx / len, ny / len, nz / len};
        List<double[]> points = new ArrayList<>();
        double[] p = mesh.positions();
        double[] dist = new double[p.length / 3];
        for (int i = 0; i < dist.length; i++) {
            points.add(new double[]{p[i * 3], p[i * 3 + 1], p[i * 3 + 2]});
            double s = p[i * 3] * n[0] + p[i * 3 + 1] * n[1] + p[i * 3 + 2] * n[2] - d / len;
            dist[i] = Math.abs(s) < EPS ? 0 : s;
        }
        Map<Long, int[]> cuts = new HashMap<>();
        Builder pos = new Builder();
        Builder neg = new Builder();
        int[] ix = mesh.indices();
        for (int t = 0; t < ix.length; t += 3) {
            if (dist[ix[t]] == 0 && dist[ix[t + 1]] == 0 && dist[ix[t + 2]] == 0) {
                // Koplanare Fläche gehört zu der Seite, deren Volumen hinter ihr liegt.
                double[] a = points.get(ix[t]);
                double[] fn = cross(sub(points.get(ix[t + 1]), a), sub(points.get(ix[t + 2]), a));
                (dot(fn, n) > 0 ? neg : pos).add(ix[t], ix[t + 1], ix[t + 2], uv(mesh, t), uv(mesh, t + 1),
                        uv(mesh, t + 2));
                continue;
            }
            clip(mesh, t, dist, points, cuts, pos, 1);
            clip(mesh, t, dist, points, cuts, neg, -1);
        }
        return new Cut(cap(pos, points, n, -1), cap(neg, points, n, 1));
    }

    /**
     * Voronoi-Zerlegung: je Keim die Zelle aus dem Mesh herausschneiden.
     *
     * @param mesh  geschlossenes Mesh
     * @param sites Keime {@code {x,y,z}}
     * @return nichtleere Scherben
     */
    public static List<Piece> shatter(Piece mesh, List<double[]> sites) {
        List<Piece> out = new ArrayList<>();
        for (double[] a : sites) {
            Piece piece = mesh;
            for (double[] b : sites) {
                if (a == b || piece == null) {
                    continue;
                }
                double[] n = sub(b, a);
                double d = n[0] * (a[0] + b[0]) / 2 + n[1] * (a[1] + b[1]) / 2 + n[2] * (a[2] + b[2]) / 2;
                piece = slice(piece, n[0], n[1], n[2], d).negative();
            }
            if (piece != null) {
                out.add(piece);
            }
        }
        return out;
    }

    private static double[] uv(Piece m, int corner) {
        return new double[]{m.cornerUvs()[corner * 2], m.cornerUvs()[corner * 2 + 1]};
    }

    private static void clip(Piece mesh, int t, double[] dist, List<double[]> points, Map<Long, int[]> cuts,
            Builder out, int sign) {
        List<Integer> poly = new ArrayList<>();
        List<double[]> uvs = new ArrayList<>();
        for (int e = 0; e < 3; e++) {
            int a = mesh.indices()[t + e];
            int b = mesh.indices()[t + (e + 1) % 3];
            double sa = dist[a] * sign;
            double sb = dist[b] * sign;
            if (sa >= 0) {
                poly.add(a);
                uvs.add(uv(mesh, t + e));
            }
            if (sa * sb < 0) {
                int id = cuts.computeIfAbsent(key(Math.min(a, b), Math.max(a, b)), k -> {
                    int lo = Math.min(a, b);
                    int hi = Math.max(a, b);
                    double f = dist[lo] / (dist[lo] - dist[hi]);
                    double[] x = points.get(lo);
                    double[] y = points.get(hi);
                    points.add(new double[]{x[0] + (y[0] - x[0]) * f, x[1] + (y[1] - x[1]) * f,
                            x[2] + (y[2] - x[2]) * f});
                    return new int[]{points.size() - 1};
                })[0];
                double f = dist[a] / (dist[a] - dist[b]);
                double[] ua = uv(mesh, t + e);
                double[] ub = uv(mesh, t + (e + 1) % 3);
                poly.add(id);
                uvs.add(new double[]{ua[0] + (ub[0] - ua[0]) * f, ua[1] + (ub[1] - ua[1]) * f});
            }
        }
        for (int i = 1; i + 1 < poly.size(); i++) {
            out.add(poly.get(0), poly.get(i), poly.get(i + 1), uvs.get(0), uvs.get(i), uvs.get(i + 1));
        }
    }

    /** Schließt die offenen Randkanten; {@code outward} ist das Vorzeichen der Deckelnormale relativ zu {@code n}. */
    private static Piece cap(Builder b, List<double[]> points, double[] n, int outward) {
        if (b.tri.isEmpty()) {
            return null;
        }
        Map<Long, Integer> edges = new HashMap<>();
        for (int t = 0; t < b.tri.size(); t += 3) {
            for (int e = 0; e < 3; e++) {
                edges.merge(key(b.tri.get(t + e), b.tri.get(t + (e + 1) % 3)), 1, Integer::sum);
            }
        }
        Map<Integer, Deque<Integer>> next = new HashMap<>();
        for (long k : edges.keySet()) {
            int from = (int) (k >> 32);
            int to = (int) k;
            if (!edges.containsKey(key(to, from))) {
                // Deckel läuft gegen die Randkante.
                next.computeIfAbsent(to, x -> new ArrayDeque<>()).add(from);
            }
        }
        double[] helper = Math.abs(n[0]) < 0.9 ? new double[]{1, 0, 0} : new double[]{0, 1, 0};
        double[] u = unit(cross(helper, n));
        double[] normal = {n[0] * outward, n[1] * outward, n[2] * outward};
        double[] v = cross(normal, u);
        List<List<Integer>> loops = new ArrayList<>();
        for (Integer start : new ArrayList<>(next.keySet())) {
            while (!next.getOrDefault(start, new ArrayDeque<>()).isEmpty()) {
                List<Integer> loop = new ArrayList<>();
                int at = start;
                do {
                    loop.add(at);
                    Deque<Integer> q = next.get(at);
                    if (q == null || q.isEmpty()) {
                        throw new IllegalArgumentException("Mesh ist nicht geschlossen");
                    }
                    at = q.poll();
                } while (at != start);
                loops.add(loop);
            }
        }
        rejectHoles(loops, points, u, v);
        int capStart = b.tri.size() / 3;
        for (List<Integer> loop : loops) {
            earClip(b, loop, points, u, v);
        }
        return b.build(points, capStart);
    }

    private static void rejectHoles(List<List<Integer>> loops, List<double[]> points, double[] u, double[] v) {
        for (List<Integer> loop : loops) {
            double area = 0;
            for (int i = 0; i < loop.size(); i++) {
                double[] a = points.get(loop.get(i));
                double[] c = points.get(loop.get((i + 1) % loop.size()));
                area += dot(a, u) * dot(c, v) - dot(c, u) * dot(a, v);
            }
            if (area < -1e-10) {
                throw new UnsupportedOperationException("Querschnitt mit Loch wird nicht unterstützt");
            }
        }
    }

    private static void earClip(Builder b, List<Integer> loop, List<double[]> points, double[] u, double[] v) {
        List<Integer> rest = new ArrayList<>(loop);
        while (rest.size() >= 3) {
            boolean clipped = false;
            for (int i = 0; i < rest.size(); i++) {
                int a = rest.get((i + rest.size() - 1) % rest.size());
                int m = rest.get(i);
                int c = rest.get((i + 1) % rest.size());
                if (rest.size() > 3 && !isEar(a, m, c, rest, points, u, v)) {
                    continue;
                }
                double[][] uv = new double[3][];
                int[] ids = {a, m, c};
                for (int k = 0; k < 3; k++) {
                    uv[k] = new double[]{dot(points.get(ids[k]), u), dot(points.get(ids[k]), v)};
                }
                b.add(a, m, c, uv[0], uv[1], uv[2]);
                rest.remove(i);
                clipped = true;
                break;
            }
            if (!clipped) {
                throw new IllegalStateException("Deckel nicht triangulierbar");
            }
            if (rest.size() < 3) {
                break;
            }
        }
    }

    private static boolean isEar(int a, int m, int c, List<Integer> rest, List<double[]> points, double[] u,
            double[] v) {
        if (area(points.get(a), points.get(m), points.get(c), u, v) <= 1e-12) {
            return false;
        }
        for (int q : rest) {
            if (q != a && q != m && q != c
                    && area(points.get(a), points.get(m), points.get(q), u, v) >= -1e-12
                    && area(points.get(m), points.get(c), points.get(q), u, v) >= -1e-12
                    && area(points.get(c), points.get(a), points.get(q), u, v) >= -1e-12) {
                return false;
            }
        }
        return true;
    }

    private static double area(double[] a, double[] b, double[] c, double[] u, double[] v) {
        double[] ab = sub(b, a);
        double[] ac = sub(c, a);
        return dot(ab, u) * dot(ac, v) - dot(ac, u) * dot(ab, v);
    }

    private static long key(int a, int b) {
        return (long) a << 32 | (b & 0xffffffffL);
    }

    private static double[] sub(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] unit(double[] a) {
        double l = Math.sqrt(dot(a, a));
        return new double[]{a[0] / l, a[1] / l, a[2] / l};
    }

    private static final class Builder {
        private final List<Integer> tri = new ArrayList<>();
        private final List<double[]> uv = new ArrayList<>();

        void add(int a, int b, int c, double[] ua, double[] ub, double[] uc) {
            tri.add(a);
            tri.add(b);
            tri.add(c);
            uv.add(ua);
            uv.add(ub);
            uv.add(uc);
        }

        Piece build(List<double[]> points, int capFirst) {
            Map<Integer, Integer> used = new HashMap<>();
            List<double[]> kept = new ArrayList<>();
            int[] indices = new int[tri.size()];
            double[] uvs = new double[tri.size() * 2];
            for (int i = 0; i < indices.length; i++) {
                indices[i] = used.computeIfAbsent(tri.get(i), k -> {
                    kept.add(points.get(k));
                    return kept.size() - 1;
                });
                uvs[i * 2] = uv.get(i)[0];
                uvs[i * 2 + 1] = uv.get(i)[1];
            }
            double[] positions = new double[kept.size() * 3];
            for (int i = 0; i < kept.size(); i++) {
                System.arraycopy(kept.get(i), 0, positions, i * 3, 3);
            }
            return new Piece(positions, indices, uvs, capFirst);
        }
    }
}
