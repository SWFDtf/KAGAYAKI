package de.swfdtf.math;

import java.util.Arrays;
import java.util.PriorityQueue;

/**
 * Fast-Marching-Methode (Sethian) für die Eikonal-Gleichung {@code |∇T| = F} auf einem 2D-Raster ({@code #1219}).
 *
 * <p>Erster Ordnung mit Godunov-Upwind-Update auf den vier Nachbarn. Jeder Knoten wird einmal finalisiert; die
 * Reihenfolge verwaltet eine Prioritätswarteschlange. Ergebnis ist die geodätische Distanz zu den Quellen bei
 * konstanter Geschwindigkeit {@code F = 1}; ohne Sonderbehandlung der Diagonalen treten gitterbedingte Abweichungen
 * von exakten Kreisen auf.</p>
 */
public final class FastMarchingDistance {

    private static final double INF = Double.POSITIVE_INFINITY;

    private FastMarchingDistance() {
    }

    /**
     * Berechnet die Distanz jedes Rasterknotens zur nächsten Quelle.
     *
     * @param width   Breite in Knoten (positiv)
     * @param height  Höhe in Knoten (positiv)
     * @param sources Quellindizes {@code x + y·width}
     * @return Distanzfeld, Zeilen-major, {@code INF} für unerreichbare Knoten
     * @throws IllegalArgumentException bei ungültigen Maßen oder Quellen
     */
    public static double[] distances(int width, int height, int[] sources) {
        if (width < 1 || height < 1 || sources.length == 0) {
            throw new IllegalArgumentException("invalid grid or empty source set");
        }
        int n = width * height;
        double[] t = new double[n];
        Arrays.fill(t, INF);
        boolean[] frozen = new boolean[n];
        PriorityQueue<double[]> heap = new PriorityQueue<>((p, q) -> Double.compare(p[0], q[0]));
        for (int s : sources) {
            if (s < 0 || s >= n) {
                throw new IllegalArgumentException("source out of grid");
            }
            t[s] = 0.0;
            heap.add(new double[] {0.0, s});
        }
        int[] dxs = {1, -1, 0, 0};
        int[] dys = {0, 0, 1, -1};
        while (!heap.isEmpty()) {
            double[] top = heap.poll();
            int idx = (int) top[1];
            if (frozen[idx]) {
                continue;
            }
            frozen[idx] = true;
            int x = idx % width;
            int y = idx / width;
            for (int k = 0; k < 4; k++) {
                int nx = x + dxs[k];
                int ny = y + dys[k];
                if (nx < 0 || ny < 0 || nx >= width || ny >= height) {
                    continue;
                }
                int ni = ny * width + nx;
                if (frozen[ni]) {
                    continue;
                }
                double cand = update(t, frozen, width, height, nx, ny);
                if (cand < t[ni]) {
                    t[ni] = cand;
                    heap.add(new double[] {cand, ni});
                }
            }
        }
        return t;
    }

    private static double update(double[] t, boolean[] frozen, int w, int h, int x, int y) {
        double tx = INF;
        if (x > 0 && frozen[y * w + x - 1]) {
            tx = Math.min(tx, t[y * w + x - 1]);
        }
        if (x < w - 1 && frozen[y * w + x + 1]) {
            tx = Math.min(tx, t[y * w + x + 1]);
        }
        double ty = INF;
        if (y > 0 && frozen[(y - 1) * w + x]) {
            ty = Math.min(ty, t[(y - 1) * w + x]);
        }
        if (y < h - 1 && frozen[(y + 1) * w + x]) {
            ty = Math.min(ty, t[(y + 1) * w + x]);
        }
        if (tx == INF && ty == INF) {
            return INF;
        }
        if (tx == INF) {
            return ty + 1.0;
        }
        if (ty == INF) {
            return tx + 1.0;
        }
        double diff = Math.abs(tx - ty);
        if (diff >= 1.0) {
            return Math.min(tx, ty) + 1.0;
        }
        double s = tx + ty;
        double disc = 2.0 - (tx - ty) * (tx - ty);
        return 0.5 * (s + Math.sqrt(disc));
    }
}
