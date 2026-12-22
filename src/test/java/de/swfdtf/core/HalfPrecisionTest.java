package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Die portable FP16-Rundung ({@code #5436}) muss bitgleich zur JDK-Rundung sein. */
class HalfPrecisionTest {

    @Test
    void matchesJdkRoundingIncludingTiesSubnormalsAndOverflow() {
        for (int half = 0; half <= 0xFFFF; half++) {
            float exact = Float.float16ToFloat((short) half);
            if (Float.isNaN(exact)) {
                continue;
            }
            // Der Wert selbst, seine Nachbarn und die Mitte zur nächsten Stufe.
            float middle = (exact + Float.float16ToFloat((short) (half + 1))) / 2;
            for (float value : new float[] {exact, Math.nextUp(exact), Math.nextDown(exact), middle,
                    Math.nextUp(middle), Math.nextDown(middle)}) {
                assertSame(value);
            }
        }
        float[] edgeCases = {65519.996f, 65520f, -65520f, Float.MAX_VALUE, Float.MIN_VALUE, Float.NaN,
            Float.POSITIVE_INFINITY, -0.0f};
        for (float value : edgeCases) {
            assertSame(value);
        }
    }

    private static void assertSame(float value) {
        float expected = Float.float16ToFloat(Float.floatToFloat16(value));
        assertEquals(Float.floatToIntBits(expected), Float.floatToIntBits(HalfPrecision.round(value)),
                () -> "Wert " + value);
    }
}
