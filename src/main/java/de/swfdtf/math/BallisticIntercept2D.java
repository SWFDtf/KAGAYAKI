package de.swfdtf.math;

import java.util.ArrayList;
import java.util.List;

/**
 * Abfangschuss auf ein linear bewegtes Ziel unter Schwerkraft mit fester Abschussgeschwindigkeit ({@code #1196}).
 *
 * <p>Für die Flugzeit {@code T} ist die nötige Startgeschwindigkeit {@code v0 = D(T)/T + (0, g·T/2)} mit
 * {@code D(T) = d + u·T}. Die Bedingung {@code |v0| = s} wird zu einem Polynom vierten Grades in {@code T}:
 * {@code |D|² + g·D_y·T² + g²T⁴/4 − s²T² = 0}. Die Nullstellen werden per Vorzeichenwechsel im Raster und Bisektion
 * bestimmt; jede Nullstelle liefert einen Schuss, flache und hohe Lösung zusammen.</p>
 */
public final class BallisticIntercept2D {

    /**
     * Ein Schuss.
     *
     * @param vx   Startgeschwindigkeit x
     * @param vy   Startgeschwindigkeit y
     * @param time Flugzeit bis zum Treffer
     */
    public record Shot(double vx, double vy, double time) {
    }

    private static final int SCAN = 4000;
    private static final double T_MAX = 60.0;

    private BallisticIntercept2D() {
    }

    /**
     * Berechnet alle Abschüsse, die das Ziel treffen.
     *
     * @param ox Abschusspunkt x
     * @param oy Abschusspunkt y
     * @param tx Zielposition x zum Zeitpunkt 0
     * @param ty Zielposition y zum Zeitpunkt 0
     * @param ux Zielgeschwindigkeit x
     * @param uy Zielgeschwindigkeit y
     * @param s  Abschussgeschwindigkeit (positiv)
     * @param g  Erdbeschleunigung nach unten (positiv)
     * @return Abschüsse, aufsteigend nach Flugzeit
     * @throws IllegalArgumentException bei nicht positiver Geschwindigkeit oder Schwerkraft
     */
    public static List<Shot> solve(double ox, double oy, double tx, double ty,
                                   double ux, double uy, double s, double g) {
        if (!(s > 0.0) || !(g > 0.0)) {
            throw new IllegalArgumentException("speed and gravity must be positive");
        }
        double dx = tx - ox;
        double dy = ty - oy;
        List<Shot> shots = new ArrayList<>();
        double prevT = 0.0;
        double prevF = poly(dx, dy, ux, uy, s, g, 0.0);
        for (int i = 1; i <= SCAN; i++) {
            double t = T_MAX * i / SCAN;
            double f = poly(dx, dy, ux, uy, s, g, t);
            if (prevF == 0.0) {
                addShot(shots, dx, dy, ux, uy, g, prevT);
            } else if (prevF * f < 0.0) {
                double root = bisect(dx, dy, ux, uy, s, g, prevT, t);
                addShot(shots, dx, dy, ux, uy, g, root);
            }
            prevT = t;
            prevF = f;
        }
        return shots;
    }

    private static void addShot(List<Shot> shots, double dx, double dy, double ux, double uy,
                                double g, double t) {
        if (t <= 0.0) {
            return;
        }
        double vx = (dx + ux * t) / t;
        double vy = (dy + uy * t) / t + g * t / 2.0;
        shots.add(new Shot(vx, vy, t));
    }

    private static double bisect(double dx, double dy, double ux, double uy, double s, double g,
                                 double lo, double hi) {
        double a = lo;
        double b = hi;
        double fa = poly(dx, dy, ux, uy, s, g, a);
        for (int k = 0; k < 200; k++) {
            double m = 0.5 * (a + b);
            double fm = poly(dx, dy, ux, uy, s, g, m);
            if (fa * fm <= 0.0) {
                b = m;
            } else {
                a = m;
                fa = fm;
            }
        }
        return 0.5 * (a + b);
    }

    /** Quartisches Polynom {@code |D|² + g·D_y·T² + g²T⁴/4 − s²T²} mit {@code D = d + u·T}. */
    private static double poly(double dx, double dy, double ux, double uy, double s, double g, double t) {
        double px = dx + ux * t;
        double py = dy + uy * t;
        return px * px + py * py + g * py * t * t + g * g * t * t * t * t / 4.0 - s * s * t * t;
    }
}
