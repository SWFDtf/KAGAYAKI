package de.swfdtf.math;

import java.util.function.DoubleUnaryOperator;

/**
 * Bogenlängen-Parametrisierung beliebiger Kurven über 16-Punkt-Gauss-Legendre-Quadratur ({@code #1040},
 * {@code #1643}).
 *
 * <p>Eingabe ist die Bahngeschwindigkeit {@code |dC/du|} einer Kurve sowie Bruchstellen des Parameterbereichs
 * (bei Splines die Knoten, damit jedes Quadraturintervall einen glatten Integranden sieht). Daraus entstehen</p>
 * <ul>
 *   <li>eine <b>monotone</b> kumulative Tabelle {@code s(u)} (je Spanne {@code subdivisions} Teilintervalle,
 *       jedes mit 16-Punkt-Gauss integriert) und</li>
 *   <li>eine <b>gleichförmig in der Bogenlänge abgetastete</b> Umkehrtabelle {@code u(s_j)},
 *       {@code s_j = j · L / samples}.</li>
 * </ul>
 * <p>{@link #parameterAt(double)} wählt per Umkehrtabelle in {@code O(1)} ein einschließendes Intervall und
 * invertiert das Bogenlängen-Integral dort mit abgesichertem Newton-Verfahren (Rückfall auf Bisektion), bis
 * der Restfehler unter {@code 1e-12 · L} liegt. Dadurch läuft eine Bewegung mit konstanter Sollgeschwindigkeit
 * auch über stark gekrümmte Abschnitte mit konstanter Bahngeschwindigkeit.</p>
 *
 * <p>Abfragen sind allokationsfrei; Instanzen sind unveränderlich und threadsicher, sofern die
 * Geschwindigkeitsfunktion es ist.</p>
 */
public final class ArcLengthTable {

    /** Anzahl der Gauss-Legendre-Stützstellen je Teilintervall. */
    public static final int GAUSS_POINTS = 16;

    private static final double[] NODES = new double[GAUSS_POINTS / 2];
    private static final double[] WEIGHTS = new double[GAUSS_POINTS / 2];
    private static final int MAX_SOLVE_ITERATIONS = 60;

    static {
        // Stützstellen/Gewichte deterministisch per Newton auf P_16 (Golub-Welsch-frei, klassisches gauleg).
        int n = GAUSS_POINTS;
        for (int i = 0; i < n / 2; i++) {
            double z = Math.cos(Math.PI * (i + 0.75) / (n + 0.5));
            double pp = 0.0;
            for (int iter = 0; iter < 100; iter++) {
                double p1 = 1.0;
                double p2 = 0.0;
                for (int j = 1; j <= n; j++) {
                    double p3 = p2;
                    p2 = p1;
                    p1 = ((2.0 * j - 1.0) * z * p2 - (j - 1.0) * p3) / j;
                }
                pp = n * (z * p1 - p2) / (z * z - 1.0);
                double z1 = z;
                z = z1 - p1 / pp;
                if (Math.abs(z - z1) < 1e-16) {
                    break;
                }
            }
            NODES[i] = z;
            WEIGHTS[i] = 2.0 / ((1.0 - z * z) * pp * pp);
        }
    }

    private final DoubleUnaryOperator speed;
    private final double[] params;
    private final double[] cumulative;
    private final double[] inverse;
    private final double total;

    /**
     * Baut die Tabellen auf.
     *
     * @param speed        Bahngeschwindigkeit {@code |dC/du| >= 0}
     * @param breakpoints  streng aufsteigende Bruchstellen (mindestens zwei; erste/letzte = Definitionsbereich)
     * @param subdivisions Teilintervalle je Bruchstellen-Spanne ({@code >= 1})
     * @param samples      Anzahl der gleichförmigen Bogenlängen-Abtastintervalle ({@code >= 1})
     * @throws IllegalArgumentException bei ungültigen Argumenten oder Kurven ohne Länge
     */
    public ArcLengthTable(DoubleUnaryOperator speed, double[] breakpoints, int subdivisions, int samples) {
        if (speed == null || breakpoints == null || breakpoints.length < 2 || subdivisions < 1 || samples < 1) {
            throw new IllegalArgumentException("Ungültige Bogenlängen-Parameter");
        }
        for (int i = 1; i < breakpoints.length; i++) {
            if (!(breakpoints[i] > breakpoints[i - 1])) {
                throw new IllegalArgumentException("Bruchstellen müssen streng aufsteigen");
            }
        }
        this.speed = speed;
        int intervals = (breakpoints.length - 1) * subdivisions;
        params = new double[intervals + 1];
        cumulative = new double[intervals + 1];
        int k = 0;
        for (int span = 0; span < breakpoints.length - 1; span++) {
            double a = breakpoints[span];
            double b = breakpoints[span + 1];
            for (int sub = 0; sub < subdivisions; sub++) {
                params[k++] = a + (b - a) * sub / subdivisions;
            }
        }
        params[intervals] = breakpoints[breakpoints.length - 1];
        for (int i = 0; i < intervals; i++) {
            double len = gaussLegendre16(speed, params[i], params[i + 1]);
            if (!(len >= 0.0) || !Double.isFinite(len)) {
                throw new IllegalArgumentException("Geschwindigkeit muss endlich und nicht negativ sein");
            }
            cumulative[i + 1] = cumulative[i] + len;
        }
        total = cumulative[intervals];
        if (!(total > 0.0)) {
            throw new IllegalArgumentException("Kurve hat keine Länge");
        }
        inverse = new double[samples + 1];
        inverse[0] = params[0];
        inverse[samples] = params[intervals];
        for (int j = 1; j < samples; j++) {
            double s = total * j / samples;
            int iv = intervalOfLength(s);
            inverse[j] = solve(s, params[iv], params[iv + 1]);
        }
    }

