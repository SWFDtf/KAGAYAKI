package de.swfdtf.math;

/**
 * 2D-SDF-Primitiv-Algebra mit exakten Distanzfunktionen und Boolean-CSG ({@code #1444}).
 *
 * <p>Primitive ({@link Circle}, {@link Box}, {@link Capsule}, {@link Polygon}, {@link QuadBezier}) liefern
 * exakte euklidische Distanzen (außen positiv, innen negativ); Operatoren ({@link Union}, {@link SmoothUnion},
 * {@link Subtraction}, {@link Intersection}, {@link Morph}) setzen sie zu Bäumen zusammen. Harte Booleans
 * ({@code min}/{@code max}) erhalten die Nullstellenmenge exakt: auf jedem Kontur-Schnittpunkt zweier Formen ist
 * die kombinierte Distanz {@code 0}. Die Auswertung ist rekursiv und allokationsfrei; alle Knoten sind
 * unveränderlich und threadsicher.</p>
 *
 * <p>Eine Szene ist die Vereinigung ihrer Wurzelformen.</p>
 */
public final class SdfScene2D {

    private final Shape[] shapes;

    /**
     * Erzeugt eine Szene als Vereinigung der übergebenen Formen.
     *
     * @param shapes mindestens eine Form; das Array wird kopiert
     * @throws IllegalArgumentException wenn keine Form übergeben wird
     */
    public SdfScene2D(Shape... shapes) {
        if (shapes == null || shapes.length == 0) {
            throw new IllegalArgumentException("Szene braucht mindestens eine Form");
        }
        this.shapes = shapes.clone();
    }

    /**
     * Wertet die Szenen-Distanz (harte Vereinigung aller Wurzelformen) aus.
     *
     * @param x Punkt x
     * @param y Punkt y
     * @return vorzeichenbehaftete Distanz
     */
    public double distance(double x, double y) {
        double d = Double.POSITIVE_INFINITY;
        for (Shape s : shapes) {
            d = Math.min(d, s.distance(x, y));
        }
        return d;
    }

    /**
     * Polynomielles (quadratisches) Smooth-Minimum nach Quílez; identisch mit {@code min(a, b)} für
     * {@code |a - b| >= k}.
     *
     * @param a erste Distanz
     * @param b zweite Distanz
     * @param k Glättungsbreite ({@code > 0})
     * @return geglättetes Minimum
     */
    public static double smoothMin(double a, double b, double k) {
        double h = Math.max(k - Math.abs(a - b), 0.0) / k;
        return Math.min(a, b) - h * h * k * 0.25;
    }

    /** Knoten eines SDF-Baums. */
    public sealed interface Shape permits Circle, Box, Capsule, Polygon, QuadBezier,
            Union, SmoothUnion, Subtraction, Intersection, Morph {

        /**
         * Wertet die vorzeichenbehaftete Distanz aus.
         *
         * @param x Punkt x
         * @param y Punkt y
         * @return Distanz (außen positiv, innen negativ)
         */
        double distance(double x, double y);
    }

    /**
     * Kreis.
     *
     * @param cx     Mittelpunkt x
     * @param cy     Mittelpunkt y
     * @param radius Radius
     */
    public record Circle(double cx, double cy, double radius) implements Shape {
        @Override
        public double distance(double x, double y) {
            return Math.hypot(x - cx, y - cy) - radius;
        }
    }

    /**
     * Achsenparallele Box.
     *
     * @param cx         Mittelpunkt x
     * @param cy         Mittelpunkt y
     * @param halfWidth  halbe Breite
     * @param halfHeight halbe Höhe
     */
    public record Box(double cx, double cy, double halfWidth, double halfHeight) implements Shape {
        @Override
        public double distance(double x, double y) {
            double dx = Math.abs(x - cx) - halfWidth;
            double dy = Math.abs(y - cy) - halfHeight;
            double ox = Math.max(dx, 0.0);
            double oy = Math.max(dy, 0.0);
            return Math.hypot(ox, oy) + Math.min(Math.max(dx, dy), 0.0);
        }
    }

    /**
     * Kapsel (Strecke mit Radius).
     *
     * @param ax     Startpunkt x
     * @param ay     Startpunkt y
     * @param bx     Endpunkt x
     * @param by     Endpunkt y
     * @param radius Radius
     */
    public record Capsule(double ax, double ay, double bx, double by, double radius) implements Shape {
        @Override
        public double distance(double x, double y) {
            return segmentDistance(x, y, ax, ay, bx, by) - radius;
        }
    }

