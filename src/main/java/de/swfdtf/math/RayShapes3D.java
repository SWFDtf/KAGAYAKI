package de.swfdtf.math;

import java.util.Arrays;

/**
 * Exakte Strahl-Schnitte mit Kapseln und Tori sowie Abstand zum Segment ({@code #1786}).
 *
 * <p>Strahlen werden über {@code origin + t · dir} mit {@code t ≥ 0} beschrieben; {@code dir} muss normiert sein.
 * Der Torus liegt in der xy-Ebene um den Ursprung mit Hauptradius {@code R} und Nebenradius {@code r}. Seine
 * Schnittpunkte sind die reellen Nullstellen des Quartiks
 * {@code (|p|² + R² − r²)² − 4R²(x² + y²) = 0} entlang des Strahls; dieses wird über die Extrema der Ableitung in
 * monotone Intervalle zerlegt und dort bisektiert.</p>
 */
public final class RayShapes3D {

    private static final double NO_HIT = Double.NaN;

    private RayShapes3D() {
    }

    /**
     * Kleinster Eintritts-Parameter {@code t ≥ 0} eines Strahls mit einer Kapsel (Segment mit Radius).
     *
     * @param origin Strahlursprung
     * @param dir    normierte Strahlrichtung
     * @param a      erster Endpunkt des Kapselsegments
     * @param b      zweiter Endpunkt des Kapselsegments
     * @param radius Kapselradius, nicht negativ
     * @return Parameter des Eintrittspunkts, oder {@code NaN} bei keinem Treffer
     */
    public static double rayCapsule(Vec3 origin, Vec3 dir, Vec3 a, Vec3 b, double radius) {
        Vec3 ba = b.sub(a);
        Vec3 oa = origin.sub(a);
        double baba = ba.dot(ba);
        double bard = ba.dot(dir);
        double baoa = ba.dot(oa);
        double rdoa = dir.dot(oa);
        double oaoa = oa.dot(oa);
        double qa = baba - bard * bard;
        double r2 = radius * radius;
        if (qa > 1e-300) {
            double qb = baba * rdoa - baoa * bard;
            double qc = baba * oaoa - baoa * baoa - r2 * baba;
            double h = qb * qb - qa * qc;
            if (h >= 0.0) {
                double t = (-qb - Math.sqrt(h)) / qa;
                double y = baoa + t * bard;
                if (t >= 0.0 && y > 0.0 && y < baba) {
                    return t;
                }
            }
        }
        double tA = sphereHit(origin, dir, a, r2);
        if (!Double.isNaN(tA) && axisParam(origin, dir, a, ba, tA) > 0.0) {
            tA = NO_HIT;
        }
        double tB = sphereHit(origin, dir, b, r2);
        if (!Double.isNaN(tB) && axisParam(origin, dir, a, ba, tB) < baba) {
            tB = NO_HIT;
        }
        return minValid(minValid(NO_HIT, tA), tB);
    }

    /**
     * Kleinster Eintritts-Parameter {@code t ≥ 0} eines Strahls mit einem Torus in der xy-Ebene.
     *
     * @param origin      Strahlursprung
     * @param dir         normierte Strahlrichtung
     * @param majorRadius Hauptradius {@code R}, positiv
     * @param minorRadius Nebenradius {@code r}, positiv und kleiner als {@code R}
     * @return Parameter des ersten Schnittpunkts, oder {@code NaN} bei keinem Treffer
     */
    public static double rayTorus(Vec3 origin, Vec3 dir, double majorRadius, double minorRadius) {
        double ox = origin.x();
        double oy = origin.y();
        double dx = dir.x();
        double dy = dir.y();
        double rr = majorRadius * majorRadius;
        double c = origin.dot(origin) + rr - minorRadius * minorRadius;
        double b = 2.0 * origin.dot(dir);
        double q2 = dx * dx + dy * dy;
        double q1 = 2.0 * (ox * dx + oy * dy);
        double q0 = ox * ox + oy * oy;
        double[] quartic = {
            c * c - 4.0 * rr * q0,
            2.0 * b * c - 4.0 * rr * q1,
            b * b + 2.0 * c - 4.0 * rr * q2,
            2.0 * b,
            1.0,
        };
        double best = NO_HIT;
        for (double t : realRoots(quartic)) {
            best = minValid(best, t);
        }
        return best;
    }

