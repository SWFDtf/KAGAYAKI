package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.Arrays;

/**
 * Geschlossene analytische Narrowphase für Kugeln, Kapseln und Quader ({@code #3632}).
 *
 * <p>Alle Routinen liefern ein {@link ContactInfo} (Normale von A nach B, {@code separation > 0} getrennt, sonst
 * negative Eindringtiefe) und kommen ohne Iteration über Stützfunktionen aus:</p>
 * <ul>
 *   <li>Kugel-Kugel: Mittelpunktsabstand.</li>
 *   <li>Kugel-Kapsel und Kapsel-Kapsel: exakter Segment-Segment-Abstand. Die Lösung ist das Minimum aus der inneren
 *       kritischen Stelle und den vier Endpunkt-Projektionen; das deckt parallele, kollineare und degenerierte
 *       (Länge 0) Strecken ohne Division durch kleine Nenner ab. Bei parallelen, überlappenden Strecken liegt der
 *       Kontaktpunkt in der Mitte des Überlappungsbereichs.</li>
 *   <li>Kugel-Quader und Kapsel-Quader: exakter Strecke-OBB-Abstand. Die Abstandsfunktion entlang der Strecke ist
 *       konvex und stückweise quadratisch (Knickstellen an den sechs Slab-Ebenen) und wird je Intervall analytisch
 *       minimiert. Schneidet die Strecke den Quader, bestimmt die Stelle maximaler Einbettung die Normale
 *       (nächste Fläche).</li>
 * </ul>
 *
 * <p>Schneiden sich die Kernstrecken zweier Kapseln, ist die Normale nicht durch einen Abstand bestimmt; sie wird dann
 * als Kreuzprodukt der Achsen (bei Parallelität: eine stabile Senkrechte) gewählt und auf B gerichtet.</p>
 */
public final class AnalyticCollision {

    private static final double EPS = 1.0e-12;
    private static final double PARALLEL = 1.0e-12;

    private AnalyticCollision() {
    }

    /**
     * Nächste Punkte zweier Strecken.
     *
     * @param s       Parameter auf der ersten Strecke {@code [0, 1]}
     * @param t       Parameter auf der zweiten Strecke {@code [0, 1]}
     * @param pointA  Punkt auf der ersten Strecke
     * @param pointB  Punkt auf der zweiten Strecke
     */
    public record SegmentPoints(double s, double t, Vec3 pointA, Vec3 pointB) {

        /**
         * Abstand der beiden Punkte.
         *
         * @return euklidischer Abstand
         */
        public double distance() {
            return pointA.sub(pointB).length();
        }
    }

    /**
     * Kugel-Kugel.
     *
     * @param centerA Mittelpunkt A
     * @param radiusA Radius A
     * @param centerB Mittelpunkt B
     * @param radiusB Radius B
     * @return Kontaktinformation (Normale A nach B)
     */
    public static ContactInfo sphereSphere(Vec3 centerA, double radiusA, Vec3 centerB, double radiusB) {
        return fromClosest(centerA, centerB, radiusA, radiusB, Vec3.UNIT_Y);
    }

    /**
     * Kugel (A) gegen Kapsel (B).
     *
     * @param center      Kugelmittelpunkt
     * @param radius      Kugelradius
     * @param capsuleP0   erster Endpunkt der Kapselachse
     * @param capsuleP1   zweiter Endpunkt der Kapselachse
     * @param capsuleR    Kapselradius
     * @return Kontaktinformation (Normale Kugel nach Kapsel)
     */
    public static ContactInfo sphereCapsule(Vec3 center, double radius, Vec3 capsuleP0, Vec3 capsuleP1,
                                            double capsuleR) {
        Vec3 d = capsuleP1.sub(capsuleP0);
        double t = clamp01(paramOnSegment(center, capsuleP0, d));
        Vec3 onAxis = capsuleP0.addScaled(d, t);
        return fromClosest(center, onAxis, radius, capsuleR, stableNormal(d, Vec3.UNIT_Y));
    }

