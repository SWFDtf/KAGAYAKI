package de.swfdtf.math;

/**
 * Zentripetale Catmull-Rom- und kubische Hermite-Splines in 2D ({@code #1041}).
 *
 * <p>Die Knotenabstände folgen {@code t(i+1) - t(i) = |P(i+1) - P(i)|^alpha}; mit {@code alpha = 0.5}
 * (zentripetal, Yuksel et al. 2011) entstehen bei ungleichen Punktabständen weder Schleifen noch Spitzen.
 * Intern wird jede Spanne als kubisches Hermite-Segment im <em>globalen</em> Knotenparameter {@code u}
 * ausgewertet; die Tangente eines Stützpunktes ist die Barry-Goldman-äquivalente Ableitung</p>
 * <pre>
 * m(i) = (P(i) - P(i-1)) / d(i-1) - (P(i+1) - P(i-1)) / (d(i-1) + d(i)) + (P(i+1) - P(i)) / d(i)
 * </pre>
 * <p>Benachbarte Segmente teilen Position und Tangente am gemeinsamen Knoten, die Kurve ist daher in
 * {@code u} stetig differenzierbar (C1). An den Enden wird ein gespiegelter Phantompunkt angenommen, was die
 * Sehnentangente {@code (P1 - P0) / d0} ergibt.</p>
 *
 * <p>Auswertungen sind allokationsfrei (Ergebnisse werden in übergebene Arrays geschrieben); Instanzen sind
 * unveränderlich und threadsicher.</p>
 */
public final class CentripetalSpline2D {

    /** Exponent der zentripetalen Parametrisierung. */
    public static final double CENTRIPETAL_ALPHA = 0.5;

    private static final int DIM = 2;

    private final double[] points;
    private final double[] knots;
    private final double[] tangents;

    private CentripetalSpline2D(double[] points, double[] knots, double[] tangents) {
        this.points = points;
        this.knots = knots;
        this.tangents = tangents;
    }

    /**
     * Erzeugt einen zentripetalen Catmull-Rom-Spline ({@code alpha = 0.5}).
     *
     * @param points Stützpunkte verschränkt {@code x0, y0, x1, y1, …} (mindestens zwei, aufeinanderfolgende
     *               Punkte paarweise verschieden); wird kopiert
     * @return neuer Spline
     * @throws IllegalArgumentException bei zu wenigen oder zusammenfallenden Punkten
     */
    public static CentripetalSpline2D catmullRom(double[] points) {
        return catmullRom(points, CENTRIPETAL_ALPHA);
    }

    /**
     * Erzeugt einen Catmull-Rom-Spline mit frei wählbarem Parametrisierungsexponenten
     * ({@code 0} = uniform, {@code 0.5} = zentripetal, {@code 1} = chordal).
     *
     * @param points Stützpunkte verschränkt {@code x0, y0, x1, y1, …}; wird kopiert
     * @param alpha  Exponent im Bereich {@code [0, 1]}
     * @return neuer Spline
     * @throws IllegalArgumentException bei ungültigen Punkten oder Exponenten
     */
    public static CentripetalSpline2D catmullRom(double[] points, double alpha) {
        double[] pts = checkedCopy(points, DIM);
        double[] knots = new double[pts.length / DIM];
        centripetalKnots(pts, DIM, alpha, knots);
        double[] tangents = new double[pts.length];
        catmullRomTangents(pts, DIM, knots, tangents);
        return new CentripetalSpline2D(pts, knots, tangents);
    }

