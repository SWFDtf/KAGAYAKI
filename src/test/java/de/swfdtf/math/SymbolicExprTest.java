package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Akzeptanz {@code #1217}: Ableitung von {@code a·t³ + b·t² + c·t} ergibt direkt {@code 3*a*t^2 + 2*b*t + c}. */
class SymbolicExprTest {

    @Test
    void derivativeOfCubicPolynomialIsSimplifiedDirectly() {
        SymbolicExpr t = SymbolicExpr.var("t");
        SymbolicExpr a = SymbolicExpr.var("a");
        SymbolicExpr b = SymbolicExpr.var("b");
        SymbolicExpr c = SymbolicExpr.var("c");
        SymbolicExpr f = SymbolicExpr.add(SymbolicExpr.add(
                SymbolicExpr.mul(a, SymbolicExpr.pow(t, 3)),
                SymbolicExpr.mul(b, SymbolicExpr.pow(t, 2))),
                SymbolicExpr.mul(c, t));
        SymbolicExpr df = SymbolicExpr.derivative(f, "t");
        assertEquals("3*a*t^2 + 2*b*t + c", SymbolicExpr.format(df));
    }

    @Test
    void derivativeMatchesNumericallyAndConstantsFold() {
        SymbolicExpr t = SymbolicExpr.var("t");
        SymbolicExpr expr = SymbolicExpr.add(SymbolicExpr.mul(SymbolicExpr.constant(2.0), SymbolicExpr.pow(t, 4)),
                SymbolicExpr.mul(SymbolicExpr.constant(3.0), t));
        SymbolicExpr d = SymbolicExpr.derivative(expr, "t");
        for (double x = -2.0; x <= 2.0; x += 0.25) {
            double expected = 8.0 * x * x * x + 3.0;
            assertEquals(expected, SymbolicExpr.eval(d, Map.of("t", x)), 1e-9);
        }
        assertEquals("8*t^3 + 3", SymbolicExpr.format(d));
        assertEquals(6.0, SymbolicExpr.eval(SymbolicExpr.add(SymbolicExpr.constant(2.0),
                SymbolicExpr.constant(4.0)), Map.of()), 0.0);
    }
}