    /**
     * Kapsel-Kapsel.
     *
     * @param a0 erster Endpunkt der Achse A
     * @param a1 zweiter Endpunkt der Achse A
     * @param ra Radius A
     * @param b0 erster Endpunkt der Achse B
     * @param b1 zweiter Endpunkt der Achse B
     * @param rb Radius B
     * @return Kontaktinformation (Normale A nach B)
     */
    public static ContactInfo capsuleCapsule(Vec3 a0, Vec3 a1, double ra, Vec3 b0, Vec3 b1, double rb) {
        SegmentPoints p = closestSegmentSegment(a0, a1, b0, b1);
        Vec3 da = a1.sub(a0);
        Vec3 db = b1.sub(b0);
        Vec3 fallback = da.cross(db);
        if (fallback.lengthSquared() < PARALLEL * Math.max(da.lengthSquared() * db.lengthSquared(), 1.0e-300)) {
            fallback = stableNormal(da.lengthSquared() >= db.lengthSquared() ? da : db, Vec3.UNIT_Y);
        } else {
            fallback = fallback.normalize();
        }
        Vec3 centers = b0.add(b1).sub(a0).sub(a1);
        if (fallback.dot(centers) < 0.0) {
            fallback = fallback.negate();
        }
        return fromClosest(p.pointA(), p.pointB(), ra, rb, fallback);
    }

    /**
     * Kugel (A) gegen Quader (B).
     *
     * @param center          Kugelmittelpunkt
     * @param radius          Kugelradius
     * @param boxCenter       Quadermittelpunkt
     * @param boxOrientation  Quaderorientierung
     * @param halfExtents     halbe Kantenlängen des Quaders
     * @return Kontaktinformation (Normale Kugel nach Quader)
     */
    public static ContactInfo sphereBox(Vec3 center, double radius, Vec3 boxCenter, Quat boxOrientation,
                                        Vec3 halfExtents) {
        return capsuleBox(center, center, radius, boxCenter, boxOrientation, halfExtents);
    }

