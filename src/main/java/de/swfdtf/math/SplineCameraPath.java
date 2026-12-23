package de.swfdtf.math;

/**
 * 2D-Kamerapfad entlang eines zentripetalen Catmull-Rom-Splines mit konstanter Bogenlängen-Geschwindigkeit
 * ({@code #1596}).
 *
 * <p>Der Fortschritt {@code t ∈ [0, 1]} wird linear in Bogenlänge umgerechnet und über {@link ArcLengthTable}
 * auf den Spline-Parameter abgebildet. Dadurch bewegt sich die Kamera bei gleichförmigem {@code t} mit konstanter
 * Pixelgeschwindigkeit, auch wenn die Stützpunkte ungleich verteilt sind. Der Zoomfaktor wird je Stützpunkt
 * vorgegeben und zwischen den Stützpunkten linear über den Spline-Parameter interpoliert.</p>
 */
public final class SplineCameraPath {

    private static final int SUBDIVISIONS = 16;
    private static final int SAMPLES = 4096;

    private final CentripetalSpline2D spline;
    private final ArcLengthTable table;
    private final double[] zoom;

    /**
     * Baut den Pfad.
     *
     * @param points       Stützpunkte {@code [x0, y0, x1, y1, …]}, mindestens zwei, paarweise verschieden
     * @param zoomPerPoint Zoomfaktor je Stützpunkt, alle positiv; Länge gleich der Punktzahl
     * @throws IllegalArgumentException bei ungültigen Längen oder nicht positivem Zoom
     */
    public SplineCameraPath(double[] points, double[] zoomPerPoint) {
        if (zoomPerPoint.length != points.length / 2) {
            throw new IllegalArgumentException("Zoomwerte müssen je Stützpunkt einmal vorhanden sein");
        }
        for (double z : zoomPerPoint) {
            if (!(z > 0)) {
                throw new IllegalArgumentException("Zoom muss positiv sein: " + z);
            }
        }
        this.spline = CentripetalSpline2D.catmullRom(points);
        this.zoom = zoomPerPoint.clone();
        double[] knots = new double[spline.pointCount()];
        for (int i = 0; i < knots.length; i++) {
            knots[i] = spline.knot(i);
        }
        this.table = new ArcLengthTable(spline::speed, knots, SUBDIVISIONS, SAMPLES);
    }

    /**
     * Gesamtlänge des Pfades in Weltkoordinaten.
     *
     * @return Bogenlänge
     */
    public double length() {
        return table.totalLength();
    }

    /**
     * Liefert Position und Zoom bei gleichförmigem Fortschritt.
     *
     * @param t   Fortschritt in {@code [0, 1]}, wird geklemmt
     * @param out Zielarray mit mindestens drei Einträgen oder {@code null}
     * @return Array {@code [x, y, zoom]}
     */
    public double[] at(double t, double[] out) {
        double[] res = out == null ? new double[3] : out;
        double clamped = Math.min(1.0, Math.max(0.0, t));
        double u = table.parameterAt(clamped * table.totalLength());
        double[] p = spline.point(u, new double[2]);
        res[0] = p[0];
        res[1] = p[1];
        res[2] = zoomAt(u);
        return res;
    }

    private double zoomAt(double u) {
        int last = zoom.length - 1;
        for (int i = 0; i < last; i++) {
            double a = spline.knot(i);
            double b = spline.knot(i + 1);
            if (u <= b) {
                double f = b > a ? (u - a) / (b - a) : 0.0;
                return zoom[i] + (zoom[i + 1] - zoom[i]) * Math.min(1.0, Math.max(0.0, f));
            }
        }
        return zoom[last];
    }
}
