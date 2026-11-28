package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * GJK- und EPA-Narrowphase für beliebige konvexe Stützfunktionen ({@code #3624}).
 *
 * <p>Ablauf: Der Gilbert-Johnson-Keerthi-Algorithmus nähert den zum Ursprung nächstgelegenen Punkt der
 * Minkowski-Differenz {@code A − B} über einen Simplex (Punkt, Kante, Dreieck, Tetraeder) mit Voronoi-Regionen und
 * baryzentrischen Koordinaten an. Enthält die Differenz den Ursprung, wird der Simplex bei Bedarf zu einem
 * Tetraeder aufgeblasen (degenerierte Berührungen) und der Expanding-Polytope-Algorithmus erweitert das Polytop bis
 * zur exakten nächstgelegenen Randfläche. Deren Normale, Abstand und die baryzentrisch rekonstruierten Stützpunkte
 * liefern Kontaktnormale, Eindringtiefe und Welt-Kontaktpunkte. Rechnet vollständig in {@code double}.</p>
 */
public final class GjkEpa {

    private static final int GJK_MAX_ITERATIONS = 128;
    private static final int EPA_MAX_ITERATIONS = 256;
    private static final double GJK_REL_TOLERANCE = 1.0e-13;
    private static final double EPA_TOLERANCE = 1.0e-11;
    private static final double DEGENERATE_EPS = 1.0e-12;

    private GjkEpa() {
    }

    /**
     * Berechnet Abstand bzw. Durchdringung zweier konvexer Formen.
     *
     * @param a Stützfunktion der Form A (Weltraum)
     * @param b Stützfunktion der Form B (Weltraum)
     * @return Kontaktergebnis
     */
    public static ContactInfo collide(SupportFunction a, SupportFunction b) {
        Simplex s = new Simplex();
        Vec3 dir0 = Vec3.UNIT_X;
        s.push(a.support(dir0), b.support(dir0.negate()));
        Vec3 v = s.w[0];
        double maxWsq = v.lengthSquared();
        boolean intersecting = false;
        for (int iter = 0; iter < GJK_MAX_ITERATIONS; iter++) {
            double vv = v.lengthSquared();
            if (vv <= DEGENERATE_EPS * DEGENERATE_EPS * Math.max(1.0, maxWsq)) {
                intersecting = true;
                break;
            }
            Vec3 pa = a.support(v.negate());
            Vec3 pb = b.support(v);
            Vec3 w = pa.sub(pb);
            if (vv - v.dot(w) <= GJK_REL_TOLERANCE * vv || s.contains(w)) {
                break;
            }
            maxWsq = Math.max(maxWsq, w.lengthSquared());
            s.push(pa, pb);
            Vec3 next = s.solve();
            if (s.n == 4) {
                intersecting = true;
                break;
            }
            if (next.lengthSquared() >= vv) {
                // Kein Fortschritt mehr (numerisches Plateau): letzten Simplex beibehalten.
                break;
            }
            v = next;
        }
        if (!intersecting) {
            Vec3 pointA = s.pointA();
            Vec3 pointB = s.pointB();
            Vec3 diff = pointB.sub(pointA);
            double dist = diff.length();
            return new ContactInfo(false, dist, diff.scale(1.0 / dist), pointA, pointB);
        }
        return epa(a, b, s);
    }

    // ------------------------------------------------------------------ EPA

    private static ContactInfo epa(SupportFunction sa, SupportFunction sb, Simplex s) {
        List<Vec3> w = new ArrayList<>();
        List<Vec3> pa = new ArrayList<>();
        List<Vec3> pb = new ArrayList<>();
        for (int i = 0; i < s.n; i++) {
            w.add(s.w[i]);
            pa.add(s.a[i]);
            pb.add(s.b[i]);
        }
        if (!blowUp(sa, sb, w, pa, pb)) {
            // Rein flächige Berührung ohne Volumen: Tiefe 0.
            Vec3 pointA = pa.get(0);
            Vec3 n = w.size() >= 3 ? w.get(1).sub(w.get(0)).cross(w.get(2).sub(w.get(0))).normalize()
                    : w.size() == 2 ? w.get(1).sub(w.get(0)).anyPerpendicular() : Vec3.UNIT_Y;
            return new ContactInfo(true, 0.0, n, pointA, pointA);
        }
        // Orientierung: Fläche (0,1,2) muss vom vierten Punkt wegzeigen.
        Vec3 n012 = w.get(1).sub(w.get(0)).cross(w.get(2).sub(w.get(0)));
        if (n012.dot(w.get(3).sub(w.get(0))) > 0) {
            swap(w, 1, 2);
            swap(pa, 1, 2);
            swap(pb, 1, 2);
        }
        List<Face> faces = new ArrayList<>();
        faces.add(Face.of(w, 0, 1, 2));
        faces.add(Face.of(w, 0, 3, 1));
        faces.add(Face.of(w, 0, 2, 3));
        faces.add(Face.of(w, 1, 3, 2));
        Face best = null;
        List<int[]> horizon = new ArrayList<>();
        for (int iter = 0; iter < EPA_MAX_ITERATIONS; iter++) {
            best = null;
            for (Face f : faces) {
                if (f.valid && (best == null || f.dist < best.dist)) {
                    best = f;
                }
            }
            if (best == null) {
                break;
            }
            Vec3 supA = sa.support(best.normal);
            Vec3 supB = sb.support(best.normal.negate());
            Vec3 p = supA.sub(supB);
            double d = p.dot(best.normal);
            if (d - best.dist <= EPA_TOLERANCE * Math.max(1.0, d)) {
                break;
            }
            int idx = w.size();
            w.add(p);
            pa.add(supA);
            pb.add(supB);
            horizon.clear();
            List<Face> kept = new ArrayList<>(faces.size() + 8);
            for (Face f : faces) {
                if (f.normal.dot(p.sub(w.get(f.i0))) > DEGENERATE_EPS) {
                    addEdge(horizon, f.i0, f.i1);
                    addEdge(horizon, f.i1, f.i2);
                    addEdge(horizon, f.i2, f.i0);
                } else {
                    kept.add(f);
                }
            }
            if (horizon.isEmpty()) {
                break;
            }
            for (int[] e : horizon) {
                kept.add(Face.of(w, e[0], e[1], idx));
            }
            faces = kept;
        }
        if (best == null) {
            Vec3 pointA = pa.get(0);
            return new ContactInfo(true, 0.0, Vec3.UNIT_Y, pointA, pointA);
        }
        double[] bary = barycentric(best.normal.scale(best.dist), w.get(best.i0), w.get(best.i1), w.get(best.i2));
        Vec3 pointA = pa.get(best.i0).scale(bary[0]).addScaled(pa.get(best.i1), bary[1])
                .addScaled(pa.get(best.i2), bary[2]);
        Vec3 pointB = pb.get(best.i0).scale(bary[0]).addScaled(pb.get(best.i1), bary[1])
                .addScaled(pb.get(best.i2), bary[2]);
        return new ContactInfo(true, -best.dist, best.normal, pointA, pointB);
    }

    private static void addEdge(List<int[]> edges, int from, int to) {
        for (int i = 0; i < edges.size(); i++) {
            int[] e = edges.get(i);
            if (e[0] == to && e[1] == from) {
                edges.remove(i);
                return;
            }
        }
        edges.add(new int[] {from, to});
    }

    private static <T> void swap(List<T> list, int i, int j) {
        T t = list.get(i);
        list.set(i, list.get(j));
        list.set(j, t);
    }

    /** Ergänzt einen degenerierten Simplex zu einem Tetraeder mit Volumen. */
    private static boolean blowUp(SupportFunction sa, SupportFunction sb, List<Vec3> w, List<Vec3> pa,
                                  List<Vec3> pb) {
        Vec3[] axes = {Vec3.UNIT_X, Vec3.UNIT_Y, Vec3.UNIT_Z,
            Vec3.UNIT_X.negate(), Vec3.UNIT_Y.negate(), Vec3.UNIT_Z.negate()};
        if (w.size() == 1) {
            for (Vec3 d : axes) {
                if (tryAdd(sa, sb, d, w, pa, pb, p -> p.sub(w.get(0)).length())) {
                    break;
                }
            }
        }
        if (w.size() == 2) {
            Vec3 line = w.get(1).sub(w.get(0)).normalize();
            Vec3 u = line.anyPerpendicular();
            Vec3 v = line.cross(u);
            for (int k = 0; k < 6 && w.size() == 2; k++) {
                double ang = k * Math.PI / 3.0;
                Vec3 d = u.scale(StrictMath.cos(ang)).addScaled(v, StrictMath.sin(ang));
                tryAdd(sa, sb, d, w, pa, pb, p -> {
                    Vec3 rel = p.sub(w.get(0));
                    return rel.sub(line.scale(rel.dot(line))).length();
                });
            }
        }
        if (w.size() == 3) {
            Vec3 n = w.get(1).sub(w.get(0)).cross(w.get(2).sub(w.get(0))).normalize();
            if (!tryAdd(sa, sb, n, w, pa, pb, p -> Math.abs(p.sub(w.get(0)).dot(n)))) {
                tryAdd(sa, sb, n.negate(), w, pa, pb, p -> Math.abs(p.sub(w.get(0)).dot(n)));
            }
        }
        if (w.size() < 4) {
            return false;
        }
        double vol = w.get(1).sub(w.get(0)).cross(w.get(2).sub(w.get(0))).dot(w.get(3).sub(w.get(0)));
        return Math.abs(vol) > DEGENERATE_EPS;
    }

    private static boolean tryAdd(SupportFunction sa, SupportFunction sb, Vec3 d, List<Vec3> w, List<Vec3> pa,
                                  List<Vec3> pb, ToDoubleFunction<Vec3> distance) {
        Vec3 a = sa.support(d);
        Vec3 b = sb.support(d.negate());
        Vec3 p = a.sub(b);
        if (distance.applyAsDouble(p) > 1.0e-9) {
            w.add(p);
            pa.add(a);
            pb.add(b);
            return true;
        }
        return false;
    }

    /** Baryzentrische Koordinaten von {@code p} bzgl. Dreieck {@code (a, b, c)} (p liegt in dessen Ebene). */
    private static double[] barycentric(Vec3 p, Vec3 a, Vec3 b, Vec3 c) {
        Vec3 v0 = b.sub(a);
        Vec3 v1 = c.sub(a);
        Vec3 v2 = p.sub(a);
        double d00 = v0.dot(v0);
        double d01 = v0.dot(v1);
        double d11 = v1.dot(v1);
        double d20 = v2.dot(v0);
        double d21 = v2.dot(v1);
        double denom = d00 * d11 - d01 * d01;
        if (Math.abs(denom) < 1e-30) {
            return new double[] {1.0, 0.0, 0.0};
        }
        double v = (d11 * d20 - d01 * d21) / denom;
        double wv = (d00 * d21 - d01 * d20) / denom;
        return new double[] {1.0 - v - wv, v, wv};
    }

    /** Dreiecksfläche des EPA-Polytops mit Außennormale und Ursprungsabstand. */
    private static final class Face {
        private final int i0;
        private final int i1;
        private final int i2;
        private final Vec3 normal;
        private final double dist;
        private final boolean valid;

        private Face(int i0, int i1, int i2, Vec3 normal, double dist, boolean valid) {
            this.i0 = i0;
            this.i1 = i1;
            this.i2 = i2;
            this.normal = normal;
            this.dist = dist;
            this.valid = valid;
        }

        static Face of(List<Vec3> w, int i0, int i1, int i2) {
            Vec3 a = w.get(i0);
            Vec3 n = w.get(i1).sub(a).cross(w.get(i2).sub(a));
            double len = n.length();
            if (len < 1e-18) {
                return new Face(i0, i1, i2, Vec3.ZERO, Double.MAX_VALUE, false);
            }
            Vec3 unit = n.scale(1.0 / len);
            return new Face(i0, i1, i2, unit, unit.dot(a), true);
        }
    }

    // ------------------------------------------------------------------ GJK-Simplex

    /** GJK-Simplex mit Stützpunkten beider Formen und baryzentrischen Gewichten. */
    private static final class Simplex {
        private final Vec3[] w = new Vec3[4];
        private final Vec3[] a = new Vec3[4];
        private final Vec3[] b = new Vec3[4];
        private final double[] l = new double[4];
        private int n;

        void push(Vec3 pa, Vec3 pb) {
            a[n] = pa;
            b[n] = pb;
            w[n] = pa.sub(pb);
            l[n] = n == 0 ? 1.0 : 0.0;
            n++;
        }

        boolean contains(Vec3 p) {
            for (int i = 0; i < n; i++) {
                if (w[i].sub(p).lengthSquared() < 1e-24) {
                    return true;
                }
            }
            return false;
        }

        Vec3 pointA() {
            Vec3 r = Vec3.ZERO;
            for (int i = 0; i < n; i++) {
                r = r.addScaled(a[i], l[i]);
            }
            return r;
        }

        Vec3 pointB() {
            Vec3 r = Vec3.ZERO;
            for (int i = 0; i < n; i++) {
                r = r.addScaled(b[i], l[i]);
            }
            return r;
        }

        /** Reduziert den Simplex auf die Stützmenge des nächsten Punkts und liefert diesen. */
        Vec3 solve() {
            switch (n) {
                case 2 -> solveSegment(0, 1);
                case 3 -> solveTriangle(0, 1, 2);
                case 4 -> solveTetrahedron();
                default -> l[0] = 1.0;
            }
            Vec3 v = Vec3.ZERO;
            for (int i = 0; i < n; i++) {
                v = v.addScaled(w[i], l[i]);
            }
            return v;
        }

        private void keep(int[] idx, double[] weights) {
            Vec3[] nw = new Vec3[idx.length];
            Vec3[] na = new Vec3[idx.length];
            Vec3[] nb = new Vec3[idx.length];
            for (int k = 0; k < idx.length; k++) {
                nw[k] = w[idx[k]];
                na[k] = a[idx[k]];
                nb[k] = b[idx[k]];
            }
            n = idx.length;
            for (int k = 0; k < n; k++) {
                w[k] = nw[k];
                a[k] = na[k];
                b[k] = nb[k];
                l[k] = weights[k];
            }
        }

        private void solveSegment(int i, int j) {
            Vec3 ab = w[j].sub(w[i]);
            double denom = ab.lengthSquared();
            double t = denom == 0.0 ? 0.0 : -w[i].dot(ab) / denom;
            if (t <= 0.0) {
                keep(new int[] {i}, new double[] {1.0});
            } else if (t >= 1.0) {
                keep(new int[] {j}, new double[] {1.0});
            } else {
                keep(new int[] {i, j}, new double[] {1.0 - t, t});
            }
        }

        /** Ericson, „Real-Time Collision Detection“, ClosestPtPointTriangle mit Ursprung als Abfragepunkt. */
        private void solveTriangle(int ia, int ib, int ic) {
            TriResult r = closestOnTriangle(w[ia], w[ib], w[ic]);
            int[] all = {ia, ib, ic};
            int count = 0;
            for (int k = 0; k < 3; k++) {
                if (r.weights[k] > 0.0) {
                    count++;
                }
            }
            int[] idx = new int[count];
            double[] wt = new double[count];
            int c = 0;
            for (int k = 0; k < 3; k++) {
                if (r.weights[k] > 0.0) {
                    idx[c] = all[k];
                    wt[c] = r.weights[k];
                    c++;
                }
            }
            keep(idx, wt);
        }

        private void solveTetrahedron() {
            int[][] faces = {{0, 1, 2, 3}, {0, 2, 3, 1}, {0, 3, 1, 2}, {1, 3, 2, 0}};
            double bestSq = Double.MAX_VALUE;
            TriResult best = null;
            int[] bestFace = null;
            boolean outsideAny = false;
            for (int[] f : faces) {
                if (originOutside(w[f[0]], w[f[1]], w[f[2]], w[f[3]])) {
                    outsideAny = true;
                    TriResult r = closestOnTriangle(w[f[0]], w[f[1]], w[f[2]]);
                    if (r.distSq < bestSq) {
                        bestSq = r.distSq;
                        best = r;
                        bestFace = f;
                    }
                }
            }
            if (!outsideAny) {
                // Ursprung im Tetraeder: Simplex bleibt vollständig (n = 4).
                return;
            }
            int count = 0;
            for (int k = 0; k < 3; k++) {
                if (best.weights[k] > 0.0) {
                    count++;
                }
            }
            int[] idx = new int[count];
            double[] wt = new double[count];
            int c = 0;
            for (int k = 0; k < 3; k++) {
                if (best.weights[k] > 0.0) {
                    idx[c] = bestFace[k];
                    wt[c] = best.weights[k];
                    c++;
                }
            }
            keep(idx, wt);
        }

        private static boolean originOutside(Vec3 pa, Vec3 pb, Vec3 pc, Vec3 pd) {
            Vec3 nrm = pb.sub(pa).cross(pc.sub(pa));
            double signP = -pa.dot(nrm);
            double signD = pd.sub(pa).dot(nrm);
            return signP * signD < 0.0 || signD == 0.0;
        }

        private static TriResult closestOnTriangle(Vec3 pa, Vec3 pb, Vec3 pc) {
            Vec3 ab = pb.sub(pa);
            Vec3 ac = pc.sub(pa);
            Vec3 ap = pa.negate();
            double d1 = ab.dot(ap);
            double d2 = ac.dot(ap);
            if (d1 <= 0 && d2 <= 0) {
                return TriResult.of(pa, pb, pc, 1, 0, 0);
            }
            Vec3 bp = pb.negate();
            double d3 = ab.dot(bp);
            double d4 = ac.dot(bp);
            if (d3 >= 0 && d4 <= d3) {
                return TriResult.of(pa, pb, pc, 0, 1, 0);
            }
            double vc = d1 * d4 - d3 * d2;
            if (vc <= 0 && d1 >= 0 && d3 <= 0) {
                double t = d1 / (d1 - d3);
                return TriResult.of(pa, pb, pc, 1 - t, t, 0);
            }
            Vec3 cp = pc.negate();
            double d5 = ab.dot(cp);
            double d6 = ac.dot(cp);
            if (d6 >= 0 && d5 <= d6) {
                return TriResult.of(pa, pb, pc, 0, 0, 1);
            }
            double vb = d5 * d2 - d1 * d6;
            if (vb <= 0 && d2 >= 0 && d6 <= 0) {
                double t = d2 / (d2 - d6);
                return TriResult.of(pa, pb, pc, 1 - t, 0, t);
            }
            double va = d3 * d6 - d5 * d4;
            if (va <= 0 && (d4 - d3) >= 0 && (d5 - d6) >= 0) {
                double t = (d4 - d3) / ((d4 - d3) + (d5 - d6));
                return TriResult.of(pa, pb, pc, 0, 1 - t, t);
            }
            double denom = 1.0 / (va + vb + vc);
            double v = vb * denom;
            double wv = vc * denom;
            return TriResult.of(pa, pb, pc, 1 - v - wv, v, wv);
        }
    }

    /** Nächster Punkt eines Dreiecks zum Ursprung mit baryzentrischen Gewichten. */
    private record TriResult(double[] weights, double distSq) {
        static TriResult of(Vec3 a, Vec3 b, Vec3 c, double u, double v, double w) {
            Vec3 p = a.scale(u).addScaled(b, v).addScaled(c, w);
            return new TriResult(new double[] {u, v, w}, p.lengthSquared());
        }
    }
}