    /**
     * Einfaches (nicht selbstüberschneidendes) Polygon; Vorzeichen per Even-Odd-Regel.
     */
    public static final class Polygon implements Shape {

        private final double[] vertices;

        /**
         * Erzeugt ein Polygon.
         *
         * @param vertices Eckpunkte verschränkt {@code x0, y0, x1, y1, …} (mindestens drei); wird kopiert
         * @throws IllegalArgumentException bei weniger als drei Eckpunkten
         */
        public Polygon(double... vertices) {
            if (vertices == null || vertices.length < 6 || vertices.length % 2 != 0) {
                throw new IllegalArgumentException("Polygon braucht mindestens drei Eckpunkte");
            }
            this.vertices = vertices.clone();
        }

        /**
         * Liefert die Anzahl der Eckpunkte.
         *
         * @return Eckpunktanzahl
         */
        public int vertexCount() {
            return vertices.length / 2;
        }

        @Override
        public double distance(double x, double y) {
            int n = vertices.length / 2;
            double best = Double.POSITIVE_INFINITY;
            boolean inside = false;
            for (int i = 0, j = n - 1; i < n; j = i++) {
                double vix = vertices[2 * i];
                double viy = vertices[2 * i + 1];
                double vjx = vertices[2 * j];
                double vjy = vertices[2 * j + 1];
                best = Math.min(best, segmentDistance(x, y, vix, viy, vjx, vjy));
                if ((viy > y) != (vjy > y) && x < (vjx - vix) * (y - viy) / (vjy - viy) + vix) {
                    inside = !inside;
                }
            }
            return inside ? -best : best;
        }
    }

    /**
     * Quadratische Bézier-Kurve als Strich mit halber Strichbreite {@code thickness} (exakte Distanz über die
     * analytische Lösung der kubischen Nächster-Punkt-Gleichung, Cardano/trigonometrisch).
     *
     * @param ax        Startpunkt x
     * @param ay        Startpunkt y
     * @param bx        Kontrollpunkt x
     * @param by        Kontrollpunkt y
     * @param cx        Endpunkt x
     * @param cy        Endpunkt y
     * @param thickness halbe Strichbreite ({@code 0} = reine Kurve, Distanz ungesigned)
     */
    public record QuadBezier(double ax, double ay, double bx, double by, double cx, double cy, double thickness)
            implements Shape {
        @Override
        public double distance(double x, double y) {
            return bezierDistance(x, y, ax, ay, bx, by, cx, cy) - thickness;
        }
    }

    /**
     * Harte Vereinigung {@code min(a, b)}.
     *
     * @param a erste Form
     * @param b zweite Form
     */
    public record Union(Shape a, Shape b) implements Shape {
        @Override
        public double distance(double x, double y) {
            return Math.min(a.distance(x, y), b.distance(x, y));
        }
    }

    /**
     * Weiche Vereinigung über {@link SdfScene2D#smoothMin(double, double, double)}.
     *
     * @param a erste Form
     * @param b zweite Form
     * @param k Glättungsbreite ({@code > 0})
     */
    public record SmoothUnion(Shape a, Shape b, double k) implements Shape {
        @Override
        public double distance(double x, double y) {
            return smoothMin(a.distance(x, y), b.distance(x, y), k);
        }
    }

    /**
     * Subtraktion {@code a \ b = max(a, -b)}.
     *
     * @param a Ausgangsform
     * @param b abgezogene Form
     */
    public record Subtraction(Shape a, Shape b) implements Shape {
        @Override
        public double distance(double x, double y) {
            return Math.max(a.distance(x, y), -b.distance(x, y));
        }
    }

    /**
     * Schnitt {@code max(a, b)}.
     *
     * @param a erste Form
     * @param b zweite Form
     */
    public record Intersection(Shape a, Shape b) implements Shape {
        @Override
        public double distance(double x, double y) {
            return Math.max(a.distance(x, y), b.distance(x, y));
        }
    }