    /**
     * Erzeugt einen kubischen Hermite-Spline mit expliziten Tangenten und uniformen Knoten {@code 0, 1, …, n-1}.
     *
     * @param points   Stützpunkte verschränkt {@code x0, y0, …}; wird kopiert
     * @param tangents Tangenten (Ableitung nach {@code u}) verschränkt, gleiche Länge wie {@code points}
     * @return neuer Spline
     * @throws IllegalArgumentException bei ungültigen Arrays
     */
    public static CentripetalSpline2D hermite(double[] points, double[] tangents) {
        double[] pts = checkedCopy(points, DIM);
        if (tangents == null || tangents.length != pts.length) {
            throw new IllegalArgumentException("Tangenten müssen dieselbe Länge wie die Punkte haben");
        }
        double[] knots = new double[pts.length / DIM];
        for (int i = 0; i < knots.length; i++) {
            knots[i] = i;
        }
        return new CentripetalSpline2D(pts, knots, tangents.clone());
    }

    /**
     * Liefert die Anzahl der Stützpunkte.
     *
     * @return Punktanzahl
     */
    public int pointCount() {
        return knots.length;
    }

    /**
     * Liefert den Knotenwert eines Stützpunktes.
     *
     * @param index Punktindex
     * @return Knotenparameter {@code u}
     */
    public double knot(int index) {
        return knots[index];
    }

    /**
     * Liefert den Anfang des Parameterbereichs.
     *
     * @return {@code u} des ersten Stützpunktes ({@code 0})
     */
    public double domainStart() {
        return knots[0];
    }

    /**
     * Liefert das Ende des Parameterbereichs.
     *
     * @return {@code u} des letzten Stützpunktes
     */
    public double domainEnd() {
        return knots[knots.length - 1];
    }

    /**
     * Wertet die Kurvenposition aus.
     *
     * @param u   globaler Parameter (wird auf den Definitionsbereich begrenzt)
     * @param out Zielarray mit mindestens zwei Einträgen
     * @return {@code out}
     */
    public double[] point(double u, double[] out) {
        int seg = segmentOf(knots, u);
        out[0] = component(points, tangents, knots, DIM, seg, u, 0, false);
        out[1] = component(points, tangents, knots, DIM, seg, u, 1, false);
        return out;
    }

    /**
     * Wertet die erste Ableitung nach {@code u} aus.
     *
     * @param u   globaler Parameter
     * @param out Zielarray mit mindestens zwei Einträgen
     * @return {@code out}
     */
    public double[] derivative(double u, double[] out) {
        int seg = segmentOf(knots, u);
        out[0] = component(points, tangents, knots, DIM, seg, u, 0, true);
        out[1] = component(points, tangents, knots, DIM, seg, u, 1, true);
        return out;
    }

    /**
     * Liefert die Bahngeschwindigkeit {@code |dP/du|} (Integrand der Bogenlänge).
     *
     * @param u globaler Parameter
     * @return Betrag der Ableitung
     */
    public double speed(double u) {
        int seg = segmentOf(knots, u);
        double dx = component(points, tangents, knots, DIM, seg, u, 0, true);
        double dy = component(points, tangents, knots, DIM, seg, u, 1, true);
        return Math.sqrt(dx * dx + dy * dy);
    }

    /**
     * Wertet ein einzelnes kubisches Hermite-Segment in 2D aus.
     *
     * @param p0x Startpunkt x
     * @param p0y Startpunkt y
     * @param m0x Starttangente x
     * @param m0y Starttangente y
     * @param p1x Endpunkt x
     * @param p1y Endpunkt y
     * @param m1x Endtangente x
     * @param m1y Endtangente y
     * @param t   lokaler Parameter in {@code [0, 1]}
     * @param out Zielarray mit mindestens zwei Einträgen
     * @return {@code out}
     */
    public static double[] hermite(double p0x, double p0y, double m0x, double m0y,
                                   double p1x, double p1y, double m1x, double m1y, double t, double[] out) {
        double t2 = t * t;
        double t3 = t2 * t;
        double h00 = 2.0 * t3 - 3.0 * t2 + 1.0;
        double h10 = t3 - 2.0 * t2 + t;
        double h01 = -2.0 * t3 + 3.0 * t2;
        double h11 = t3 - t2;
        out[0] = h00 * p0x + h10 * m0x + h01 * p1x + h11 * m1x;
        out[1] = h00 * p0y + h10 * m0y + h01 * p1y + h11 * m1y;
        return out;
    }

