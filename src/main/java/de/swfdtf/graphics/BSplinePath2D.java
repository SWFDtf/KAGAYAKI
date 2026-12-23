package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Uniforme und nicht-uniforme B-Spline-Bahn ({@code #1076}), ausgewertet mit dem De-Boor-Algorithmus.
 *
 * <p>Grad {@code k}, {@code n} Kontrollpunkte und {@code n + k + 1} nicht fallende Knoten; der gültige Knotenbereich
 * ist {@code [t_k, t_n]}. Bei einfachen inneren Knoten ist ein kubischer Spline C2-stetig. {@link #evaluate} erwartet
 * den Knotenparameter, die Methoden aus {@link PathSegment2D} den normierten Parameter {@code [0, 1]}.</p>
 */
public final class BSplinePath2D implements PathSegment2D {

    private final double[] control;
    private final double[] knots;
    private final int degree;
    private final int count;

    /**
     * Erzeugt eine B-Spline-Bahn.
     *
     * @param controlPoints Kontrollpunkte als {@code x0, y0, ...}
     * @param degree        Grad {@code k >= 0}, kleiner als die Punktanzahl
     * @param knots         {@code n + k + 1} nicht fallende Knoten
     * @throws IllegalArgumentException bei unpassenden Längen oder fallenden Knoten
     */
    public BSplinePath2D(double[] controlPoints, int degree, double[] knots) {
        count = controlPoints.length / 2;
        if (controlPoints.length % 2 != 0 || degree < 0 || count <= degree || knots.length != count + degree + 1) {
            throw new IllegalArgumentException("Erwartet n > k Punkte und n + k + 1 Knoten");
        }
        for (int i = 1; i < knots.length; i++) {
            if (knots[i] < knots[i - 1]) {
                throw new IllegalArgumentException("Knoten dürfen nicht fallen");
            }
        }
        if (!(knots[count] > knots[degree])) {
            throw new IllegalArgumentException("Leerer Knotenbereich");
        }
        this.control = controlPoints.clone();
        this.knots = knots.clone();
        this.degree = degree;
    }

    /**
     * Uniformer B-Spline mit Knoten {@code 0, 1, 2, ...} (berührt die Endpunkte im Allgemeinen nicht).
     *
     * @param controlPoints Kontrollpunkte als {@code x0, y0, ...}
     * @param degree        Grad
     * @return Bahn
     */
    public static BSplinePath2D uniform(double[] controlPoints, int degree) {
        double[] knots = new double[controlPoints.length / 2 + degree + 1];
        for (int i = 0; i < knots.length; i++) {
            knots[i] = i;
        }
        return new BSplinePath2D(controlPoints, degree, knots);
    }

    /**
     * Kleinster gültiger Knotenparameter.
     *
     * @return {@code t_k}
     */
    public double domainStart() {
        return knots[degree];
    }

    /**
     * Größter gültiger Knotenparameter.
     *
     * @return {@code t_n}
     */
    public double domainEnd() {
        return knots[count];
    }

    /**
     * Wertet die Kurve mit dem De-Boor-Algorithmus aus.
     *
     * @param t Knotenparameter, wird auf den Gültigkeitsbereich geklemmt
     * @return {@code {x, y}}
     */
    public double[] evaluate(double t) {
        double u = Math.max(domainStart(), Math.min(domainEnd(), t));
        int span = degree;
        while (span < count - 1 && u >= knots[span + 1]) {
            span++;
        }
        while (span > degree && knots[span] == knots[span + 1]) {
            span--;
        }
        double[] dx = new double[degree + 1];
        double[] dy = new double[degree + 1];
        for (int j = 0; j <= degree; j++) {
            dx[j] = control[2 * (span - degree + j)];
            dy[j] = control[2 * (span - degree + j) + 1];
        }
        for (int r = 1; r <= degree; r++) {
            for (int j = degree; j >= r; j--) {
                int i = span - degree + j;
                double width = knots[i + degree - r + 1] - knots[i];
                double a = width == 0.0 ? 0.0 : (u - knots[i]) / width;
                dx[j] = (1.0 - a) * dx[j - 1] + a * dx[j];
                dy[j] = (1.0 - a) * dy[j - 1] + a * dy[j];
            }
        }
        return new double[] {dx[degree], dy[degree]};
    }

    /** Ableitung nach dem Knotenparameter als B-Spline vom Grad {@code k - 1}. */
    private BSplinePath2D hodograph() {
        double[] q = new double[2 * (count - 1)];
        for (int i = 0; i < count - 1; i++) {
            double width = knots[i + degree + 1] - knots[i + 1];
            double f = width == 0.0 ? 0.0 : degree / width;
            q[2 * i] = f * (control[2 * i + 2] - control[2 * i]);
            q[2 * i + 1] = f * (control[2 * i + 3] - control[2 * i + 1]);
        }
        return new BSplinePath2D(q, degree - 1, Arrays.copyOfRange(knots, 1, knots.length - 1));
    }

    private double toKnot(double u) {
        return domainStart() + u * (domainEnd() - domainStart());
    }

    @Override
    public double[] point(double u) {
        return evaluate(toKnot(u));
    }

    @Override
    public double[] derivative(double u) {
        if (degree == 0) {
            return new double[2];
        }
        double scale = domainEnd() - domainStart();
        double[] d = hodograph().evaluate(toKnot(u));
        return new double[] {d[0] * scale, d[1] * scale};
    }

    @Override
    public double[] secondDerivative(double u) {
        if (degree < 2) {
            return new double[2];
        }
        double scale = domainEnd() - domainStart();
        double[] d = hodograph().hodograph().evaluate(toKnot(u));
        return new double[] {d[0] * scale * scale, d[1] * scale * scale};
    }
}
