package de.swfdtf.math;

import java.util.Arrays;

/**
 * Dynamic Time Warping und diskrete Fréchet-Distanz zwischen 2D-Polylinien ({@code #1197}).
 *
 * <p>Beide Maße vergleichen Pfadgeometrie unabhängig von der Ausführungsgeschwindigkeit: DTW über die kostenminimale
 * monotone Zuordnung, Fréchet über die kleinste maximale Distanz einer monotonen Kopplung. Eingabe: Punkte als
 * {@code x0, y0, x1, y1, …}.</p>
 */
public final class TrajectoryDistance2D {

    private TrajectoryDistance2D() {
    }

    /**
     * Minimale kumulierte Kosten der DTW-Zuordnung (Summe euklidischer Distanzen).
     *
     * @param a Polylinie A
     * @param b Polylinie B
     * @return kumulierte Kosten
     * @throws IllegalArgumentException bei leerer oder ungerader Eingabe
     */
    public static double dtw(double[] a, double[] b) {
        int n = count(a);
        int m = count(b);
        double[] prev = new double[m + 1];
        double[] cur = new double[m + 1];
        Arrays.fill(prev, Double.POSITIVE_INFINITY);
        prev[0] = 0.0;
        for (int i = 1; i <= n; i++) {
            cur[0] = Double.POSITIVE_INFINITY;
            for (int j = 1; j <= m; j++) {
                double cost = Math.hypot(a[2 * (i - 1)] - b[2 * (j - 1)], a[2 * (i - 1) + 1] - b[2 * (j - 1) + 1]);
                cur[j] = cost + Math.min(prev[j], Math.min(cur[j - 1], prev[j - 1]));
            }
            double[] t = prev;
            prev = cur;
            cur = t;
        }
        return prev[m];
    }

    /**
     * Diskrete Fréchet-Distanz (Eiter und Mannila).
     *
     * @param a Polylinie A
     * @param b Polylinie B
     * @return kleinste maximale Kopplungsdistanz
     * @throws IllegalArgumentException bei leerer oder ungerader Eingabe
     */
    public static double discreteFrechet(double[] a, double[] b) {
        int n = count(a);
        int m = count(b);
        double[] prev = new double[m];
        double[] cur = new double[m];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) {
                double d = Math.hypot(a[2 * i] - b[2 * j], a[2 * i + 1] - b[2 * j + 1]);
                if (i == 0 && j == 0) {
                    cur[j] = d;
                } else if (i == 0) {
                    cur[j] = Math.max(cur[j - 1], d);
                } else if (j == 0) {
                    cur[j] = Math.max(prev[0], d);
                } else {
                    cur[j] = Math.max(Math.min(Math.min(prev[j], cur[j - 1]), prev[j - 1]), d);
                }
            }
            double[] t = prev;
            prev = cur;
            cur = t;
        }
        return prev[m - 1];
    }

    private static int count(double[] xy) {
        if (xy == null || xy.length == 0 || xy.length % 2 != 0) {
            throw new IllegalArgumentException("polyline needs at least one x,y point");
        }
        return xy.length / 2;
    }
}
