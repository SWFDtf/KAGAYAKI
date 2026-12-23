package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1098}: Fixed32 sin/cos/sqrt weichen höchstens 2 ULP vom exakten Referenzwert ab. */
class Fixed32Test {

    private static final double ULP = 1.0 / Fixed32.ONE;

    @Test
    void sinAndCosStayWithinTwoUlpOfExactReference() {
        int worstSin = 0;
        int worstCos = 0;
        for (int raw = -100 * Fixed32.ONE; raw <= 100 * Fixed32.ONE; raw += 37) {
            double x = raw / (double) Fixed32.ONE;
            long expSin = Math.round(StrictMath.sin(x) * Fixed32.ONE);
            long expCos = Math.round(StrictMath.cos(x) * Fixed32.ONE);
            worstSin = Math.max(worstSin, (int) Math.abs(Fixed32.sin(raw) - expSin));
            worstCos = Math.max(worstCos, (int) Math.abs(Fixed32.cos(raw) - expCos));
        }
        assertTrue(worstSin <= 2, "sin worst ULP " + worstSin);
        assertTrue(worstCos <= 2, "cos worst ULP " + worstCos);
    }

    @Test
    void pythagoreanIdentityHoldsWithinTwoUlp() {
        for (int raw = -10 * Fixed32.ONE; raw <= 10 * Fixed32.ONE; raw += 101) {
            int s = Fixed32.sin(raw);
            int c = Fixed32.cos(raw);
            double sum = (Fixed32.mul(s, s) + (double) Fixed32.mul(c, c)) / Fixed32.ONE;
            assertEquals(1.0, sum, 4 * ULP, "raw=" + raw);
        }
    }

    @Test
    void sqrtStaysWithinTwoUlpOfExactReference() {
        int worst = 0;
        for (int raw = 0; raw < 1_000_000; raw += 997) {
            double exact = Math.sqrt(raw / (double) Fixed32.ONE) * Fixed32.ONE;
            worst = Math.max(worst, (int) Math.abs(Fixed32.sqrt(raw) - Math.floor(exact)));
        }
        assertTrue(worst <= 2, "sqrt worst ULP " + worst);
        assertEquals(Fixed32.ONE * 3 / 2, Fixed32.sqrt(Fixed32.ONE * 9 / 4));
        assertThrows(IllegalArgumentException.class, () -> Fixed32.sqrt(-1));
    }

    @Test
    void arithmeticSaturatesInsteadOfWrapping() {
        assertEquals(Integer.MAX_VALUE, Fixed32.add(Integer.MAX_VALUE, 1));
        assertEquals(Integer.MIN_VALUE, Fixed32.add(Integer.MIN_VALUE, -1));
        assertEquals(Fixed32.fromDouble(3.0), Fixed32.mul(Fixed32.fromDouble(1.5), Fixed32.fromDouble(2.0)));
        assertEquals(Integer.MAX_VALUE, Fixed32.fromDouble(1e12));
        assertEquals(2.5, Fixed32.toDouble(Fixed32.fromDouble(2.5)), 0.0);
        assertEquals(Fixed32.ONE * 7, Fixed32.fromInt(7));
    }
}
