package de.swfdtf.math;

/**
 * Bogenlängen-parametrisierte Kamera-Dolly-Schiene aus zentripetalen Catmull-Rom- oder kubischen
 * Hermite-Segmenten in beliebiger Dimension (typisch 2D oder 3D) ({@code #1643}).
 *
 * <p>Die Schiene besitzt eine {@link ArcLengthTable} mit gleichförmig in der Bogenlänge abgetasteter
 * Umkehrtabelle; {@link #positionAtDistance(double, double[])} liefert daher zu einer Soll-Wegstrecke den
 * Punkt mit exakt dieser zurückgelegten Bogenlänge — unabhängig davon, wie ungleich die Kontrollpunkte verteilt
 * sind. Eine Kamera, deren Soll-Strecke linear in der Zeit wächst, fährt somit ruckfrei mit konstanter
 * Geschwindigkeit.</p>
 *
 * <p>Abfragen sind allokationsfrei; Instanzen sind unveränderlich und threadsicher.</p>
 */
public final class DollySpline {

    /** Standardanzahl gleichförmiger Bogenlängen-Abtastintervalle. */
    public static final int DEFAULT_SAMPLES = 256;

    private static final int SUBDIVISIONS_PER_SEGMENT = 4;

    private final int dim;
    private final double[] points;
    private final double[] knots;
    private final double[] tangents;
    private final ArcLengthTable table;

    private DollySpline(int dim, double[] points, double[] knots, double[] tangents, int samples) {
        this.dim = dim;
        this.points = points;
        this.knots = knots;
        this.tangents = tangents;
        this.table = new ArcLengthTable(this::speedAtParameter, knots, SUBDIVISIONS_PER_SEGMENT, samples);
    }

    /**
     * Erzeugt eine zentripetale Catmull-Rom-Schiene ({@code alpha = 0.5}).
     *
     * @param points    Kontrollpunkte verschränkt (z. B. {@code x0, y0, z0, x1, …}); wird kopiert
     * @param dimension Dimension der Punkte ({@code >= 1})
     * @param samples   Anzahl gleichförmiger Bogenlängen-Abtastintervalle ({@code >= 1})
     * @return neue Schiene
     * @throws IllegalArgumentException bei ungültigen Argumenten
     */
    public static DollySpline catmullRom(double[] points, int dimension, int samples) {
        checkDimension(dimension);
        double[] pts = CentripetalSpline2D.checkedCopy(points, dimension);
        double[] knots = new double[pts.length / dimension];
        CentripetalSpline2D.centripetalKnots(pts, dimension, CentripetalSpline2D.CENTRIPETAL_ALPHA, knots);
        double[] tangents = new double[pts.length];
        CentripetalSpline2D.catmullRomTangents(pts, dimension, knots, tangents);
        return new DollySpline(dimension, pts, knots, tangents, samples);
    }

    /**
     * Erzeugt eine kubische Hermite-Schiene mit expliziten Tangenten und uniformen Knoten {@code 0 … n-1}.
     *
     * @param points    Kontrollpunkte verschränkt; wird kopiert
     * @param tangents  Tangenten (Ableitung nach {@code u}) verschränkt, gleiche Länge wie {@code points}
     * @param dimension Dimension der Punkte ({@code >= 1})
     * @param samples   Anzahl gleichförmiger Bogenlängen-Abtastintervalle ({@code >= 1})
     * @return neue Schiene
     * @throws IllegalArgumentException bei ungültigen Argumenten
     */
    public static DollySpline hermite(double[] points, double[] tangents, int dimension, int samples) {
        checkDimension(dimension);
        double[] pts = CentripetalSpline2D.checkedCopy(points, dimension);
        if (tangents == null || tangents.length != pts.length) {
            throw new IllegalArgumentException("Tangenten müssen dieselbe Länge wie die Punkte haben");
        }
        double[] knots = new double[pts.length / dimension];
        for (int i = 0; i < knots.length; i++) {
            knots[i] = i;
        }
        return new DollySpline(dimension, pts, knots, tangents.clone(), samples);
    }

    private static void checkDimension(int dimension) {
        if (dimension < 1) {
            throw new IllegalArgumentException("Dimension muss >= 1 sein: " + dimension);
        }
    }

    /**
     * Liefert die Punktdimension.
     *
     * @return Dimension
     */
    public int dimension() {
        return dim;
    }

    /**
     * Liefert die Gesamtlänge der Schiene.
     *
     * @return Bogenlänge
     */
    public double length() {
        return table.totalLength();
    }

    /**
     * Liefert die zugrunde liegende Bogenlängentabelle.
     *
     * @return Tabelle
     */
    public ArcLengthTable arcLengthTable() {
        return table;
    }

    /**
     * Liefert den Kurvenparameter zu einer Soll-Wegstrecke.
     *
     * @param distance Bogenlänge ab Schienenanfang (wird auf {@code [0, length]} begrenzt)
     * @return Parameter {@code u}
     */
    public double parameterAtDistance(double distance) {
        return table.parameterAt(distance);
    }

    /**
     * Liefert die Position zu einer Soll-Wegstrecke.
     *
     * @param distance Bogenlänge ab Schienenanfang
     * @param out      Zielarray mit mindestens {@link #dimension()} Einträgen
     * @return {@code out}
     */
    public double[] positionAtDistance(double distance, double[] out) {
        return positionAtParameter(table.parameterAt(distance), out);
    }

    /**
     * Liefert die normierte Fahrtrichtung zu einer Soll-Wegstrecke.
     *
     * @param distance Bogenlänge ab Schienenanfang
     * @param out      Zielarray mit mindestens {@link #dimension()} Einträgen
     * @return {@code out} (Nullvektor bei verschwindender Geschwindigkeit)
     */
    public double[] directionAtDistance(double distance, double[] out) {
        double u = table.parameterAt(distance);
        int seg = CentripetalSpline2D.segmentOf(knots, u);
        double sq = 0.0;
        for (int d = 0; d < dim; d++) {
            out[d] = CentripetalSpline2D.component(points, tangents, knots, dim, seg, u, d, true);
            sq += out[d] * out[d];
        }
        double inv = sq > 0.0 ? 1.0 / Math.sqrt(sq) : 0.0;
        for (int d = 0; d < dim; d++) {
            out[d] *= inv;
        }
        return out;
    }

    /**
     * Wertet die Position am Kurvenparameter aus.
     *
     * @param u   Kurvenparameter (wird begrenzt)
     * @param out Zielarray mit mindestens {@link #dimension()} Einträgen
     * @return {@code out}
     */
    public double[] positionAtParameter(double u, double[] out) {
        int seg = CentripetalSpline2D.segmentOf(knots, u);
        for (int d = 0; d < dim; d++) {
            out[d] = CentripetalSpline2D.component(points, tangents, knots, dim, seg, u, d, false);
        }
        return out;
    }

    /**
     * Liefert die Bahngeschwindigkeit {@code |dP/du|} am Kurvenparameter.
     *
     * @param u Kurvenparameter
     * @return Betrag der Ableitung
     */
    public double speedAtParameter(double u) {
        int seg = CentripetalSpline2D.segmentOf(knots, u);
        double sq = 0.0;
        for (int d = 0; d < dim; d++) {
            double v = CentripetalSpline2D.component(points, tangents, knots, dim, seg, u, d, true);
            sq += v * v;
        }
        return Math.sqrt(sq);
    }
}
