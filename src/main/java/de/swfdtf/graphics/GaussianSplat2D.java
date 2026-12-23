package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Anisotroper 2D-Gauß-Splat-Datensatz ({@code #1609}). Jeder Splat ist eine gedrehte Gauß-Ellipse mit Mittelpunkt,
 * Halbachsen, Drehwinkel, Tiefe und Deckkraft. Die Klasse bietet Gewichtsauswertung, Tiefensortierung nach hinten
 * vorne und eine Rückwärts-Komposition an einem Pixel. Ein GPU-Renderer ist nicht enthalten.
 */
public final class GaussianSplat2D {

    private final double[] x;
    private final double[] y;
    private final double[] sigmaMajor;
    private final double[] sigmaMinor;
    private final double[] angle;
    private final double[] depth;
    private final double[] opacity;

    /**
     * Erstellt einen leeren Datensatz mit fester Splat-Anzahl.
     *
     * @param count Anzahl Splats (> 0)
     * @throws IllegalArgumentException bei einer Anzahl &lt;= 0
     */
    public GaussianSplat2D(int count) {
        if (count <= 0) {
            throw new IllegalArgumentException("count muss > 0 sein");
        }
        x = new double[count];
        y = new double[count];
        sigmaMajor = new double[count];
        sigmaMinor = new double[count];
        angle = new double[count];
        depth = new double[count];
        opacity = new double[count];
    }

    /**
     * Setzt die Eigenschaften eines Splats.
     *
     * @param index Index des Splats
     * @param cx Mittelpunkt x
     * @param cy Mittelpunkt y
     * @param sMajor Standardabweichung entlang der Hauptachse (> 0)
     * @param sMinor Standardabweichung entlang der Nebenachse (> 0)
     * @param rotation Drehwinkel der Hauptachse in Radiant
     * @param z Tiefe, größere Werte liegen weiter hinten
     * @param alpha Deckkraft in [0, 1]
     * @throws IllegalArgumentException bei ungültigen Achsen oder Deckkraft
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public void set(int index, double cx, double cy, double sMajor, double sMinor, double rotation, double z,
            double alpha) {
        if (!(sMajor > 0) || !(sMinor > 0)) {
            throw new IllegalArgumentException("Standardabweichungen müssen > 0 sein");
        }
        if (!(alpha >= 0 && alpha <= 1)) {
            throw new IllegalArgumentException("Deckkraft muss in [0, 1] liegen");
        }
        x[index] = cx;
        y[index] = cy;
        sigmaMajor[index] = sMajor;
        sigmaMinor[index] = sMinor;
        angle[index] = rotation;
        depth[index] = z;
        opacity[index] = alpha;
    }

    /**
     * Anzahl Splats.
     *
     * @return Anzahl
     */
    public int count() {
        return x.length;
    }

    /**
     * Gauß-Gewicht eines Splats an einem Punkt, im Bereich (0, 1], 1 im Mittelpunkt.
     *
     * @param index Index des Splats
     * @param px Punkt x
     * @param py Punkt y
     * @return Gewicht des Splats am Punkt
     */
    public double weightAt(int index, double px, double py) {
        double dx = px - x[index];
        double dy = py - y[index];
        double cos = Math.cos(angle[index]);
        double sin = Math.sin(angle[index]);
        double u = dx * cos + dy * sin;
        double v = -dx * sin + dy * cos;
        double a = u / sigmaMajor[index];
        double b = v / sigmaMinor[index];
        return Math.exp(-0.5 * (a * a + b * b));
    }

    /**
     * Indizes aller Splats, sortiert von hinten nach vorne (größte Tiefe zuerst).
     *
     * @return sortierte Indizes, neues Array
     */
    public int[] sortedBackToFront() {
        Integer[] order = new Integer[x.length];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        Arrays.sort(order, (a, b) -> Double.compare(depth[b], depth[a]));
        int[] result = new int[order.length];
        for (int i = 0; i < order.length; i++) {
            result[i] = order[i];
        }
        return result;
    }

    /**
     * Komponiert alle Splats an einem Pixel nach dem Over-Operator, von hinten nach vorne.
     *
     * @param px Pixel x
     * @param py Pixel y
     * @return akkumulierte Deckkraft in [0, 1]
     */
    public double compositeAt(double px, double py) {
        double result = 0;
        for (int index : sortedBackToFront()) {
            double a = opacity[index] * weightAt(index, px, py);
            result = a + (1 - a) * result;
        }
        return result;
    }
}
