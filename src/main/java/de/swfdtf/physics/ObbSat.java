package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Separating-Axis-Test für zwei orientierte Quader (OBB) mit 15 Achsen und Sutherland-Hodgman-Face-Clipping
 * ({@code #3631}).
 *
 * <p>Getestet werden 3 Flächennormalen von A (Achsen {@code 0..2}), 3 von B ({@code 3..5}) und die 9 Kreuzprodukte
 * der Kantenrichtungen ({@code 6 + 3·i + j} für Kante {@code i} von A und Kante {@code j} von B). Die Achse mit der
 * kleinsten Durchdringung liefert die Kontaktnormale (von A nach B). Bei einer Flächenachse wird die Inzidenzfläche
 * des anderen Quaders gegen die vier Seitenebenen der Referenzfläche geclippt und auf bis zu vier Kontaktpunkte
 * reduziert; bei einer Kantenachse entsteht ein Punkt aus den nächsten Punkten der beiden Kanten. Flächenachsen
 * werden bei annähernd gleicher Tiefe bevorzugt (stabilere Manifolds). Reines {@code double}-Rechnen ohne
 * GJK-Iteration; eigenständig nutzbar (die {@link ContactGenerator}-Pipeline der {@link PhysicsWorld} verwendet weiter
 * GJK/EPA).</p>
 */
public final class ObbSat {

    /** Anzahl der getesteten Trennachsen (6 Flächen + 9 Kanten-Kanten). */
    public static final int AXIS_COUNT = 15;

    /** Kanten-Kanten-Achsen mit kürzerem Kreuzprodukt gelten als parallel und entfallen. */
    private static final double PARALLEL_EPSILON = 1.0e-9;

    /** Relative Bevorzugung von Flächenachsen gegenüber Kantenachsen. */
    private static final double EDGE_BIAS = 0.95;

    /** Absolute Bevorzugung von Flächenachsen (m). */
    private static final double EDGE_BIAS_ABS = 1.0e-4;

    private ObbSat() {
    }

    /**
     * Kontaktpunkt des SAT.
     *
     * @param point Weltpunkt (Mitte zwischen den beiden Oberflächen)
     * @param depth Durchdringungstiefe entlang der Normale (≥ 0)
     */
    public record Contact(Vec3 point, double depth) {
    }

    /**
     * SAT-Ergebnis für ein überlappendes Paar.
     *
     * @param axis     Index der Achse mit der geringsten Durchdringung ({@code 0..14})
     * @param depth    Durchdringungstiefe entlang dieser Achse
     * @param normal   Einheitsnormale von A nach B
     * @param contacts 1 bis 4 Kontaktpunkte
     */
    public record Result(int axis, double depth, Vec3 normal, List<Contact> contacts) {

        /**
         * Gibt an, ob die Kontaktnormale eine Flächennormale ist.
         *
         * @return {@code true} für Achsen {@code 0..5}
         */
        public boolean isFaceAxis() {
            return axis < 6;
        }
    }

    /**
     * Prüft zwei OBBs und erzeugt Kontakte.
     *
     * @param posA  Mittelpunkt von A
     * @param oriA  Orientierung von A (normiert)
     * @param halfA halbe Kantenlängen von A
     * @param posB  Mittelpunkt von B
     * @param oriB  Orientierung von B (normiert)
     * @param halfB halbe Kantenlängen von B
     * @return Ergebnis oder {@code null}, wenn eine Trennachse existiert
     */
    public static Result collide(Vec3 posA, Quat oriA, Vec3 halfA, Vec3 posB, Quat oriB, Vec3 halfB) {
        double[] a = axes(oriA);
        double[] b = axes(oriB);
        double[] hA = {halfA.x(), halfA.y(), halfA.z()};
        double[] hB = {halfB.x(), halfB.y(), halfB.z()};
        double[] t = {posB.x() - posA.x(), posB.y() - posA.y(), posB.z() - posA.z()};
        double[] l = new double[3];
        int bestAxis = -1;
        double bestDepth = Double.MAX_VALUE;
        double bestFaceDepth = Double.MAX_VALUE;
        double[] bestAxisVec = new double[3];
        for (int axis = 0; axis < AXIS_COUNT; axis++) {
            if (axis < 3) {
                System.arraycopy(a, 3 * axis, l, 0, 3);
            } else if (axis < 6) {
                System.arraycopy(b, 3 * (axis - 3), l, 0, 3);
            } else {
                int i = (axis - 6) / 3;
                int j = (axis - 6) % 3;
                cross(a, 3 * i, b, 3 * j, l);
                double len = Math.sqrt(l[0] * l[0] + l[1] * l[1] + l[2] * l[2]);
                if (len < PARALLEL_EPSILON) {
                    continue;
                }
                l[0] /= len;
                l[1] /= len;
                l[2] /= len;
            }
            double depth = radius(a, hA, l) + radius(b, hB, l) - Math.abs(dot(t, l));
            if (depth < 0.0) {
                return null;
            }
            if (axis < 6) {
                bestFaceDepth = Math.min(bestFaceDepth, depth);
            }
            if (depth < bestDepth) {
                bestDepth = depth;
                bestAxis = axis;
                System.arraycopy(l, 0, bestAxisVec, 0, 3);
            }
        }
        if (bestAxis >= 6 && bestFaceDepth <= bestDepth / EDGE_BIAS + EDGE_BIAS_ABS) {
            // Fläche bei annähernd gleicher Tiefe bevorzugen: erneut die tiefenminimale Flächenachse wählen.
            for (int axis = 0; axis < 6; axis++) {
                if (axis < 3) {
                    System.arraycopy(a, 3 * axis, l, 0, 3);
                } else {
                    System.arraycopy(b, 3 * (axis - 3), l, 0, 3);
                }
                double depth = radius(a, hA, l) + radius(b, hB, l) - Math.abs(dot(t, l));
                if (depth == bestFaceDepth) {
                    bestAxis = axis;
                    bestDepth = depth;
                    System.arraycopy(l, 0, bestAxisVec, 0, 3);
                    break;
                }
            }
        }
        if (dot(t, bestAxisVec) < 0.0) {
            bestAxisVec[0] = -bestAxisVec[0];
            bestAxisVec[1] = -bestAxisVec[1];
            bestAxisVec[2] = -bestAxisVec[2];
        }
        double[] n = bestAxisVec;
        double[] pa = {posA.x(), posA.y(), posA.z()};
        double[] pb = {posB.x(), posB.y(), posB.z()};
        List<Contact> contacts;
        if (bestAxis < 3) {
            contacts = clipFace(pa, a, hA, bestAxis, n, pb, b, hB);
        } else if (bestAxis < 6) {
            double[] back = {-n[0], -n[1], -n[2]};
            contacts = clipFace(pb, b, hB, bestAxis - 3, back, pa, a, hA);
        } else {
            contacts = List.of(edgeContact(pa, a, hA, pb, b, hB, (bestAxis - 6) / 3, (bestAxis - 6) % 3, n,
                    bestDepth));
        }
        return new Result(bestAxis, bestDepth, new Vec3(n[0], n[1], n[2]), contacts);
    }

    /** Rotationsmatrix-Spalten (Achsen) einer normierten Quaternion als {@code [3 * achse + komponente]}. */
    private static double[] axes(Quat q) {
        double x = q.x();
        double y = q.y();
        double z = q.z();
        double w = q.w();
        return new double[] {
            1 - 2 * (y * y + z * z), 2 * (x * y + z * w), 2 * (x * z - y * w),
            2 * (x * y - z * w), 1 - 2 * (x * x + z * z), 2 * (y * z + x * w),
            2 * (x * z + y * w), 2 * (y * z - x * w), 1 - 2 * (x * x + y * y)};
    }

    private static double radius(double[] axes, double[] half, double[] l) {
        return half[0] * Math.abs(axes[0] * l[0] + axes[1] * l[1] + axes[2] * l[2])
                + half[1] * Math.abs(axes[3] * l[0] + axes[4] * l[1] + axes[5] * l[2])
                + half[2] * Math.abs(axes[6] * l[0] + axes[7] * l[1] + axes[8] * l[2]);
    }

    private static double dot(double[] u, double[] v) {
        return u[0] * v[0] + u[1] * v[1] + u[2] * v[2];
    }

    private static void cross(double[] u, int uo, double[] v, int vo, double[] out) {
        out[0] = u[uo + 1] * v[vo + 2] - u[uo + 2] * v[vo + 1];
        out[1] = u[uo + 2] * v[vo] - u[uo] * v[vo + 2];
        out[2] = u[uo] * v[vo + 1] - u[uo + 1] * v[vo];
    }

    /**
     * Flächen-Clipping: Inzidenzfläche gegen die Seitenebenen der Referenzfläche (Sutherland-Hodgman).
     *
     * @param rp   Mittelpunkt des Referenzquaders
     * @param ra   Achsen des Referenzquaders
     * @param rh   halbe Kanten des Referenzquaders
     * @param axis Index der Referenzfläche (Achse)
     * @param n    Normale, die vom Referenz- zum Inzidenzquader zeigt (= äußere Referenznormale)
     * @param ip   Mittelpunkt des Inzidenzquaders
     * @param ia   Achsen des Inzidenzquaders
     * @param ih   halbe Kanten des Inzidenzquaders
     */
    private static List<Contact> clipFace(double[] rp, double[] ra, double[] rh, int axis, double[] n,
                                          double[] ip, double[] ia, double[] ih) {
        // Inzidenzfläche: Achse mit größtem |dot(n)|, Fläche entgegen der Referenznormale.
        int incAxis = 0;
        double best = -1.0;
        for (int k = 0; k < 3; k++) {
            double d = Math.abs(ia[3 * k] * n[0] + ia[3 * k + 1] * n[1] + ia[3 * k + 2] * n[2]);
            if (d > best) {
                best = d;
                incAxis = k;
            }
        }
        double alignment = ia[3 * incAxis] * n[0] + ia[3 * incAxis + 1] * n[1] + ia[3 * incAxis + 2] * n[2];
        double dirSign = alignment > 0 ? -1 : 1;
        int u = (incAxis + 1) % 3;
        int v = (incAxis + 2) % 3;
        double[] poly = new double[8 * 2 * 3 * 2];
        double[] tmp = new double[poly.length];
        int count = 4;
        double[][] uv = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
        for (int c = 0; c < 4; c++) {
            for (int k = 0; k < 3; k++) {
                poly[3 * c + k] = ip[k] + dirSign * ih[incAxis] * ia[3 * incAxis + k]
                        + uv[c][0] * ih[u] * ia[3 * u + k] + uv[c][1] * ih[v] * ia[3 * v + k];
            }
        }
        // Vier Seitenebenen der Referenzfläche: |(p - rp) . side| <= half.
        for (int s = 1; s <= 2 && count > 0; s++) {
            int sideAxis = (axis + s) % 3;
            for (int sign = -1; sign <= 1 && count > 0; sign += 2) {
                int out = 0;
                for (int i = 0; i < count; i++) {
                    int j = (i + 1) % count;
                    double di = sideDistance(poly, i, rp, ra, sideAxis, rh[sideAxis], sign);
                    double dj = sideDistance(poly, j, rp, ra, sideAxis, rh[sideAxis], sign);
                    if (di <= 0) {
                        System.arraycopy(poly, 3 * i, tmp, 3 * out++, 3);
                    }
                    if ((di <= 0) != (dj <= 0)) {
                        double f = di / (di - dj);
                        for (int k = 0; k < 3; k++) {
                            tmp[3 * out + k] = poly[3 * i + k] + f * (poly[3 * j + k] - poly[3 * i + k]);
                        }
                        out++;
                    }
                }
                System.arraycopy(tmp, 0, poly, 0, 3 * out);
                count = out;
            }
        }
        List<Contact> all = new ArrayList<>(count);
        double faceOffset = rh[axis];
        for (int i = 0; i < count; i++) {
            double[] p = {poly[3 * i], poly[3 * i + 1], poly[3 * i + 2]};
            double depth = faceOffset - ((p[0] - rp[0]) * n[0] + (p[1] - rp[1]) * n[1] + (p[2] - rp[2]) * n[2]);
            if (depth >= 0.0) {
                all.add(new Contact(new Vec3(p[0] + 0.5 * depth * n[0], p[1] + 0.5 * depth * n[1],
                        p[2] + 0.5 * depth * n[2]), depth));
            }
        }
        return reduce(all);
    }

    private static double sideDistance(double[] poly, int index, double[] rp, double[] ra, int sideAxis,
                                       double half, int sign) {
        double d = (poly[3 * index] - rp[0]) * ra[3 * sideAxis]
                + (poly[3 * index + 1] - rp[1]) * ra[3 * sideAxis + 1]
                + (poly[3 * index + 2] - rp[2]) * ra[3 * sideAxis + 2];
        return sign * d - half;
    }

    /** Reduziert auf höchstens vier Punkte: tiefster, weitester davon, größte Dreiecks- und Viereckfläche. */
    private static List<Contact> reduce(List<Contact> pts) {
        if (pts.size() <= 4) {
            return pts;
        }
        int first = 0;
        for (int i = 1; i < pts.size(); i++) {
            if (pts.get(i).depth() > pts.get(first).depth()) {
                first = i;
            }
        }
        int second = farthest(pts, pts.get(first).point(), -1, -1);
        int third = -1;
        double bestArea = -1.0;
        for (int i = 0; i < pts.size(); i++) {
            if (i == first || i == second) {
                continue;
            }
            double area = pts.get(second).point().sub(pts.get(first).point())
                    .cross(pts.get(i).point().sub(pts.get(first).point())).length();
            if (area > bestArea) {
                bestArea = area;
                third = i;
            }
        }
        int fourth = -1;
        double bestDist = -1.0;
        Vec3 c = pts.get(first).point().add(pts.get(second).point()).add(pts.get(third).point()).scale(1.0 / 3.0);
        for (int i = 0; i < pts.size(); i++) {
            if (i == first || i == second || i == third) {
                continue;
            }
            double d = pts.get(i).point().sub(c).lengthSquared();
            if (d > bestDist) {
                bestDist = d;
                fourth = i;
            }
        }
        return List.of(pts.get(first), pts.get(second), pts.get(third), pts.get(fourth));
    }

    private static int farthest(List<Contact> pts, Vec3 from, int skipA, int skipB) {
        int best = -1;
        double bestDist = -1.0;
        for (int i = 0; i < pts.size(); i++) {
            if (i == skipA || i == skipB) {
                continue;
            }
            double d = pts.get(i).point().sub(from).lengthSquared();
            if (d > bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return best;
    }

    /** Kontakt für Kanten-Kanten: Mitte der nächsten Punkte der beiden beteiligten Kanten. */
    private static Contact edgeContact(double[] pa, double[] a, double[] hA, double[] pb, double[] b, double[] hB,
                                       int edgeA, int edgeB, double[] n, double depth) {
        double[] p = new double[3];
        double[] q = new double[3];
        for (int k = 0; k < 3; k++) {
            p[k] = pa[k];
            q[k] = pb[k];
        }
        for (int i = 0; i < 3; i++) {
            if (i != edgeA) {
                double s = (a[3 * i] * n[0] + a[3 * i + 1] * n[1] + a[3 * i + 2] * n[2]) >= 0 ? 1 : -1;
                for (int k = 0; k < 3; k++) {
                    p[k] += s * hA[i] * a[3 * i + k];
                }
            }
            if (i != edgeB) {
                double s = (b[3 * i] * n[0] + b[3 * i + 1] * n[1] + b[3 * i + 2] * n[2]) >= 0 ? -1 : 1;
                for (int k = 0; k < 3; k++) {
                    q[k] += s * hB[i] * b[3 * i + k];
                }
            }
        }
        // Nächste Punkte der Geraden p + s*d1 und q + t*d2.
        double[] d1 = {a[3 * edgeA], a[3 * edgeA + 1], a[3 * edgeA + 2]};
        double[] d2 = {b[3 * edgeB], b[3 * edgeB + 1], b[3 * edgeB + 2]};
        double[] r = {p[0] - q[0], p[1] - q[1], p[2] - q[2]};
        double aa = dot(d1, d1);
        double bb = dot(d1, d2);
        double cc = dot(d2, d2);
        double dd = dot(d1, r);
        double ee = dot(d2, r);
        double den = aa * cc - bb * bb;
        double s = den > 1.0e-12 ? (bb * ee - cc * dd) / den : 0.0;
        double tt = den > 1.0e-12 ? (aa * ee - bb * dd) / den : 0.0;
        double[] mid = new double[3];
        for (int k = 0; k < 3; k++) {
            mid[k] = 0.5 * ((p[k] + s * d1[k]) + (q[k] + tt * d2[k]));
        }
        return new Contact(new Vec3(mid[0], mid[1], mid[2]), depth);
    }
}
