package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests für {@link PhysicalCameraExposure} (#1740). */
class PhysicalCameraExposureTest {

    private static final double REL = 1e-12;

    /** Bei ISO 100, f/1 und 1 s ist EV100 gleich 0 und der Multiplikator 1 / 1,2. */
    @Test
    void referenceSettingsGiveEvZeroAndExpectedMultiplier() {
        PhysicalCameraExposure cam = new PhysicalCameraExposure(100.0, 1.0, 1.0);
        assertEquals(0.0, cam.ev100(), REL);
        assertEquals(1.0 / 1.2, cam.exposureMultiplier(), REL);
    }

    /** Halbieren der Verschlusszeit von 1/60 s auf 1/120 s halbiert die Frame-Luminanz exakt. */
    @Test
    void halvingShutterHalvesFrameLuminanceExactly() {
        double scene = 250.0;
        double before = new PhysicalCameraExposure(400.0, 1.0 / 60.0, 2.8).frameLuminance(scene);
        double after = new PhysicalCameraExposure(400.0, 1.0 / 120.0, 2.8).frameLuminance(scene);
        assertEquals(0.5, after / before, REL);
    }

    /** Halbieren der Verschlusszeit halbiert die Motion-Blur-Länge exakt. */
    @Test
    void halvingShutterHalvesMotionBlurLengthExactly() {
        double velocity = 960.0;
        double before = new PhysicalCameraExposure(400.0, 1.0 / 60.0, 2.8).motionBlurLengthPx(velocity);
        double after = new PhysicalCameraExposure(400.0, 1.0 / 120.0, 2.8).motionBlurLengthPx(velocity);
        assertEquals(0.5, after / before, REL);
    }

    /** Die Blende wirkt über N²: doppelte Blendenzahl bedeutet Viertel der Belichtung. */
    @Test
    void doublingApertureQuartersExposure() {
        double f2 = new PhysicalCameraExposure(100.0, 0.01, 2.0).exposureMultiplier();
        double f4 = new PhysicalCameraExposure(100.0, 0.01, 4.0).exposureMultiplier();
        assertEquals(0.25, f4 / f2, REL);
    }

    /** Nicht positive oder unendliche Werte werden abgelehnt. */
    @Test
    void nonPositiveSettingsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PhysicalCameraExposure(0.0, 1.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new PhysicalCameraExposure(100.0, -1.0, 1.0));
        assertThrows(IllegalArgumentException.class,
                () -> new PhysicalCameraExposure(100.0, 1.0, Double.POSITIVE_INFINITY));
    }
}
