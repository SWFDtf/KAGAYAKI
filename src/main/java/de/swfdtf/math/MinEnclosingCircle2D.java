package de.swfdtf.math;

/**
 * Minimaler umschließender Kreis nach Welzl in erwartet linearer Zeit ({@code #1156}).
 *
 * <p>Die Eingabe wird per deterministischem Fisher-Yates mit Seed gemischt; damit ist das Ergebnis reproduzierbar.
 * Der Kreis ist durch höchstens drei Randpunkte bestimmt.</p>
 */
public final class MinEnclosingCircle2D {

    /**
     * Umschließender Kreis.
     *
     * @param cx Mittelpunkt x
     * @param cy Mittelpunkt y
     * @param r  Radius
     */
    public record Circle(double cx, double cy, double r) {
    }

    private static final double EPS = 1e-9;

    private MinEnclosingCircle2D() {
    }

    /**
     * Berechnet den minimalen umschließenden Kreis.
     *
     * @param xy   Punkte als {@code x0, y0, …} (mindestens ein Punkt)
     * @param seed Seed für die Mischreihenfolge
     * @return Kreis
     * @throws IllegalArgumentException bei leerer oder ungerader Eingabe
     */
    public static Circle of(double[] xy, long seed) {
        if (xy.length == 0 || xy.length % 2 != 0) {
            throw new IllegalArgumentException("need at least one x,y point");
        }
        double[] p = xy.clone();
        int n = p.length / 2;
        SplitMix64 rng = new SplitMix64(seed);
        for (int i = n - 1; i > 0; i--) {
            int j = (int) Math.floorMod(rng.nextLong(), (long) i + 1L);
            swap(p, i, j);
        }
        Circle c = new Circle(p[0], p[1], 0.0);
        for (int i = 1; i < n; i++) {
            if (!contains(c, p[2 * i], p[2 * i + 1])) {
                c = new Circle(p[2 * i], p[2 * i + 1], 0.0);
                for (int j = 0; j < i; j++) {
                    if (!contains(c, p[2 * j], p[2 * j + 1])) {
                        c = diameter(p[2 * i], p[2 * i + 1], p[2 * j], p[2 * j + 1]);
                        for (int k = 0; k < j; k++) {
                            if (!contains(c, p[2 * k], p[2 * k + 1])) {
                                c = circumcircle(p[2 * i], p[2 * i + 1], p[2 * j], p[2 * j + 1],
                                        p[2 * k], p[2 * k + 1]);
                            }
                        }
                    }
                }
            }
        }
        return c;
    }

    private static boolean contains(Circle c, double x, double y) {
        return Math.hypot(x - c.cx(), y - c.cy()) <= c.r() + EPS * Math.max(1.0, c.r());
    }

    private static Circle diameter(double ax, double ay, double bx, double by) {
        double cx = 0.5 * (ax + bx);
        double cy = 0.5 * (ay + by);
        return new Circle(cx, cy, Math.hypot(ax - cx, ay - cy));
    }

    private static Circle circumcircle(double ax, double ay, double bx, double by, double cx, double cy) {
        double d = 2.0 * (ax * (by - cy) + bx * (cy - ay) + cx * (ay - by));
        if (Math.abs(d) < 1e-300) {
            Circle ab = diameter(ax, ay, bx, by);
            Circle ac = diameter(ax, ay, cx, cy);
            return ab.r() >= ac.r() ? ab : ac;
        }
        double a2 = ax * ax + ay * ay;
        double b2 = bx * bx + by * by;
        double c2 = cx * cx + cy * cy;
        double ux = (a2 * (by - cy) + b2 * (cy - ay) + c2 * (ay - by)) / d;
        double uy = (a2 * (cx - bx) + b2 * (ax - cx) + c2 * (bx - ax)) / d;
        return new Circle(ux, uy, Math.hypot(ax - ux, ay - uy));
    }

    private static void swap(double[] p, int i, int j) {
        double tx = p[2 * i];
        double ty = p[2 * i + 1];
        p[2 * i] = p[2 * j];
        p[2 * i + 1] = p[2 * j + 1];
        p[2 * j] = tx;
        p[2 * j + 1] = ty;
    }
}
