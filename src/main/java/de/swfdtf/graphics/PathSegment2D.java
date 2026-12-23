package de.swfdtf.graphics;

/**
 * Ein Segment einer 2D-Bahn über dem Parameter {@code u in [0, 1]} ({@code #1077}).
 */
public interface PathSegment2D {

    /**
     * Punkt der Bahn.
     *
     * @param u Parameter in {@code [0, 1]}
     * @return {@code {x, y}}
     */
    double[] point(double u);

    /**
     * Erste Ableitung nach {@code u}.
     *
     * @param u Parameter in {@code [0, 1]}
     * @return {@code {dx, dy}}
     */
    double[] derivative(double u);

    /**
     * Zweite Ableitung nach {@code u}.
     *
     * @param u Parameter in {@code [0, 1]}
     * @return {@code {ddx, ddy}}
     */
    double[] secondDerivative(double u);

    /**
     * Kubisches Bezier-Segment.
     *
     * @param p Kontrollpunkte als {@code x0, y0, ..., x3, y3}
     * @return Segment
     * @throws IllegalArgumentException wenn nicht genau acht Werte übergeben werden
     */
    static PathSegment2D bezier(double... p) {
        if (p.length != 8) {
            throw new IllegalArgumentException("Kubische Bezierkurve braucht vier Punkte");
        }
        return new BSplinePath2D(p, 3, new double[] {0, 0, 0, 0, 1, 1, 1, 1});
    }

    /**
     * Kubisches Hermite-Segment.
     *
     * @param x0  Start X
     * @param y0  Start Y
     * @param mx0 Starttangente X
     * @param my0 Starttangente Y
     * @param x1  Ende X
     * @param y1  Ende Y
     * @param mx1 Endtangente X
     * @param my1 Endtangente Y
     * @return Segment
     */
    static PathSegment2D hermite(double x0, double y0, double mx0, double my0,
                                 double x1, double y1, double mx1, double my1) {
        return bezier(x0, y0, x0 + mx0 / 3.0, y0 + my0 / 3.0, x1 - mx1 / 3.0, y1 - my1 / 3.0, x1, y1);
    }
}