    /**
     * Integriert {@code f} über {@code [a, b]} mit 16-Punkt-Gauss-Legendre-Quadratur (exakt für Polynome bis
     * Grad 31).
     *
     * @param f Integrand
     * @param a untere Grenze
     * @param b obere Grenze
     * @return Näherung des Integrals
     */
    public static double gaussLegendre16(DoubleUnaryOperator f, double a, double b) {
        double mid = 0.5 * (a + b);
        double half = 0.5 * (b - a);
        double sum = 0.0;
        for (int i = 0; i < NODES.length; i++) {
            double dx = half * NODES[i];
            sum += WEIGHTS[i] * (f.applyAsDouble(mid - dx) + f.applyAsDouble(mid + dx));
        }
        return sum * half;
    }

    /**
     * Liefert die Gesamtlänge.
     *
     * @return Bogenlänge über den ganzen Definitionsbereich
     */
    public double totalLength() {
        return total;
    }

    /**
     * Liefert den Anfang des Parameterbereichs.
     *
     * @return erstes {@code u}
     */
    public double domainStart() {
        return params[0];
    }

    /**
     * Liefert das Ende des Parameterbereichs.
     *
     * @return letztes {@code u}
     */
    public double domainEnd() {
        return params[params.length - 1];
    }

    /**
     * Liefert die Anzahl der gleichförmigen Bogenlängen-Abtastintervalle.
     *
     * @return {@code samples}
     */
    public int sampleCount() {
        return inverse.length - 1;
    }

    /**
     * Liefert den Parameter des {@code j}-ten gleichförmigen Bogenlängen-Abtastpunktes {@code s_j = j · L / samples}.
     *
     * @param j Index in {@code [0, samples]}
     * @return {@code u(s_j)}
     */
    public double sampleParameter(int j) {
        return inverse[j];
    }

    /**
     * Liefert die Bogenlänge vom Anfang bis {@code u}.
     *
     * @param u Kurvenparameter (wird begrenzt)
     * @return {@code s(u)}
     */
    public double lengthAt(double u) {
        if (u <= params[0]) {
            return 0.0;
        }
        if (u >= params[params.length - 1]) {
            return total;
        }
        int lo = 0;
        int hi = params.length - 2;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (params[mid] <= u) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return cumulative[lo] + gaussLegendre16(speed, params[lo], u);
    }

    /**
     * Invertiert die Bogenlänge: liefert {@code u} mit {@code s(u) = s}.
     *
     * @param s Bogenlänge (wird auf {@code [0, L]} begrenzt)
     * @return Kurvenparameter
     */
    public double parameterAt(double s) {
        if (s <= 0.0) {
            return params[0];
        }
        if (s >= total) {
            return params[params.length - 1];
        }
        int samples = inverse.length - 1;
        int j = (int) (s / total * samples);
        if (j >= samples) {
            j = samples - 1;
        }
        return solve(s, inverse[j], inverse[j + 1]);
    }

    private int intervalOfLength(double s) {
        int lo = 0;
        int hi = cumulative.length - 2;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (cumulative[mid] <= s) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo;
    }

    /** Abgesichertes Newton-Verfahren auf {@code s(u) - target} im Intervall {@code [lo, hi]}. */
    private double solve(double target, double lo, double hi) {
        double sLo = lengthAt(lo);
        double sHi = lengthAt(hi);
        double u = sHi > sLo ? lo + (hi - lo) * (target - sLo) / (sHi - sLo) : 0.5 * (lo + hi);
        double tol = 1e-12 * total;
        for (int iter = 0; iter < MAX_SOLVE_ITERATIONS; iter++) {
            double f = lengthAt(u) - target;
            if (Math.abs(f) <= tol) {
                return u;
            }
            if (f > 0.0) {
                hi = u;
            } else {
                lo = u;
            }
            double sp = speed.applyAsDouble(u);
            double next = sp > 0.0 ? u - f / sp : Double.NaN;
            u = next > lo && next < hi ? next : 0.5 * (lo + hi);
        }
        return u;
    }
}
