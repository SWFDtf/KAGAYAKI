package de.swfdtf.math;

/**
 * Stapelweise Bewegungsintegration auf SoA-Arrays ({@code #1193}).
 *
 * <p>Semi-implizites Euler über {@code x[i], y[i], vx[i], vy[i]}. Diese Klasse enthält nur den skalaren Pfad; ein
 * SIMD-Pfad über {@code jdk.incubator.vector} ist nicht umgesetzt, weil das Modul im Build nicht
 * freigeschaltet ist.</p>
 */
public final class SimdMotionBatch {

    private SimdMotionBatch() {
    }

    /**
     * Integriert {@code n} Partikel um {@code dt}.
     *
     * @param x  x-Positionen (aktualisiert)
     * @param y  y-Positionen (aktualisiert)
     * @param vx x-Geschwindigkeiten
     * @param vy y-Geschwindigkeiten
     * @param dt Zeitschritt
     * @param n  Anzahl Partikel
     * @throws IllegalArgumentException bei zu kurzen Arrays
     */
    public static void integrate(double[] x, double[] y, double[] vx, double[] vy, double dt, int n) {
        if (x.length < n || y.length < n || vx.length < n || vy.length < n) {
            throw new IllegalArgumentException("arrays shorter than particle count");
        }
        for (int i = 0; i < n; i++) {
            x[i] += vx[i] * dt;
            y[i] += vy[i] * dt;
        }
    }
}
