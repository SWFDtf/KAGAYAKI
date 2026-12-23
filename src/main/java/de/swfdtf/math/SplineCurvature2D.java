package de.swfdtf.math;

/**
 * Kubischer 2D-Bézier-Kurvenabschnitt mit Krümmung und Newton-Projektion ({@code #1101}).
 *
 * <p>Die nächste Kurvenstelle {@code t*} wird aus einem Stützpunkt-Raster gestartet und per Newton-Raphson auf
 * {@code f(t) = (B(t) − P) · B'(t) = 0} verfeinert; {@code t} ist auf {@code [0, 1]} geklemmt. Die signierte
 * Krümmung ist {@code κ = (x'·y'' − y'·x'') / |B'|³}.</p>
 */
public final class SplineCurvature2D {

    /**
     * Ergebnis einer Projektion.
     *
     * @param t        Kurvenparameter des nächsten Punkts in {@code [0, 1]}
     * @param distance euklidischer Abstand vom Punkt zur Kurve
     */
    public record Projection(double t, double distance) {
    }

    private static final int SEED_SAMPLES = 64;
    private static final int NEWTON_STEPS = 60;

    private final double[] c;

    /**
     * Erzeugt einen kubischen Abschnitt aus vier Kontrollpunkten.
     *
     * @param controlXY Kontrollpunkte {@code x0, y0, x1, y1, x2, y2, x3, y3}
     * @throws IllegalArgumentException bei falscher Länge
     */
    public SplineCurvature2D(double[] controlXY) {
        if (controlXY == null || controlXY.length != 8) {
            throw new IllegalArgumentException("cubic segment needs exactly 8 coordinates");
        }
        this.c = controlXY.clone();
    }

    /**
     * Kurvenpunkt bei {@code t}.
     *
     * @param t Parameter
     * @return {@code {x, y}}
     */
    public double[] point(double t) {
        double u = 1.0 - t;
        double b0 = u * u * u;
        double b1 = 3.0 * u * u * t;
        double b2 = 3.0 * u * t * t;
        double b3 = t * t * t;
        return new double[] {
            b0 * c[0] + b1 * c[2] + b2 * c[4] + b3 * c[6],
            b0 * c[1] + b1 * c[3] + b2 * c[5] + b3 * c[7]
        };
    }

    /**
     * Signierte Krümmung bei {@code t} (positiv bei Linkskurve).
     *
     * @param t Parameter
     * @return Krümmung {@code κ}; {@code 0} bei verschwindender Geschwindigkeit
     */
    public double curvature(double t) {
        double u = 1.0 - t;
        double d1x = 3.0 * (u * u * (c[2] - c[0]) + 2.0 * u * t * (c[4] - c[2]) + t * t * (c[6] - c[4]));
        double d1y = 3.0 * (u * u * (c[3] - c[1]) + 2.0 * u * t * (c[5] - c[3]) + t * t * (c[7] - c[5]));
        double d2x = 6.0 * (u * (c[4] - 2.0 * c[2] + c[0]) + t * (c[6] - 2.0 * c[4] + c[2]));
        double d2y = 6.0 * (u * (c[5] - 2.0 * c[3] + c[1]) + t * (c[7] - 2.0 * c[5] + c[3]));
        double speed = Math.hypot(d1x, d1y);
        if (speed < 1e-12) {
            return 0.0;
        }
        return (d1x * d2y - d1y * d2x) / (speed * speed * speed);
    }