    // --- gemeinsame, dimensionsunabhängige Kerne (auch von DollySpline genutzt) ---

    static double[] checkedCopy(double[] points, int dim) {
        if (points == null || points.length % dim != 0 || points.length < 2 * dim) {
            throw new IllegalArgumentException("Mindestens zwei " + dim + "D-Punkte erforderlich");
        }
        for (double v : points) {
            if (!Double.isFinite(v)) {
                throw new IllegalArgumentException("Punkte müssen endlich sein");
            }
        }
        return points.clone();
    }

    static void centripetalKnots(double[] pts, int dim, double alpha, double[] knots) {
        if (!(alpha >= 0.0 && alpha <= 1.0)) {
            throw new IllegalArgumentException("alpha muss in [0, 1] liegen: " + alpha);
        }
        knots[0] = 0.0;
        for (int i = 1; i < knots.length; i++) {
            double sq = 0.0;
            for (int d = 0; d < dim; d++) {
                double diff = pts[i * dim + d] - pts[(i - 1) * dim + d];
                sq += diff * diff;
            }
            if (sq == 0.0) {
                throw new IllegalArgumentException("Aufeinanderfolgende Punkte fallen zusammen (Index " + i + ")");
            }
            knots[i] = knots[i - 1] + Math.pow(sq, 0.5 * alpha);
        }
    }

    static void catmullRomTangents(double[] pts, int dim, double[] knots, double[] tangents) {
        int n = knots.length;
        for (int d = 0; d < dim; d++) {
            tangents[d] = (pts[dim + d] - pts[d]) / (knots[1] - knots[0]);
            int last = (n - 1) * dim + d;
            tangents[last] = (pts[last] - pts[last - dim]) / (knots[n - 1] - knots[n - 2]);
        }
        for (int i = 1; i < n - 1; i++) {
            double dPrev = knots[i] - knots[i - 1];
            double dNext = knots[i + 1] - knots[i];
            for (int d = 0; d < dim; d++) {
                double pPrev = pts[(i - 1) * dim + d];
                double p = pts[i * dim + d];
                double pNext = pts[(i + 1) * dim + d];
                tangents[i * dim + d] = (p - pPrev) / dPrev - (pNext - pPrev) / (dPrev + dNext) + (pNext - p) / dNext;
            }
        }
    }

    static int segmentOf(double[] knots, double u) {
        int lo = 0;
        int hi = knots.length - 2;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (knots[mid] <= u) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo;
    }

    static double component(double[] pts, double[] tangents, double[] knots, int dim, int seg, double u,
                            int d, boolean derivative) {
        double k0 = knots[seg];
        double h = knots[seg + 1] - k0;
        double t = (u - k0) / h;
        if (t < 0.0) {
            t = 0.0;
        } else if (t > 1.0) {
            t = 1.0;
        }
        double p0 = pts[seg * dim + d];
        double p1 = pts[(seg + 1) * dim + d];
        double m0 = tangents[seg * dim + d] * h;
        double m1 = tangents[(seg + 1) * dim + d] * h;
        double t2 = t * t;
        if (derivative) {
            double d00 = 6.0 * t2 - 6.0 * t;
            double d10 = 3.0 * t2 - 4.0 * t + 1.0;
            double d11 = 3.0 * t2 - 2.0 * t;
            return (d00 * (p0 - p1) + d10 * m0 + d11 * m1) / h;
        }
        double t3 = t2 * t;
        return (2.0 * t3 - 3.0 * t2 + 1.0) * p0 + (t3 - 2.0 * t2 + t) * m0
                + (-2.0 * t3 + 3.0 * t2) * p1 + (t3 - t2) * m1;
    }
}
