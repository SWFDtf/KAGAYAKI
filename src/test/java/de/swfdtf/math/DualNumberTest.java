package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Akzeptanz {@code #1152}: Ableitung von {@code sin(x²)·exp(−x)} stimmt mit der analytischen Formel auf 1e-12 überein.
 */
class DualNumberTest {

    @Test
    void derivativeOfSinSquaredTimesExpMatchesAnalyticFormula() {
        double[] samples = {-1.3, -0.4, 0.2, 0.7, 1.9};
        for (double x : samples) {
            DualNumber v = DualNumber.variable(x);
            DualNumber f = v.mul(v).sin().mul(v.mul(DualNumber.constant(-1.0)).exp());
            double analytic = 2.0 * x * Math.cos(x * x) * Math.exp(-x) - Math.sin(x * x) * Math.exp(-x);
            assertEquals(Math.sin(x * x) * Math.exp(-x), f.value(), 1e-12, "value at " + x);
            assertEquals(analytic, f.deriv(), 1e-12, "derivative at " + x);
        }
    }

    @Test
    void basicRulesProductQuotientChainAndPower() {
        DualNumber x = DualNumber.variable(2.0);
        assertEquals(12.0, x.mul(x).mul(x).deriv(), 1e-12);
        assertEquals(-0.25, DualNumber.constant(1.0).div(x).deriv(), 1e-12);
        assertEquals(1.0 / (2.0 * Math.sqrt(2.0)), x.sqrt().deriv(), 1e-12);
        assertEquals(0.5, x.log().deriv(), 1e-12);
        assertEquals(3.0 * 4.0, x.pow(3.0).deriv(), 1e-12);
        assertEquals(Math.cos(2.0), x.sin().deriv(), 1e-12);
        assertEquals(-Math.sin(2.0), x.cos().deriv(), 1e-12);
    }
}
