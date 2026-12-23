package de.swfdtf.graphics;

/**
 * NURBS-Kurve mit rationalen Gewichten, ausgewertet per De-Boor in homogenen Koordinaten ({@code #1132}).
 *
 * <p>Der Parameterbereich ist {@code [start(), end()]}. Kreise, Ellipsen und Parabeln werden exakt dargestellt.</p>
 */
public final class NurbsCurve2D {

    private final int degree;
    private final double[] points;
    private final double[] weights;
    private final double[] knots;

    /**
     * Erzeugt eine Kurve.
     *
     * @param degree  Grad (mindestens 1)
     * @param points  Kontrollpunkte {@code x0, y0, …}
     * @param weights positive Gewichte je Punkt
     * @param knots   nicht fallende Knoten, {@code Punkte + Grad + 1} Stück
     */
    public NurbsCurve2D(int degree, double[] points, double[] weights, double[] knots) {
        int n = weights.length;
        if (degree < 1 || n <= degree || points.length != 2 * n || knots.length != n + degree + 1) {
            throw new IllegalArgumentException("Anzahl von Punkten, Gewichten und Knoten passt nicht");
        }
        for (double w : weights) {
            if (!(w > 0.0)) {
                throw new IllegalArgumentException("Gewichte müssen positiv sein");
            }
        }
        for (int i = 1; i < knots.length; i++) {
            if (knots[i] < knots[i - 1]) {
                throw new IllegalArgumentException("Knoten dürfen nicht fallen");
            }
        }
        this.degree = degree;
        this.points = points.clone();
        this.weights = weights.clone();
        this.knots = knots.clone();
    }

    /**
     * Vollellipse aus sieben Kontrollpunkten (drei 120°-Bögen).
     *
     * @param cx Mittelpunkt X
     * @param cy Mittelpunkt Y
     * @param rx Halbachse X
     * @param ry Halbachse Y
     * @return Kurve über {@code [0, 1]}
     */
    public static NurbsCurve2D ellipse(double cx, double cy, double rx, double ry) {
        double[] p = new double[14];
        double[] w = new double[7];
        for (int i = 0; i < 7; i++) {
            double r = i % 2 == 0 ? 1.0 : 2.0;
            double a = i * Math.PI / 3.0;
            p[2 * i] = cx + rx * r * Math.cos(a);
            p[2 * i + 1] = cy + ry * r * Math.sin(a);
            w[i] = i % 2 == 0 ? 1.0 : 0.5;
        }
        double third = 1.0 / 3.0;
        return new NurbsCurve2D(2, p, w,
                new double[] {0, 0, 0, third, third, 2 * third, 2 * third, 1, 1, 1});
    }

    /**
     * Vollkreis aus sieben Kontrollpunkten.
     *
     * @param cx     Mittelpunkt X
     * @param cy     Mittelpunkt Y
     * @param radius Radius
     * @return Kurve über {@code [0, 1]}
     */
    public static NurbsCurve2D circle(double cx, double cy, double radius) {
        return ellipse(cx, cy, radius, radius);
    }

    /**
     * Parabelbogen (quadratisch, Einheitsgewichte).
     *
     * @param points Start, Tangentenschnittpunkt, Ende als {@code x0, y0, x1, y1, x2, y2}
     * @return Kurve über {@code [0, 1]}
     */
    public static NurbsCurve2D parabola(double[] points) {
        return new NurbsCurve2D(2, points, new double[] {1, 1, 1}, new double[] {0, 0, 0, 1, 1, 1});
    }

    /**
     * Beginn des Parameterbereichs.
     *
     * @return Parameter
     */
    public double start() {
        return knots[degree];
    }

    /**
     * Ende des Parameterbereichs.
     *
     * @return Parameter
     */
    public double end() {
        return knots[weights.length];
    }

    /**
     * Wertet die Kurve aus.
     *
     * @param u Parameter (wird geklemmt)
     * @return {@code {x, y}}
     */
    public double[] point(double u) {
        double t = Math.max(start(), Math.min(end(), u));
        int span = degree;
        while (span < weights.length - 1 && t >= knots[span + 1]) {
            span++;
        }
        double[][] d = new double[degree + 1][3];
        for (int j = 0; j <= degree; j++) {
            int i = span - degree + j;
            d[j][0] = points[2 * i] * weights[i];
            d[j][1] = points[2 * i + 1] * weights[i];
            d[j][2] = weights[i];
        }
        for (int r = 1; r <= degree; r++) {
            for (int j = degree; j >= r; j--) {
                int i = span - degree + j;
                double den = knots[i + degree - r + 1] - knots[i];
                double a = den == 0.0 ? 0.0 : (t - knots[i]) / den;
                for (int c = 0; c < 3; c++) {
                    d[j][c] = (1.0 - a) * d[j - 1][c] + a * d[j][c];
                }
            }
        }
        return new double[] {d[degree][0] / d[degree][2], d[degree][1] / d[degree][2]};
    }
}
