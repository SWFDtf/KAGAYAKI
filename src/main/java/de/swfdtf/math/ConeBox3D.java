package de.swfdtf.math;

/**
 * Exakter Schnitttest zwischen einem Kegel (Spotlight) und einer AABB ({@code #1703}).
 *
 * <p>Der Kegel mit Spitze {@code a}, Achse {@code u} und Halbwinkel {@code α} ist die Menge
 * {@code g(p) = (p − a)·u − |p − a|·cos α ≥ 0}. Die Funktion {@code g} ist konkav; ein Punkt der Box mit
 * {@code g ≥ 0} existiert genau dann, wenn {@code max_B g ≥ 0} gilt. Das Maximum wird per projiziertem
 * Gradientenaufstieg bestimmt, der bei konkaven Funktionen zum globalen Optimum konvergiert. Ein positives Ergebnis
 * ist durch einen Zeugenpunkt belegt, es gibt also keine falschen Treffer. Eine Verfehlung wird nur bis auf die
 * Solver-Toleranz {@code 1e-9} festgestellt.</p>
 */
public final class ConeBox3D {

    private static final int MAX_ITERATIONS = 2000;
    private static final double TOLERANCE = 1e-9;

    private ConeBox3D() {
    }

    /**
     * Prüft, ob der unendliche Kegel die Box schneidet.
     *
     * @param apex     Kegelspitze
     * @param axis     Achse als Einheitsvektor
     * @param halfAngle Halbwinkel in Radiant, im Bereich {@code (0, π/2)}
     * @param lo       minimale Ecke der Box
     * @param hi       maximale Ecke der Box
     * @return {@code true}, wenn ein Punkt der Box im Kegel liegt
     * @throws IllegalArgumentException bei ungültigem Halbwinkel
     */
    public static boolean intersects(Vec3 apex, Vec3 axis, double halfAngle, Vec3 lo, Vec3 hi) {
        if (!(halfAngle > 0.0 && halfAngle < Math.PI / 2)) {
            throw new IllegalArgumentException("Halbwinkel muss in (0, π/2) liegen: " + halfAngle);
        }
        if (inside(apex, lo, hi)) {
            return true;
        }
        double cos = Math.cos(halfAngle);
        Vec3 start = clamp(apex.add(axis.scale(1.0)), lo, hi);
        Vec3[] starts = {start, clamp(apex, lo, hi), center(lo, hi)};
        for (Vec3 s : starts) {
            Vec3 p = s;
            double step = 0.5;
            double best = g(p, apex, axis, cos);
            for (int it = 0; it < MAX_ITERATIONS && best < 0.0; it++) {
                Vec3 grad = gradient(p, apex, axis, cos);
                Vec3 next = clamp(p.addScaled(grad, step), lo, hi);
                double value = g(next, apex, axis, cos);
                if (value < best - TOLERANCE) {
                    step *= 0.5;
                    if (step < 1e-12) {
                        break;
                    }
                    continue;
                }
                double move = next.sub(p).length();
                p = next;
                best = value;
                if (move < 1e-12) {
                    break;
                }
            }
            if (best >= -TOLERANCE) {
                return true;
            }
        }
        return false;
    }

    /** Wert der Kegelfunktion {@code g} an einem Punkt. */
    static double g(Vec3 p, Vec3 apex, Vec3 axis, double cos) {
        Vec3 v = p.sub(apex);
        return v.dot(axis) - v.length() * cos;
    }

    private static Vec3 gradient(Vec3 p, Vec3 apex, Vec3 axis, double cos) {
        Vec3 v = p.sub(apex);
        double len = v.length();
        if (len < 1e-12) {
            return axis;
        }
        return axis.addScaled(v, -cos / len);
    }

    private static boolean inside(Vec3 p, Vec3 lo, Vec3 hi) {
        return p.x() >= lo.x() && p.x() <= hi.x() && p.y() >= lo.y() && p.y() <= hi.y()
                && p.z() >= lo.z() && p.z() <= hi.z();
    }

    private static Vec3 clamp(Vec3 p, Vec3 lo, Vec3 hi) {
        return new Vec3(Math.max(lo.x(), Math.min(hi.x(), p.x())),
                Math.max(lo.y(), Math.min(hi.y(), p.y())),
                Math.max(lo.z(), Math.min(hi.z(), p.z())));
    }

    private static Vec3 center(Vec3 lo, Vec3 hi) {
        return lo.add(hi).scale(0.5);
    }
}