    /**
     * Kapsel (A) gegen Quader (B) über den exakten Strecke-OBB-Abstand.
     *
     * @param p0             erster Endpunkt der Kapselachse
     * @param p1             zweiter Endpunkt der Kapselachse
     * @param radius         Kapselradius
     * @param boxCenter      Quadermittelpunkt
     * @param boxOrientation Quaderorientierung
     * @param halfExtents    halbe Kantenlängen des Quaders
     * @return Kontaktinformation (Normale Kapsel nach Quader)
     */
    public static ContactInfo capsuleBox(Vec3 p0, Vec3 p1, double radius, Vec3 boxCenter, Quat boxOrientation,
                                         Vec3 halfExtents) {
        Vec3 l0 = boxOrientation.inverseRotate(p0.sub(boxCenter));
        Vec3 l1 = boxOrientation.inverseRotate(p1.sub(boxCenter));
        Vec3 d = l1.sub(l0);
        double[] best = segmentBox(l0, d, halfExtents);
        double t = best[0];
        Vec3 s = l0.addScaled(d, t);
        if (best[1] > EPS * EPS) {
            Vec3 c = clampToBox(s, halfExtents);
            ContactInfo local = fromClosest(s, c, radius, 0.0, Vec3.UNIT_Y);
            return toWorld(local, boxCenter, boxOrientation);
        }
        // Strecke durchdringt den Quader: Stelle maximaler Einbettung, nächste Fläche bestimmt die Normale.
        double lo = best[2];
        double hi = best[3];
        for (int i = 0; i < 80; i++) {
            double m1 = lo + (hi - lo) / 3.0;
            double m2 = hi - (hi - lo) / 3.0;
            if (embedding(l0, d, m1, halfExtents) < embedding(l0, d, m2, halfExtents)) {
                lo = m1;
            } else {
                hi = m2;
            }
        }
        Vec3 deep = l0.addScaled(d, 0.5 * (lo + hi));
        int axis = 0;
        double min = Double.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            double gap = halfExtents.component(i) - Math.abs(deep.component(i));
            if (gap < min) {
                min = gap;
                axis = i;
            }
        }
        double sign = deep.component(axis) >= 0.0 ? 1.0 : -1.0;
        Vec3 outward = axisVector(axis).scale(sign);
        Vec3 normal = outward.negate();
        Vec3 onFace = deep.addScaled(outward, min);
        ContactInfo local = new ContactInfo(true, -(min + radius), normal, deep.addScaled(normal, radius), onFace);
        return toWorld(local, boxCenter, boxOrientation);
    }

    /**
     * Exakte nächste Punkte zweier Strecken (auch parallel, kollinear oder entartet).
     *
     * @param p0 Anfang der ersten Strecke
     * @param p1 Ende der ersten Strecke
     * @param q0 Anfang der zweiten Strecke
     * @param q1 Ende der zweiten Strecke
     * @return nächste Punkte samt Parametern
     */
    public static SegmentPoints closestSegmentSegment(Vec3 p0, Vec3 p1, Vec3 q0, Vec3 q1) {
        Vec3 d1 = p1.sub(p0);
        Vec3 d2 = q1.sub(q0);
        Vec3 r = p0.sub(q0);
        double a = d1.dot(d1);
        double e = d2.dot(d2);
        double bestS = 0.0;
        double bestT = 0.0;
        double bestDist = Double.MAX_VALUE;
        if (a > EPS && e > EPS) {
            double b = d1.dot(d2);
            double denom = a * e - b * b;
            if (denom > PARALLEL * a * e) {
                double s = (b * d2.dot(r) - d1.dot(r) * e) / denom;
                double t = (b * s + d2.dot(r)) / e;
                if (s >= 0.0 && s <= 1.0 && t >= 0.0 && t <= 1.0) {
                    bestS = s;
                    bestT = t;
                    bestDist = p0.addScaled(d1, s).sub(q0.addScaled(d2, t)).lengthSquared();
                }
            }
        }
        double[][] candidates = new double[4][];
        candidates[0] = new double[] {0.0, clamp01(paramOnSegment(p0, q0, d2))};
        candidates[1] = new double[] {1.0, clamp01(paramOnSegment(p1, q0, d2))};
        candidates[2] = new double[] {clamp01(paramOnSegment(q0, p0, d1)), 0.0};
        candidates[3] = new double[] {clamp01(paramOnSegment(q1, p0, d1)), 1.0};
        for (double[] c : candidates) {
            double dist = p0.addScaled(d1, c[0]).sub(q0.addScaled(d2, c[1])).lengthSquared();
            if (dist < bestDist - 1.0e-18) {
                bestDist = dist;
                bestS = c[0];
                bestT = c[1];
            }
        }
        Vec3 pa = p0.addScaled(d1, bestS);
        Vec3 pb = q0.addScaled(d2, bestT);
        if (a > EPS && e > EPS) {
            double b = d1.dot(d2);
            if (a * e - b * b <= PARALLEL * a * e) {
                double len = Math.sqrt(a);
                Vec3 u = d1.scale(1.0 / len);
                double tb0 = q0.sub(p0).dot(u);
                double tb1 = q1.sub(p0).dot(u);
                double lo = Math.max(0.0, Math.min(tb0, tb1));
                double hi = Math.min(len, Math.max(tb0, tb1));
                if (lo <= hi) {
                    double mid = 0.5 * (lo + hi);
                    double midS = mid / len;
                    double midT = (mid - tb0) / (tb1 - tb0);
                    Vec3 midA = p0.addScaled(d1, midS);
                    Vec3 midB = q0.addScaled(d2, midT);
                    // Nur übernehmen, wenn der Abstand dadurch nicht (messbar) wächst (nahezu parallele Strecken).
                    if (midA.sub(midB).length() <= Math.sqrt(bestDist) + 1.0e-9) {
                        bestS = midS;
                        bestT = midT;
                        pa = midA;
                        pb = midB;
                    }
                }
            }
        }
        return new SegmentPoints(bestS, bestT, pa, pb);
    }

    // ------------------------------------------------------------------------------------------------ Hilfen

    private static ContactInfo fromClosest(Vec3 pa, Vec3 pb, double ra, double rb, Vec3 fallbackNormal) {
        Vec3 delta = pb.sub(pa);
        double len = delta.length();
        Vec3 n = len > EPS ? delta.scale(1.0 / len) : fallbackNormal;
        double separation = len - ra - rb;
        return new ContactInfo(separation <= 0.0, separation, n, pa.addScaled(n, ra), pb.addScaled(n, -rb));
    }

    private static ContactInfo toWorld(ContactInfo local, Vec3 center, Quat orientation) {
        return new ContactInfo(local.intersecting(), local.separation(), orientation.rotate(local.normal()),
                center.add(orientation.rotate(local.pointA())), center.add(orientation.rotate(local.pointB())));
    }

    private static double paramOnSegment(Vec3 point, Vec3 origin, Vec3 dir) {
        double dd = dir.dot(dir);
        return dd > EPS ? point.sub(origin).dot(dir) / dd : 0.0;
    }

    private static double clamp01(double v) {
        return v < 0.0 ? 0.0 : Math.min(v, 1.0);
    }

    private static Vec3 stableNormal(Vec3 axis, Vec3 preferred) {
        Vec3 perp = preferred.sub(axis.scale(preferred.dot(axis) / Math.max(axis.dot(axis), 1.0e-300)));
        if (perp.lengthSquared() < 1.0e-6) {
            perp = axis.anyPerpendicular();
        }
        return perp.normalize();
    }

    private static Vec3 axisVector(int axis) {
        return axis == 0 ? Vec3.UNIT_X : axis == 1 ? Vec3.UNIT_Y : Vec3.UNIT_Z;
    }

    private static Vec3 clampToBox(Vec3 p, Vec3 h) {
        return new Vec3(Math.max(-h.x(), Math.min(h.x(), p.x())), Math.max(-h.y(), Math.min(h.y(), p.y())),
                Math.max(-h.z(), Math.min(h.z(), p.z())));
    }

    private static double distSqToBox(Vec3 p, Vec3 h) {
        return p.sub(clampToBox(p, h)).lengthSquared();
    }

    /** Einbettungstiefe (Abstand zur nächsten Fläche) des Streckenpunkts {@code t}; groß = tief innen. */
    private static double embedding(Vec3 origin, Vec3 dir, double t, Vec3 h) {
        Vec3 q = origin.addScaled(dir, t);
        return Math.min(h.x() - Math.abs(q.x()), Math.min(h.y() - Math.abs(q.y()), h.z() - Math.abs(q.z())));
    }

    /**
     * Minimiert den quadratischen Abstand der Strecke {@code origin + t·dir} zum achsenparallelen Quader
     * (Halbmaße {@code h}) exakt.
     *
     * @return {@code [t, distanzQuadrat, tEin, tAus]}; {@code tEin/tAus} nur bei Abstand 0 sinnvoll
     */
    private static double[] segmentBox(Vec3 origin, Vec3 dir, Vec3 h) {
        double[] ts = new double[8];
        int n = 0;
        ts[n++] = 0.0;
        ts[n++] = 1.0;
        for (int i = 0; i < 3; i++) {
            double di = dir.component(i);
            if (Math.abs(di) > EPS) {
                for (double sign : new double[] {-1.0, 1.0}) {
                    double t = (sign * h.component(i) - origin.component(i)) / di;
                    if (t > 0.0 && t < 1.0) {
                        ts[n++] = t;
                    }
                }
            }
        }
        Arrays.sort(ts, 0, n);
        double bestT = 0.0;
        double bestF = Double.MAX_VALUE;
        double tin = Double.MAX_VALUE;
        double tout = -Double.MAX_VALUE;
        for (int k = 0; k + 1 < n; k++) {
            double ta = ts[k];
            double tb = ts[k + 1];
            if (tb - ta < 1.0e-15) {
                continue;
            }
            double mid = 0.5 * (ta + tb);
            double qa = 0.0;
            double qb = 0.0;
            boolean inside = true;
            for (int i = 0; i < 3; i++) {
                double q = origin.component(i) + mid * dir.component(i);
                double hi = h.component(i);
                double alpha;
                double beta;
                if (q > hi) {
                    alpha = origin.component(i) - hi;
                    beta = dir.component(i);
                } else if (q < -hi) {
                    alpha = -origin.component(i) - hi;
                    beta = -dir.component(i);
                } else {
                    continue;
                }
                inside = false;
                qa += beta * beta;
                qb += alpha * beta;
            }
            if (inside) {
                tin = Math.min(tin, ta);
                tout = Math.max(tout, tb);
                if (bestF > 0.0) {
                    bestF = 0.0;
                    bestT = mid;
                }
                continue;
            }
            double t = qa > EPS ? Math.max(ta, Math.min(tb, -qb / qa)) : ta;
            double f = distSqToBox(origin.addScaled(dir, t), h);
            if (f < bestF) {
                bestF = f;
                bestT = t;
            }
        }
        if (bestF <= EPS * EPS && tin > tout) {
            tin = bestT;
            tout = bestT;
        }
        return new double[] {bestT, bestF, tin, tout};
    }
}
