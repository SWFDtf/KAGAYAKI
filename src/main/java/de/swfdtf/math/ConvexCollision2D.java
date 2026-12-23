package de.swfdtf.math;

/**
 * Abstand und Durchdringungsvektor zwischen konvexen 2D-Polygonen ({@code #1102}).
 *
 * <p>Die Überlappung wird per Separating-Axis-Test über alle Kantennormalen bestimmt; die Penetrationstiefe ist das
 * Minimum der Achsenüberlappungen, der MTV ist die kürzeste Verschiebung zur Trennung. Der Abstand getrennter Polygone
 * ist das Minimum der Punkt-Strecke-Abstände aller Kanten. Dieses Modul ersetzt die iterativen GJK/EPA-Solver durch
 * dieses exakte Verfahren für konvexe Polygone; eingegeben werden Koordinaten als {@code x0, y0, x1, y1, …}.</p>
 */
public final class ConvexCollision2D {

    /**
     * Durchdringung: Richtung und Tiefe, um die Polygon B verschoben werden muss, um A nur noch zu berühren.
     *
     * @param nx    Einheitsnormale x
     * @param ny    Einheitsnormale y
     * @param depth Tiefe (positiv)
     */
    public record Penetration(double nx, double ny, double depth) {
    }

    private ConvexCollision2D() {
    }

    /**
     * Abstand zweier konvexer Polygone; {@code 0} bei Überlappung oder Berührung.
     *
     * @param a Polygon A
     * @param b Polygon B
     * @return Minimalabstand
     * @throws IllegalArgumentException bei ungültigen Polygonen
     */
    public static double distance(double[] a, double[] b) {
        checkPolygon(a);
        checkPolygon(b);
        if (penetration(a, b) != null) {
            return 0.0;
        }
        double best = Double.POSITIVE_INFINITY;
        best = Math.min(best, edgeDistance(a, b));
        best = Math.min(best, edgeDistance(b, a));
        return best;
    }

    /**
     * Minimaler Durchdringungsvektor (MTV) per Separating-Axis-Test.
     *
     * @param a Polygon A
     * @param b Polygon B
     * @return Durchdringung oder {@code null}, wenn die Polygone getrennt sind
     * @throws IllegalArgumentException bei ungültigen Polygonen
     */
    public static Penetration penetration(double[] a, double[] b) {
        checkPolygon(a);
        checkPolygon(b);
        Penetration best = null;
        for (double[] poly : new double[][] {a, b}) {
            int n = poly.length / 2;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                double ex = poly[2 * j] - poly[2 * i];
                double ey = poly[2 * j + 1] - poly[2 * i + 1];
                double len = Math.hypot(ex, ey);
                if (len == 0.0) {
                    continue;
                }
                double nx = -ey / len;
                double ny = ex / len;
                double[] pa = project(a, nx, ny);
                double[] pb = project(b, nx, ny);
                double pushPlus = pa[1] - pb[0];
                double pushMinus = pb[1] - pa[0];
                if (pushPlus <= 0.0 || pushMinus <= 0.0) {
                    return null;
                }
                Penetration candidate = pushPlus <= pushMinus
                        ? new Penetration(nx, ny, pushPlus)
                        : new Penetration(-nx, -ny, pushMinus);
                if (best == null || candidate.depth() < best.depth()) {
                    best = candidate;
                }
            }
        }
        return best;
    }

    private static double[] project(double[] poly, double nx, double ny) {
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < poly.length; i += 2) {
            double d = poly[i] * nx + poly[i + 1] * ny;
            min = Math.min(min, d);
            max = Math.max(max, d);
        }
        return new double[] {min, max};
    }

    private static double edgeDistance(double[] a, double[] b) {
        double best = Double.POSITIVE_INFINITY;
        int na = a.length / 2;
        int nb = b.length / 2;
        for (int i = 0; i < nb; i++) {
            double px = b[2 * i];
            double py = b[2 * i + 1];
            for (int k = 0; k < na; k++) {
                int l = (k + 1) % na;
                best = Math.min(best, pointSegment(px, py, a[2 * k], a[2 * k + 1], a[2 * l], a[2 * l + 1]));
            }
        }
        return best;
    }

    private static double pointSegment(double px, double py, double ax, double ay, double bx, double by) {
        double dx = bx - ax;
        double dy = by - ay;
        double len2 = dx * dx + dy * dy;
        double t = len2 == 0.0 ? 0.0 : Math.min(1.0, Math.max(0.0, ((px - ax) * dx + (py - ay) * dy) / len2));
        return Math.hypot(px - (ax + t * dx), py - (ay + t * dy));
    }

    private static void checkPolygon(double[] poly) {
        if (poly == null || poly.length < 6 || poly.length % 2 != 0) {
            throw new IllegalArgumentException("polygon needs at least 3 vertices as x,y pairs");
        }
    }
}
