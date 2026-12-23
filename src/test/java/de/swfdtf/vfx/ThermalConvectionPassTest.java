package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1592}. */
class ThermalConvectionPassTest {

    private static final float EX = 100f;
    private static final float EY = 200f;
    private static final float HALF = 0.4f;
    private static final float H = 80f;

    @Test
    void distortionIsExactlyZeroOutsideTheConvectionCone() {
        ThermalConvectionPass pass = new ThermalConvectionPass(EX, EY, HALF, H, 30f);
        float[] d = new float[2];
        float edge = (float) Math.tan(HALF);
        for (float up = 2f; up < H - 2f; up += 5f) {
            float outside = EX + up * edge + 1.5f;
            pass.displacement(outside, EY - up, 0.7f, d);
            assertEquals(0f, d[0], 0f, "Verschiebung außerhalb des Kegels muss exakt null sein");
            assertEquals(0f, d[1], 0f);
            assertFalse(pass.inCone(outside, EY - up));
        }
        pass.displacement(EX, EY + 10f, 0.7f, d);
        assertEquals(0f, d[0], 0f, "unterhalb des Emitters gibt es keine Verzerrung");
    }

    @Test
    void distortionIsPresentInsideConeAndMovesUpwardOverTime() {
        ThermalConvectionPass pass = new ThermalConvectionPass(EX, EY, HALF, H, 30f);
        float[] a = new float[2];
        float[] b = new float[2];
        boolean nonZero = false;
        boolean changed = false;
        for (float up = 4f; up < H - 4f; up += 4f) {
            for (float dx = -2f; dx <= 2f; dx += 1f) {
                pass.displacement(EX + dx, EY - up, 0.0f, a);
                pass.displacement(EX + dx, EY - up, 0.2f, b);
                nonZero |= a[0] != 0f || a[1] != 0f;
                changed |= a[0] != b[0] || a[1] != b[1];
            }
        }
        assertTrue(nonZero, "im Kegel muss verzerrt werden");
        assertTrue(changed, "die Streifen müssen sich mit der Zeit bewegen");
        assertThrows(IllegalArgumentException.class, () -> new ThermalConvectionPass(0f, 0f, 2f, 1f, 1f));
    }
}
