package de.swfdtf.math;

import java.util.Arrays;

/**
 * Mean-Value-Koordinaten (Floater, 2003) für Käfigpolygone beliebiger, auch nicht-konvexer Form ({@code #1154}).
 *
 * <p>Für einen Punkt {@code p} im Inneren gilt {@code w_i = (tan(α_{i−1}/2) + tan(α_i/2)) / |v_i − p|}, normiert
 * auf Summe 1. Die Gewichte erfüllen die Partition der Eins und lineare Reproduktion
 * {@code Σ w_i v_i = p}. Punkte exakt auf einer Kante oder einem Eckpunkt werden in dieser Klasse nicht gesondert
 * behandelt.</p>
 */
public final class MeanValueCoordinates2D {

    private static final double EPS = 1e-12;

    private MeanValueCoordinates2D() {
    }

    /**
     * Berechnet die Gewichte je Käfigecke.
     *
     * @param cage  Käfigecken als {@code x0, y0, x1, y1, …} (mindestens drei, geschlossen implizit)
     * @param px    x-Koordinate des Punkts
     * @param py    y-Koordinate des Punkts
     * @param out   Ziel für die Gewichte, Länge = Eckenzahl
     * @return {@code out}
     * @throws IllegalArgumentException bei ungültigem Käfig oder zu kurzem Ausgabearray
     */
    public static double[] weights(double[] cage, double px, double py, double[] out) {
        if (cage == null || cage.length < 6 || cage.length % 2 != 0) {
            throw new IllegalArgumentException("cage needs at least 3 vertices as x,y pairs");
        }
        int n = cage.length / 2;
        if (out.length < n) {
            throw new IllegalArgumentException("output array too short");
        }
        double[] s = new double[n];
        double[] dx = new double[n];
        double[] dy = new double[n];
        for (int i = 0; i < n; i++) {
            dx[i] = cage[2 * i] - px;
            dy[i] = cage[2 * i + 1] - py;
            s[i] = Math.hypot(dx[i], dy[i]);
            if (s[i] < EPS) {
                Arrays.fill(out, 0, n, 0.0);
                out[i] = 1.0;
                return out;
            }
        }
        double[] tanHalf = new double[n];
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double cross = dx[i] * dy[j] - dy[i] * dx[j];
            double dot = dx[i] * dx[j] + dy[i] * dy[j];
            tanHalf[i] = Math.tan(Math.atan2(cross, dot) / 2.0);
        }
        double sum = 0.0;
        for (int i = 0; i < n; i++) {
            int prev = (i + n - 1) % n;
            out[i] = (tanHalf[prev] + tanHalf[i]) / s[i];
            sum += out[i];
        }
        for (int i = 0; i < n; i++) {
            out[i] /= sum;
        }
        return out;
    }
}
