package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TiltShiftProfileTest {

    @Test
    void bandAndSaturationAreClampedToTheirLimits() {
        TiltShiftProfile low = new TiltShiftProfile(0.0, 0.0, -1.0);
        assertEquals(TiltShiftProfile.MIN_BAND, low.bandHalfWidth(), 0.0);
        assertEquals(TiltShiftProfile.MIN_SATURATION, low.saturation(), 0.0);

        TiltShiftProfile high = new TiltShiftProfile(0.0, 10_000.0, 10.0);
        assertEquals(TiltShiftProfile.MAX_BAND, high.bandHalfWidth(), 0.0);
        assertEquals(TiltShiftProfile.MAX_SATURATION, high.saturation(), 0.0);
    }

    @Test
    void nonFiniteValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TiltShiftProfile(Double.NaN, 4.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new TiltShiftProfile(0.0, Double.POSITIVE_INFINITY, 1.0));
    }

    @Test
    void lerpIsContinuousAcrossTheWholeRange() {
        TiltShiftProfile a = new TiltShiftProfile(0.0, 8.0, 0.5);
        TiltShiftProfile b = new TiltShiftProfile(Math.PI / 2, 64.0, 2.5);
        TiltShiftProfile previous = a;
        int steps = 1000;
        for (int i = 1; i <= steps; i++) {
            TiltShiftProfile current = a.lerp(b, i / (double) steps);
            assertTrue(Math.abs(current.angleRadians() - previous.angleRadians()) < 0.002, "Winkel springt bei " + i);
            assertTrue(Math.abs(current.bandHalfWidth() - previous.bandHalfWidth()) < 0.1, "Band springt bei " + i);
            assertTrue(Math.abs(current.saturation() - previous.saturation()) < 0.003, "Sättigung springt bei " + i);
            previous = current;
        }
        assertEquals(b, a.lerp(b, 1.0));
        assertEquals(a, a.lerp(b, -5.0), "t wird auf 0 geklemmt");
    }

    @Test
    void applyToDrivesTheFocusBandAndSaturationOfThePass() {
        TiltShiftDofPass pass = new TiltShiftDofPass(64, 64, 4);
        new TiltShiftProfile(0.0, 4.0, 1.0).applyTo(pass, 32, 32);
        assertEquals(0.0, pass.blurRadiusAt(10, 32), 0.0);
        assertTrue(pass.blurRadiusAt(32, 0) > 0.0);

        new TiltShiftProfile(Math.PI / 2, 4.0, 1.0).applyTo(pass, 10, 10);
        assertEquals(0.0, pass.blurRadiusAt(10, 0), 0.0, "Winkel π/2 legt die Fokuslinie auf x=10");
    }
}
