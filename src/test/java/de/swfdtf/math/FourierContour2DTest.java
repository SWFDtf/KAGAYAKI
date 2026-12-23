package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1195}: N = 32 Epizyklen geben die Referenzkontur mit mittlerem Fehler unter 1,5 px wieder. */
class FourierContour2DTest {

    @Test
    void thirtyTwoEpicyclesReproduceSilhouetteWithMeanErrorBelowOnePointFivePixel() {
        int n = 256;
        double[] xy = new double[2 * n];
        for (int k = 0; k < n; k++) {
            double th = 2.0 * Math.PI * k / n;
            double r = 100.0 + 20.0 * Math.cos(3 * th) + 8.0 * Math.sin(5 * th) + 3.0 * Math.cos(12 * th);
            xy[2 * k] = 200.0 + r * Math.cos(th);
            xy[2 * k + 1] = 200.0 + r * Math.sin(th);
        }
        FourierContour2D.Epicycles e = FourierContour2D.compute(xy, 32);
        double[] out = new double[2];
        double sum = 0.0;
        for (int k = 0; k < n; k++) {
            FourierContour2D.evaluate(e, (double) k / n, out);
            sum += Math.hypot(out[0] - xy[2 * k], out[1] - xy[2 * k + 1]);
        }
        double mean = sum / n;
        assertTrue(mean < 1.5, "mean error " + mean);
    }
}
