package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1157}: Sprungantwort mit unter 2 Frames Verzögerung, mindestens 90 % weniger Varianz in Ruhe. */
class SignalFiltersTest {

    private static final double DT = 1.0 / 60.0;

    @Test
    void oneEuroStepReachesTargetWithinTwoFramesAndSmoothsRest() {
        SignalFilters.OneEuro step = new SignalFilters.OneEuro(1.0, 20.0, 1.0);
        step.filter(0.0, DT);
        double y1 = step.filter(1.0, DT);
        double y2 = step.filter(1.0, DT);
        assertTrue(Math.abs(y2 - 1.0) < 0.05, "after two frames " + y2 + " (first " + y1 + ")");

        Random rnd = new Random(8);
        SignalFilters.OneEuro rest = new SignalFilters.OneEuro(1.0, 0.0, 1.0);
        double sumIn = 0.0;
        double sumIn2 = 0.0;
        double sumOut = 0.0;
        double sumOut2 = 0.0;
        int n = 20_000;
        for (int i = 0; i < n; i++) {
            double x = rnd.nextGaussian();
            double y = rest.filter(x, DT);
            if (i > 200) {
                sumIn += x;
                sumIn2 += x * x;
                sumOut += y;
                sumOut2 += y * y;
            }
        }
        double m = n - 201;
        double varIn = sumIn2 / m - (sumIn / m) * (sumIn / m);
        double varOut = sumOut2 / m - (sumOut / m) * (sumOut / m);
        assertTrue(varOut <= 0.1 * varIn, "variance reduction " + (1.0 - varOut / varIn));
    }

    @Test
    void kalmanReducesRestVarianceByNinetyPercentAndTracksStep() {
        SignalFilters.Kalman1D kal = new SignalFilters.Kalman1D(1e-3, 1.0);
        Random rnd = new Random(9);
        double sumIn2 = 0.0;
        double sumOut2 = 0.0;
        double sumIn = 0.0;
        double sumOut = 0.0;
        int n = 20_000;
        for (int i = 0; i < n; i++) {
            double x = rnd.nextGaussian();
            double y = kal.update(x, DT);
            if (i > 2000) {
                sumIn += x;
                sumIn2 += x * x;
                sumOut += y;
                sumOut2 += y * y;
            }
        }
        double m = n - 2001;
        double varIn = sumIn2 / m - (sumIn / m) * (sumIn / m);
        double varOut = sumOut2 / m - (sumOut / m) * (sumOut / m);
        assertTrue(varOut <= 0.1 * varIn, "kalman variance ratio " + (varOut / varIn));

        SignalFilters.Kalman1D track = new SignalFilters.Kalman1D(1.0, 0.01);
        track.update(0.0, DT);
        double last = 0.0;
        for (int i = 0; i < 60; i++) {
            last = track.update(1.0, DT);
        }
        assertTrue(Math.abs(last - 1.0) < 0.05, "step tracking " + last);
    }
}
