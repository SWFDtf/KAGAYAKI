package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link CubicBezierLut} (Ziel {@code #1582}). */
class CubicBezierLutTest {

    /** Kurven mit endlicher Steigung in x: hier gilt das Ziel-Kriterium 0,0005. */
    private static final double[][] BOUNDED_CURVES = {
        {0.25, 0.1, 0.25, 1.0},
        {0.42, 0.0, 0.58, 1.0},
        {0.7, -0.5, 0.2, 1.5},
        {0.0, 0.0, 1.0, 1.0},
    };

    /** Kurven mit unendlicher Steigung an einem Rand (x'(t)=0): Rest-Fehler der x-gleichmäßigen Tabelle. */
    private static final double[][] SINGULAR_CURVES = {
        {0.0, 1.0, 1.0, 0.0},
        {0.05, 0.0, 0.0, 1.0},
    };

    @Test
    void lutDeviatesFromNewtonReferenceByLessThanHalfThousandth() {
        for (double[] c : BOUNDED_CURVES) {
            CubicBezierLut lut = new CubicBezierLut(c[0], c[1], c[2], c[3]);
            double maxErr = 0;
            for (int i = 0; i <= 4000; i++) {
                double x = i / 4000.0;
                maxErr = Math.max(maxErr, Math.abs(lut.evaluate(x) - lut.exact(x)));
            }
            assertTrue(maxErr < 0.0005, "Kurve " + java.util.Arrays.toString(c) + " Fehler " + maxErr);
        }
    }

    @Test
    void singularEdgeCurvesStayWithinDocumentedBound() {
        for (double[] c : SINGULAR_CURVES) {
            CubicBezierLut lut = new CubicBezierLut(c[0], c[1], c[2], c[3]);
            double maxErr = 0;
            for (int i = 0; i <= 4000; i++) {
                double x = i / 4000.0;
                maxErr = Math.max(maxErr, Math.abs(lut.evaluate(x) - lut.exact(x)));
            }
            // Bekannte Grenze: 0,0005 wird bei unendlicher Steigung nicht erreicht (siehe Klassen-Javadoc).
            assertTrue(maxErr < 0.03, "Kurve " + java.util.Arrays.toString(c) + " Fehler " + maxErr);
        }
    }

    @Test
    void endpointsAreExactAndInputIsClamped() {
        CubicBezierLut lut = new CubicBezierLut(0.25, 0.1, 0.25, 1.0);
        assertEquals(0.0, lut.evaluate(0.0), 1e-12);
        assertEquals(1.0, lut.evaluate(1.0), 1e-12);
        assertEquals(0.0, lut.evaluate(-3.0), 1e-12);
        assertEquals(1.0, lut.evaluate(7.0), 1e-12);
    }

    @Test
    void linearCurveReturnsIdentity() {
        CubicBezierLut lut = new CubicBezierLut(0.0, 0.0, 1.0, 1.0);
        for (int i = 0; i <= 100; i++) {
            double x = i / 100.0;
            assertEquals(x, lut.evaluate(x), 1e-3);
        }
    }

    @Test
    void controlXOutsideUnitIntervalIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CubicBezierLut(-0.1, 0, 0.5, 1));
        assertThrows(IllegalArgumentException.class, () -> new CubicBezierLut(0.5, 0, 1.2, 1));
    }
}