    /**
     * Nächster Kurvenpunkt zu {@code (px, py)}.
     *
     * @param px x-Koordinate des Punkts
     * @param py y-Koordinate des Punkts
     * @return Parameter {@code t*} und Abstand
     */
    public Projection project(double px, double py) {
        double[] seedD = new double[SEED_SAMPLES + 1];
        for (int i = 0; i <= SEED_SAMPLES; i++) {
            double[] p = point((double) i / SEED_SAMPLES);
            seedD[i] = Math.hypot(p[0] - px, p[1] - py);
        }
        double bestT = 0.0;
        double bestD = Double.POSITIVE_INFINITY;
        for (int i = 0; i <= SEED_SAMPLES; i++) {
            boolean localMin = (i == 0 || seedD[i] <= seedD[i - 1]) && (i == SEED_SAMPLES || seedD[i] <= seedD[i + 1]);
            if (!localMin) {
                continue;
            }
            double lo = Math.max(0.0, (double) (i - 1) / SEED_SAMPLES);
            double hi = Math.min(1.0, (double) (i + 1) / SEED_SAMPLES);
            double t = polish(goldenSection(lo, hi, px, py), px, py);
            double d = distanceAt(t, px, py);
            if (d < bestD) {
                bestD = d;
                bestT = t;
            }
        }
        return new Projection(bestT, bestD);
    }

    private double distanceAt(double t, double px, double py) {
        double[] p = point(t);
        return Math.hypot(p[0] - px, p[1] - py);
    }

    /** Goldener Schnitt auf dem Bracket {@code [lo, hi]}; konvergiert auf das lokale Minimum des Abstands. */
    private double goldenSection(double lo, double hi, double px, double py) {
        double g = (Math.sqrt(5.0) - 1.0) / 2.0;
        double a = lo;
        double b = hi;
        double x1 = b - g * (b - a);
        double x2 = a + g * (b - a);
        double f1 = distanceAt(x1, px, py);
        double f2 = distanceAt(x2, px, py);
        for (int k = 0; k < 120 && b - a > 1e-13; k++) {
            if (f1 < f2) {
                b = x2;
                x2 = x1;
                f2 = f1;
                x1 = b - g * (b - a);
                f1 = distanceAt(x1, px, py);
            } else {
                a = x1;
                x1 = x2;
                f1 = f2;
                x2 = a + g * (b - a);
                f2 = distanceAt(x2, px, py);
            }
        }
        return 0.5 * (a + b);
    }

    /** Newton-Raphson auf {@code f(t) = (B − P)·B'}; ein Schritt wird nur übernommen, wenn der Abstand sinkt. */
    private double polish(double start, double px, double py) {
        double t = start;
        for (int k = 0; k < NEWTON_STEPS; k++) {
            double[] p = point(t);
            double[] d1 = derivative1(t);
            double[] d2 = derivative2(t);
            double ex = p[0] - px;
            double ey = p[1] - py;
            double f = ex * d1[0] + ey * d1[1];
            double df = d1[0] * d1[0] + d1[1] * d1[1] + ex * d2[0] + ey * d2[1];
            if (df <= 1e-15) {
                break;
            }
            double next = Math.min(1.0, Math.max(0.0, t - f / df));
            if (distanceAt(next, px, py) > distanceAt(t, px, py)) {
                break;
            }
            boolean done = Math.abs(next - t) < 1e-14;
            t = next;
            if (done) {
                break;
            }
        }
        return t;
    }

    private double[] derivative1(double t) {
        double u = 1.0 - t;
        return new double[] {
            3.0 * (u * u * (c[2] - c[0]) + 2.0 * u * t * (c[4] - c[2]) + t * t * (c[6] - c[4])),
            3.0 * (u * u * (c[3] - c[1]) + 2.0 * u * t * (c[5] - c[3]) + t * t * (c[7] - c[5]))
        };
    }

    private double[] derivative2(double t) {
        double u = 1.0 - t;
        return new double[] {
            6.0 * (u * (c[4] - 2.0 * c[2] + c[0]) + t * (c[6] - 2.0 * c[4] + c[2])),
            6.0 * (u * (c[5] - 2.0 * c[3] + c[1]) + t * (c[7] - 2.0 * c[5] + c[3]))
        };
    }

    private static double sq(double v) {
        return v * v;
    }
}
