package de.swfdtf.graphics;

/**
 * Gerade – Klothoide – Kreisbogen – Klothoide – Gerade mit stetiger Krümmung ({@code #1133}).
 *
 * <p>Die Krümmung {@code kappa(s)} ist über die Bogenlänge stückweise linear und an allen Übergängen exakt stetig.
 * Start ist der Ursprung mit Richtung {@code +x}; positive Krümmung dreht zu {@code +y}.</p>
 */
public final class ClothoidTransition2D {

    private static final int STEPS = 256;

    private final double[] starts = new double[6];
    private final double[] lengths;
    private final double[] from;
    private final double[] to;
    private final double[] headings = new double[6];
    private final double[] xs = new double[6];
    private final double[] ys = new double[6];

    /**
     * Erzeugt den Verlauf.
     *
     * @param entryLine   Länge der Einlaufgeraden
     * @param transition  Länge jeder Klothoide (positiv)
     * @param radius      Kreisradius (vorzeichenbehaftet, nicht {@code 0})
     * @param arcLength   Länge des Kreisbogens
     * @param exitLine    Länge der Auslaufgeraden
     */
    public ClothoidTransition2D(double entryLine, double transition, double radius, double arcLength,
                                double exitLine) {
        if (!(entryLine >= 0.0 && transition > 0.0 && arcLength >= 0.0 && exitLine >= 0.0) || radius == 0.0) {
            throw new IllegalArgumentException("ungültige Längen oder Radius");
        }
        double k = 1.0 / radius;
        lengths = new double[] {entryLine, transition, arcLength, transition, exitLine};
        from = new double[] {0.0, 0.0, k, k, 0.0};
        to = new double[] {0.0, k, k, 0.0, 0.0};
        for (int i = 0; i < 5; i++) {
            starts[i + 1] = starts[i] + lengths[i];
            headings[i + 1] = headings[i] + (from[i] + to[i]) * 0.5 * lengths[i];
            double[] end = integrate(i, lengths[i]);
            xs[i + 1] = end[0];
            ys[i + 1] = end[1];
        }
    }

    /**
     * Gesamtlänge.
     *
     * @return Bogenlänge
     */
    public double length() {
        return starts[5];
    }

    /**
     * Krümmung an der Bogenlänge {@code s}.
     *
     * @param s Bogenlänge (wird geklemmt)
     * @return Krümmung
     */
    public double curvature(double s) {
        int i = segment(s);
        return curvatureIn(i, local(i, s));
    }

    /**
     * Krümmungssprung an einem der vier Übergänge: Anfangswert des folgenden minus Endwert des vorigen Abschnitts.
     *
     * @param joint Übergang {@code 0..3}
     * @return Sprunghöhe
     */
    public double jumpAt(int joint) {
        return curvatureIn(joint + 1, 0.0) - curvatureIn(joint, lengths[joint]);
    }

    /**
     * Richtung an der Bogenlänge {@code s}.
     *
     * @param s Bogenlänge
     * @return Winkel in rad
     */
    public double heading(double s) {
        int i = segment(s);
        return headingIn(i, local(i, s));
    }

    /**
     * Punkt an der Bogenlänge {@code s}.
     *
     * @param s Bogenlänge
     * @return {@code {x, y}}
     */
    public double[] point(double s) {
        int i = segment(s);
        return integrate(i, local(i, s));
    }

    private int segment(double s) {
        int i = 0;
        while (i < 4 && s >= starts[i + 1]) {
            i++;
        }
        return i;
    }

    private double local(int i, double s) {
        return Math.max(0.0, Math.min(lengths[i], s - starts[i]));
    }

    private double curvatureIn(int i, double u) {
        if (lengths[i] == 0.0) {
            return u == 0.0 ? from[i] : to[i];
        }
        double t = u / lengths[i];
        return from[i] * (1.0 - t) + to[i] * t;
    }

    private double headingIn(int i, double u) {
        return headings[i] + (from[i] + curvatureIn(i, u)) * 0.5 * u;
    }

    /** Simpson-Integration von {@code (cos, sin)} der Richtung innerhalb eines Abschnitts. */
    private double[] integrate(int i, double u) {
        double h = u / STEPS;
        double x = 0.0;
        double y = 0.0;
        for (int n = 0; n <= STEPS; n++) {
            double w = n == 0 || n == STEPS ? 1.0 : n % 2 == 1 ? 4.0 : 2.0;
            double a = headingIn(i, n * h);
            x += w * Math.cos(a);
            y += w * Math.sin(a);
        }
        return new double[] {xs[i] + x * h / 3.0, ys[i] + y * h / 3.0};
    }
}
