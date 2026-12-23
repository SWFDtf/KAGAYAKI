package de.swfdtf.math;

import java.util.Arrays;

/**
 * Konvexe Hülle nach Andrew/Monotone-Chain in {@code O(n log n)} ({@code #1156}).
 *
 * <p>Kollineare Randpunkte werden ausgeschlossen. Das Ergebnis enthält Indizes der Eingabepunkte gegen den
 * Uhrzeigersinn, beginnend beim lexikographisch kleinsten Punkt.</p>
 */
public final class ConvexHull2D {

    private ConvexHull2D() {
    }

    /**
     * Berechnet die Hülle.
     *
     * @param xy Punkte als {@code x0, y0, x1, y1, …}
     * @return Indizes der Hüllpunkte gegen den Uhrzeigersinn
     * @throws IllegalArgumentException bei ungerader Koordinatenlänge
     */
    public static int[] hull(double[] xy) {
        if (xy.length % 2 != 0) {
            throw new IllegalArgumentException("coordinates must come in x,y pairs");
        }
        int n = xy.length / 2;
        if (n < 3) {
            int[] trivial = new int[n];
            for (int i = 0; i < n; i++) {
                trivial[i] = i;
            }
            return trivial;
        }
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) {
            order[i] = i;
        }
        Arrays.sort(order, (p, q) -> {
            int c = Double.compare(xy[2 * p], xy[2 * q]);
            return c != 0 ? c : Double.compare(xy[2 * p + 1], xy[2 * q + 1]);
        });
        int[] stack = new int[2 * n + 1];
        int k = 0;
        for (int idx = 0; idx < n; idx++) {
            int p = order[idx];
            while (k >= 2 && cross(xy, stack[k - 2], stack[k - 1], p) <= 0.0) {
                k--;
            }
            stack[k++] = p;
        }
        int lower = k + 1;
        for (int idx = n - 2; idx >= 0; idx--) {
            int p = order[idx];
            while (k >= lower && cross(xy, stack[k - 2], stack[k - 1], p) <= 0.0) {
                k--;
            }
            stack[k++] = p;
        }
        return Arrays.copyOf(stack, k - 1);
    }

    private static double cross(double[] xy, int o, int a, int b) {
        return (xy[2 * a] - xy[2 * o]) * (xy[2 * b + 1] - xy[2 * o + 1])
                - (xy[2 * a + 1] - xy[2 * o + 1]) * (xy[2 * b] - xy[2 * o]);
    }
}
