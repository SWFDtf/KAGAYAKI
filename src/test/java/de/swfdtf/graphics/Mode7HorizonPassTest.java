package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link Mode7HorizonPass} (#1586, CPU-Referenz). */
class Mode7HorizonPassTest {

    private static final int SKY_TOP = 0xFF102040;
    private static final int SKY_HORIZON = 0xFFA0C0E0;
    private static final int GROUND_A = 0xFF305020;
    private static final int GROUND_B = 0xFF506030;

    /** Akzeptanz #1586: die Horizontlinie verschmilzt per Tiefen-Nebel mit dem Himmels-Gradienten. */
    @Test
    void groundNearHorizonFadesIntoSkyHorizonColor() {
        int w = 64;
        int h = 64;
        int horizon = 32;
        Mode7HorizonPass pass = new Mode7HorizonPass(w, h, horizon, 4.0, 2.0,
                SKY_TOP, SKY_HORIZON, GROUND_A, GROUND_B);
        int[] px = pass.render();
        for (int x = 0; x < w; x++) {
            assertTrue(channelDelta(px[horizon * w + x], SKY_HORIZON) <= 1,
                    "Horizontzeile weicht ab bei x=" + x);
        }
        assertTrue(channelDelta(px[(horizon + 1) * w], SKY_HORIZON) <= 2);
    }

    /** Der Himmel läuft oben vom Himmelston zur Horizontfarbe. */
    @Test
    void skyGradientStartsAtTopColor() {
        int w = 16;
        int h = 32;
        int[] px = new Mode7HorizonPass(w, h, 16.0, 3.0, 1.0, SKY_TOP, SKY_HORIZON, GROUND_A, GROUND_B).render();
        assertEquals(SKY_TOP, px[0]);
    }

    /** Ungültige Horizontzeilen werden abgelehnt. */
    @Test
    void horizonOutsideImageIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Mode7HorizonPass(8, 8, 8.0, 1.0, 1.0, SKY_TOP, SKY_HORIZON, GROUND_A, GROUND_B));
    }

    private static int channelDelta(int a, int b) {
        int d = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            d = Math.max(d, Math.abs(((a >> shift) & 0xFF) - ((b >> shift) & 0xFF)));
        }
        return d;
    }
}