    /**
     * Morphing {@code (1 - t) · a + t · b}.
     *
     * @param a Ausgangsform
     * @param b Zielform
     * @param t Mischfaktor in {@code [0, 1]}
     */
    public record Morph(Shape a, Shape b, double t) implements Shape {
        @Override
        public double distance(double x, double y) {
            return (1.0 - t) * a.distance(x, y) + t * b.distance(x, y);
        }
    }

    // --- exakte Kerne ---

    static double segmentDistance(double px, double py, double ax, double ay, double bx, double by) {
        double ex = bx - ax;
        double ey = by - ay;
        double wx = px - ax;
        double wy = py - ay;
        double ee = ex * ex + ey * ey;
        double h = ee > 0.0 ? Math.min(Math.max((wx * ex + wy * ey) / ee, 0.0), 1.0) : 0.0;
        return Math.hypot(wx - ex * h, wy - ey * h);
    }

    static double bezierDistance(double px, double py, double ax, double ay, double bx, double by,
                                 double cx, double cy) {
        // B(t) = A + 2 t a + t^2 b mit a = B - A, b = A - 2B + C.
        double aX = bx - ax;
        double aY = by - ay;
        double bX = ax - 2.0 * bx + cx;
        double bY = ay - 2.0 * by + cy;
        double bb = bX * bX + bY * bY;
        if (bb < 1e-24) {
            return segmentDistance(px, py, ax, ay, cx, cy);
        }
        double dX = ax - px;
        double dY = ay - py;
        double kk = 1.0 / bb;
        double kx = kk * (aX * bX + aY * bY);
        double ky = kk * (2.0 * (aX * aX + aY * aY) + (dX * bX + dY * bY)) / 3.0;
        double kz = kk * (dX * aX + dY * aY);
        double p = ky - kx * kx;
        double q = kx * (2.0 * kx * kx - 3.0 * ky) + kz;
        double h = q * q + 4.0 * p * p * p;
        double best;
        if (h >= 0.0) {
            double sh = Math.sqrt(h);
            double t = Math.cbrt(0.5 * (sh - q)) + Math.cbrt(0.5 * (-sh - q)) - kx;
            best = bezierSq(px, py, ax, ay, aX, aY, bX, bY, refine(px, py, ax, ay, aX, aY, bX, bY, t));
        } else {
            double z = Math.sqrt(-p);
            double arg = Math.max(-1.0, Math.min(1.0, q / (p * z * 2.0)));
            double v = Math.acos(arg) / 3.0;
            double m = Math.cos(v);
            double n = Math.sin(v) * Math.sqrt(3.0);
            double t0 = (m + m) * z - kx;
            double t1 = (-n - m) * z - kx;
            double t2 = (n - m) * z - kx;
            best = Math.min(bezierSq(px, py, ax, ay, aX, aY, bX, bY, refine(px, py, ax, ay, aX, aY, bX, bY, t0)),
                    bezierSq(px, py, ax, ay, aX, aY, bX, bY, refine(px, py, ax, ay, aX, aY, bX, bY, t1)));
            best = Math.min(best, bezierSq(px, py, ax, ay, aX, aY, bX, bY, refine(px, py, ax, ay, aX, aY, bX, bY, t2)));
        }
        return Math.sqrt(best);
    }

    /** Zwei Newton-Schritte auf {@code (B(t) - p) · B'(t) = 0}, begrenzt auf {@code [0, 1]}. */
    private static double refine(double px, double py, double ax, double ay, double aX, double aY,
                                 double bX, double bY, double t) {
        t = Math.min(Math.max(t, 0.0), 1.0);
        for (int i = 0; i < 2; i++) {
            double ex = ax + t * (2.0 * aX + t * bX) - px;
            double ey = ay + t * (2.0 * aY + t * bY) - py;
            double tx = 2.0 * (aX + t * bX);
            double ty = 2.0 * (aY + t * bY);
            double f = ex * tx + ey * ty;
            double df = tx * tx + ty * ty + 2.0 * (ex * bX + ey * bY);
            if (df <= 0.0) {
                break;
            }
            t = Math.min(Math.max(t - f / df, 0.0), 1.0);
        }
        return t;
    }

    private static double bezierSq(double px, double py, double ax, double ay, double aX, double aY,
                                   double bX, double bY, double t) {
        double ex = ax + t * (2.0 * aX + t * bX) - px;
        double ey = ay + t * (2.0 * aY + t * bY) - py;
        return ex * ex + ey * ey;
    }
}
