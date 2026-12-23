package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1197}: gleichgeformte Kreise mit halbem bzw. doppeltem Tempo ergeben DTW nahe 0. */
class TrajectoryDistance2DTest {

    private static final int N = 720;
    private static final double R = 10.0;

    private static double[] circle(int n) {
        double[] xy = new double[2 * n];
        for (int k = 0; k < n; k++) {
            double th = 2.0 * Math.PI * k / n;
            xy[2 * k] = R * Math.cos(th);
            xy[2 * k + 1] = R * Math.sin(th);
        }
        return xy;
    }

    @Test
    void halfTempoRepeatsPointsAndDtwAndFrechetAreZero() {
        double[] a = circle(N);
        double[] halfTempo = new double[4 * N];
        for (int k = 0; k < N; k++) {
            for (int r = 0; r < 2; r++) {
                halfTempo[4 * k + 2 * r] = a[2 * k];
                halfTempo[4 * k + 2 * r + 1] = a[2 * k + 1];
            }
        }
        assertEquals(0.0, TrajectoryDistance2D.dtw(a, halfTempo), 1e-12);
        assertEquals(0.0, TrajectoryDistance2D.discreteFrechet(a, halfTempo), 1e-12);
    }

    @Test
    void doubleTempoStaysNearZeroAfterNormalization() {
        double[] dense = circle(N);
        double[] doubleTempo = new double[N];
        for (int k = 0; k < N / 2; k++) {
            doubleTempo[2 * k] = dense[4 * k];
            doubleTempo[2 * k + 1] = dense[4 * k + 1];
        }
        int pairs = N + N / 2;
        double normalized = TrajectoryDistance2D.dtw(dense, doubleTempo) / pairs;
        assertTrue(normalized < 0.005 * R, "normalized DTW " + normalized);
        assertTrue(TrajectoryDistance2D.discreteFrechet(dense, doubleTempo) < 0.01 * R);
        assertTrue(TrajectoryDistance2D.dtw(dense, circle(N / 2).clone()) > 0.0);
    }
}
