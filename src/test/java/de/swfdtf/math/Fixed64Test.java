package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Q32.32-Arithmetik ({@code #1098}): Multiplikation mit 128-Bit-Produkt, Addition, exakte Wurzel und Sättigung. */
class Fixed64Test {

    @Test
    void multiplicationUsesFullWidthProductAndIsExactForDyadicValues() {
        long a = Fixed64.fromDouble(1.5);
        long b = Fixed64.fromDouble(2.25);
        assertEquals(3.375, Fixed64.toDouble(Fixed64.mul(a, b)), 0.0);
        long big = Fixed64.fromLong(40_000);
        assertEquals(1.6e9, Fixed64.toDouble(Fixed64.mul(big, big)), 0.0);
    }

    @Test
    void sqrtIsFloorOfExactRootAndArithmeticSaturates() {
        long root = Fixed64.sqrt(Fixed64.fromLong(2));
        assertTrue(Math.abs(Fixed64.toDouble(root) - Math.sqrt(2.0)) < 2.0 / Fixed64.ONE);
        assertThrows(IllegalArgumentException.class, () -> Fixed64.sqrt(-1L));
        assertEquals(Long.MAX_VALUE, Fixed64.add(Long.MAX_VALUE, 1L));
        assertEquals(Long.MIN_VALUE, Fixed64.add(Long.MIN_VALUE, -1L));
        assertEquals(Long.MAX_VALUE, Fixed64.mul(Fixed64.fromLong(1L << 30), Fixed64.fromLong(1L << 30)));
    }
}
