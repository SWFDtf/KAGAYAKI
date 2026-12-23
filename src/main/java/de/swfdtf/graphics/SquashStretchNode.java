package de.swfdtf.graphics;

/**
 * Flächenerhaltender Squash-and-Stretch entlang eines beliebigen Bewegungsvektors ({@code #1488}).
 *
 * <p>Die Matrix ist {@code R(a) * diag(s, 1/s) * R(-a)}; {@code a} ist die Richtung des Bewegungsvektors. Ihre
 * Determinante ist damit {@code 1}, die Fläche jedes Sprites bleibt erhalten.</p>
 */
public final class SquashStretchNode {

    private double axisX = 1.0;
    private double axisY;
    private double stretch = 1.0;

    /** Erzeugt einen unverformten Knoten. */
    public SquashStretchNode() {
    }

    /**
     * Setzt Bewegungsrichtung und Streckfaktor.
     *
     * @param dirX   Bewegungsvektor X (Nullvektor behält die bisherige Richtung)
     * @param dirY   Bewegungsvektor Y
     * @param factor Streckung entlang der Bewegung; {@code > 1} streckt, {@code < 1} staucht
     * @return dieser Knoten
     * @throws IllegalArgumentException bei nicht positivem oder nicht endlichem Faktor
     */
    public SquashStretchNode deform(double dirX, double dirY, double factor) {
        if (!(factor > 0.0) || Double.isInfinite(factor)) {
            throw new IllegalArgumentException("Faktor muss positiv und endlich sein: " + factor);
        }
        double length = Math.hypot(dirX, dirY);
        if (length > 0.0) {
            axisX = dirX / length;
            axisY = dirY / length;
        }
        stretch = factor;
        return this;
    }

    /**
     * Liefert die lineare 2x2-Matrix zeilenweise {@code [m00, m01, m10, m11]}.
     *
     * @return Matrix mit Determinante {@code 1}
     */
    public double[] matrix() {
        double across = 1.0 / stretch;
        double m00 = stretch * axisX * axisX + across * axisY * axisY;
        double m01 = (stretch - across) * axisX * axisY;
        double m11 = stretch * axisY * axisY + across * axisX * axisX;
        return new double[] {m00, m01, m01, m11};
    }

    /**
     * Verformt Eckpunkte um einen Drehpunkt.
     *
     * @param xy     Punkte als {@code x0, y0, x1, y1, ...}
     * @param pivotX Drehpunkt X
     * @param pivotY Drehpunkt Y
     * @return neue Punktliste
     */
    public double[] transform(double[] xy, double pivotX, double pivotY) {
        double[] m = matrix();
        double[] out = new double[xy.length];
        for (int i = 0; i + 1 < xy.length; i += 2) {
            double x = xy[i] - pivotX;
            double y = xy[i + 1] - pivotY;
            out[i] = pivotX + m[0] * x + m[1] * y;
            out[i + 1] = pivotY + m[2] * x + m[3] * y;
        }
        return out;
    }
}
