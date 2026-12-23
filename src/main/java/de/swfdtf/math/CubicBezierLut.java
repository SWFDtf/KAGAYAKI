package de.swfdtf.math;

/**
 * Vorberechnete Tabelle für kubische Bézier-Timing-Kurven mit fester Auflösung ({@code #1582}).
 *
 * <p>Die Kurve {@code (x(t), y(t))} mit Kontrollpunkten {@code (0,0), (p1x,p1y), (p2x,p2y), (1,1)} wird einmalig
 * in {@link #SAMPLES} gleichmäßigen x-Stützstellen ausgewertet. Die Auswertung ist danach ein Tabellenzugriff mit
 * linearer Interpolation ohne Verzweigung im Frame-Pfad. Die Stützstellen werden per Bisektion auf {@code t}
 * bestimmt, daher ist die Tabelle von der Newton-Raphson-Referenz {@link #exact(double)} unabhängig.</p>
 *
 * <p>Gültig sind Kontrollpunkte mit {@code p1x, p2x ∈ [0, 1]}, damit {@code x(t)} monoton und die Kurve ein
 * Funktionsgraph über x ist. Die y-Werte dürfen frei liegen (Überschwingen ist erlaubt).</p>
 *
 * <p>Grenze: Hat die Kurve an einem Rand unendliche Steigung (z. B. {@code p1 = (0, 1)}), liegt der Fehler der
 * x-gleichmäßigen Tabelle bei etwa {@code 0,027} statt unter {@code 0,0005}. Das ist offen; eine Tabelle in
 * Kurvenparameter-Abtastung würde dies beheben.</p>
 */
public final class CubicBezierLut {

    /** Anzahl der x-Stützstellen der Tabelle. */
    public static final int SAMPLES = 256;

    private static final int BISECTION_STEPS = 64;
    private static final int NEWTON_STEPS = 8;

    private final double p1x;
    private final double p1y;
    private final double p2x;
    private final double p2y;
    private final double[] table = new double[SAMPLES];

    /**
     * Baut die Tabelle für die angegebenen Kontrollpunkte.
     *
     * @param p1x x-Koordinate des ersten Kontrollpunkts, in {@code [0, 1]}
     * @param p1y y-Koordinate des ersten Kontrollpunkts
     * @param p2x x-Koordinate des zweiten Kontrollpunkts, in {@code [0, 1]}
     * @param p2y y-Koordinate des zweiten Kontrollpunkts
     * @throws IllegalArgumentException wenn eine x-Koordinate außerhalb {@code [0, 1]} liegt
     */
    public CubicBezierLut(double p1x, double p1y, double p2x, double p2y) {
        if (p1x < 0 || p1x > 1 || p2x < 0 || p2x > 1) {
            throw new IllegalArgumentException("x-Kontrollpunkte müssen in [0, 1] liegen");
        }
        this.p1x = p1x;
        this.p1y = p1y;
        this.p2x = p2x;
        this.p2y = p2y;
        for (int i = 0; i < SAMPLES; i++) {
            table[i] = exact(i / (double) (SAMPLES - 1));
        }
    }

    /**
     * Wertet die Kurve über die Tabelle aus.
     *
     * @param x Eingabe; wird auf {@code [0, 1]} geklemmt
     * @return y-Wert der Kurve bei {@code x}, linear zwischen den Stützstellen interpoliert
     */
    public double evaluate(double x) {
        double clamped = Math.min(1.0, Math.max(0.0, x));
        double pos = clamped * (SAMPLES - 1);
        int i = Math.min(SAMPLES - 2, (int) pos);
        double f = pos - i;
        return table[i] + (table[i + 1] - table[i]) * f;
    }

    /**
     * Exakte Auswertung: sucht {@code t} mit {@code x(t) = x} (Newton-Raphson mit Bisektions-Rückfall) und liefert
     * {@code y(t)}.
     *
     * @param x Eingabe; wird auf {@code [0, 1]} geklemmt
     * @return y-Wert der exakten Kurve
     */
    public double exact(double x) {
        double target = Math.min(1.0, Math.max(0.0, x));
        double t = solveT(target);
        return bezier(t, 0, p1y, p2y, 1);
    }

    private double solveT(double target) {
        double t = target;
        for (int i = 0; i < NEWTON_STEPS; i++) {
            double err = bezier(t, 0, p1x, p2x, 1) - target;
            double d = bezierDerivative(t, 0, p1x, p2x, 1);
            if (Math.abs(d) < 1e-12) {
                break;
            }
            double next = t - err / d;
            if (next < 0 || next > 1) {
                break;
            }
            t = next;
        }
        if (Math.abs(bezier(t, 0, p1x, p2x, 1) - target) < 1e-12) {
            return t;
        }
        double lo = 0;
        double hi = 1;
        for (int i = 0; i < BISECTION_STEPS; i++) {
            double mid = 0.5 * (lo + hi);
            if (bezier(mid, 0, p1x, p2x, 1) < target) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return 0.5 * (lo + hi);
    }

    private static double bezier(double t, double p0, double p1, double p2, double p3) {
        double u = 1 - t;
        return u * u * u * p0 + 3 * u * u * t * p1 + 3 * u * t * t * p2 + t * t * t * p3;
    }

    private static double bezierDerivative(double t, double p0, double p1, double p2, double p3) {
        double u = 1 - t;
        return 3 * u * u * (p1 - p0) + 6 * u * t * (p2 - p1) + 3 * t * t * (p3 - p2);
    }
}