    /**
     * Nächster Punkt auf einem Segment zu einem Aufpunkt.
     *
     * @param p Aufpunkt
     * @param a erster Endpunkt
     * @param b zweiter Endpunkt
     * @return Punkt auf {@code [a, b]}, der {@code p} am nächsten liegt
     */
    public static Vec3 closestPointOnSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.sub(a);
        double len2 = ab.dot(ab);
        if (len2 <= 0.0) {
            return a;
        }
        double s = p.sub(a).dot(ab) / len2;
        s = Math.max(0.0, Math.min(1.0, s));
        return a.addScaled(ab, s);
    }

    /** Position des Trefferpunkts entlang der Kapselachse in Einheiten von {@code |ba|²} (Kappe A bei ≤ 0). */
    private static double axisParam(Vec3 origin, Vec3 dir, Vec3 a, Vec3 ba, double t) {
        return ba.dot(origin.addScaled(dir, t).sub(a));
    }

    private static double sphereHit(Vec3 origin, Vec3 dir, Vec3 center, double r2) {
        Vec3 oc = origin.sub(center);
        double b = oc.dot(dir);
        double c = oc.dot(oc) - r2;
        double h = b * b - c;
        if (h < 0.0) {
            return NO_HIT;
        }
        double t = -b - Math.sqrt(h);
        return t >= 0.0 ? t : NO_HIT;
    }

    private static double minValid(double current, double candidate) {
        if (Double.isNaN(candidate) || candidate < 0.0) {
            return current;
        }
        return Double.isNaN(current) || candidate < current ? candidate : current;
    }

    /** Reelle Nullstellen eines Polynoms {@code Σ c[i] t^i}, aufsteigend sortiert, ohne Duplikate. */
    static double[] realRoots(double[] coeffs) {
        int deg = coeffs.length - 1;
        while (deg > 0 && coeffs[deg] == 0.0) {
            deg--;
        }
        if (deg <= 0) {
            return new double[0];
        }
        if (deg == 1) {
            return new double[] {-coeffs[0] / coeffs[1]};
        }
        double[] derivative = new double[deg];
        for (int i = 1; i <= deg; i++) {
            derivative[i - 1] = i * coeffs[i];
        }
        double[] critical = realRoots(derivative);
        double lead = Math.abs(coeffs[deg]);
        double bound = 1.0;
        for (int i = 0; i < deg; i++) {
            bound = Math.max(bound, 1.0 + Math.abs(coeffs[i]) / lead);
        }
        double[] knots = new double[critical.length + 2];
        knots[0] = -bound;
        System.arraycopy(critical, 0, knots, 1, critical.length);
        knots[knots.length - 1] = bound;
        double[] roots = new double[knots.length];
        int count = 0;
        for (int k = 0; k + 1 < knots.length; k++) {
            double lo = knots[k];
            double hi = knots[k + 1];
            double flo = evaluate(coeffs, lo);
            double fhi = evaluate(coeffs, hi);
            if (flo == 0.0) {
                roots[count++] = lo;
            } else if (flo * fhi < 0.0) {
                roots[count++] = bisect(coeffs, lo, hi, flo);
            }
        }
        if (count > 0 && evaluate(coeffs, knots[knots.length - 1]) == 0.0) {
            roots[count++] = knots[knots.length - 1];
        }
        double[] out = Arrays.copyOf(roots, count);
        Arrays.sort(out);
        return out;
    }

    private static double bisect(double[] coeffs, double lo, double hi, double flo) {
        double a = lo;
        double b = hi;
        double fa = flo;
        for (int i = 0; i < 200; i++) {
            double mid = 0.5 * (a + b);
            double fm = evaluate(coeffs, mid);
            if (fm == 0.0 || b - a < 1e-15 * Math.max(1.0, Math.abs(mid))) {
                return mid;
            }
            if (fa * fm < 0.0) {
                b = mid;
            } else {
                a = mid;
                fa = fm;
            }
        }
        return 0.5 * (a + b);
    }

    private static double evaluate(double[] coeffs, double t) {
        double r = 0.0;
        for (int i = coeffs.length - 1; i >= 0; i--) {
            r = r * t + coeffs[i];
        }
        return r;
    }
}
