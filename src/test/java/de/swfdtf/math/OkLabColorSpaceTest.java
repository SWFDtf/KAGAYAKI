package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link OkLabColorSpace} (Ziel {@code #1584}). */
class OkLabColorSpaceTest {

    @Test
    void roundTripSrgbOklabSrgbStaysBelowOneMillionth() {
        double maxErr = 0;
        int steps = 32;
        for (int ir = 0; ir <= steps; ir++) {
            for (int ig = 0; ig <= steps; ig++) {
                for (int ib = 0; ib <= steps; ib++) {
                    double r = ir / (double) steps;
                    double g = ig / (double) steps;
                    double b = ib / (double) steps;
                    double[] lab = OkLabColorSpace.srgbToOklab(r, g, b, null);
                    double[] back = OkLabColorSpace.oklabToSrgb(lab[0], lab[1], lab[2], null);
                    maxErr = Math.max(maxErr, Math.abs(back[0] - r));
                    maxErr = Math.max(maxErr, Math.abs(back[1] - g));
                    maxErr = Math.max(maxErr, Math.abs(back[2] - b));
                }
            }
        }
        assertTrue(maxErr < 1e-6, "maximaler Round-Trip-Fehler " + maxErr);
    }

    @Test
    void whiteAndBlackHaveExpectedLightness() {
        double[] white = OkLabColorSpace.srgbToOklab(1, 1, 1, null);
        double[] black = OkLabColorSpace.srgbToOklab(0, 0, 0, null);
        assertEquals(1.0, white[0], 1e-6);
        assertEquals(0.0, black[0], 1e-9);
        assertEquals(0.0, white[1], 1e-6);
        assertEquals(0.0, white[2], 1e-6);
    }

    @Test
    void oklchRoundTripMatchesOklab() {
        double[] lab = OkLabColorSpace.srgbToOklab(0.8, 0.3, 0.1, null);
        double[] lch = OkLabColorSpace.oklabToOklch(lab[0], lab[1], lab[2], null);
        double[] back = OkLabColorSpace.oklchToOklab(lch[0], lch[1], lch[2], null);
        assertEquals(lab[0], back[0], 1e-12);
        assertEquals(lab[1], back[1], 1e-12);
        assertEquals(lab[2], back[2], 1e-12);
        assertTrue(lch[2] >= 0 && lch[2] < 2 * Math.PI);
    }

    @Test
    void complementaryMidpointKeepsChromaInsteadOfGrey() {
        double[] mid = OkLabColorSpace.mixSrgb(1, 0, 0, 0, 1, 1, 0.5);
        double[] lab = OkLabColorSpace.srgbToOklab(mid[0], mid[1], mid[2], null);
        double chroma = Math.hypot(lab[1], lab[2]);
        assertTrue(chroma > 0.02, "Mitte zwischen Komplementärfarben ist grau: C=" + chroma);
    }

    @Test
    void mixEndpointsReturnInputColors() {
        double[] start = OkLabColorSpace.mixSrgb(0.2, 0.4, 0.6, 0.9, 0.1, 0.5, 0.0);
        double[] end = OkLabColorSpace.mixSrgb(0.2, 0.4, 0.6, 0.9, 0.1, 0.5, 1.0);
        assertEquals(0.2, start[0], 1e-6);
        assertEquals(0.4, start[1], 1e-6);
        assertEquals(0.6, start[2], 1e-6);
        assertEquals(0.9, end[0], 1e-6);
        assertEquals(0.1, end[1], 1e-6);
        assertEquals(0.5, end[2], 1e-6);
    }

    @Test
    void negativeChromaAndOutOfRangeMixAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> OkLabColorSpace.oklchToOklab(0.5, -0.1, 0, null));
        assertThrows(IllegalArgumentException.class,
                () -> OkLabColorSpace.mixSrgb(0, 0, 0, 1, 1, 1, 1.5));
    }
}
