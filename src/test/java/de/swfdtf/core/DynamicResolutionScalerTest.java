package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit-Tests für {@link DynamicResolutionScaler} ({@code #5480}) gegen ein flächenproportionales GPU-Kostenmodell.
 * Der Beleg mit echter GPU-Zeit steht in {@code de.swfdtf.gpu.DynamicResolutionScalerGpuTest}.
 */
class DynamicResolutionScalerTest {

    private static long cost(long fullResNanos, float scale) {
        return (long) (fullResNanos * (double) scale * scale);
    }

    @Test
    void artificialLoadIsHeldAtSixteenPointSixMsBetween70And100Percent() {
        DynamicResolutionScaler scaler = new DynamicResolutionScaler();
        long fullResNanos = 21_000_000L;
        long frame = 0;
        for (int i = 0; i < 120; i++) {
            frame = cost(fullResNanos, scaler.scale());
            scaler.update(frame);
        }
        frame = cost(fullResNanos, scaler.scale());
        assertTrue(frame <= DynamicResolutionScaler.TARGET_60HZ_NANOS, "Frame-Zeit " + frame);
        assertTrue(scaler.scale() >= 0.70f && scaler.scale() < 1.0f, "Faktor " + scaler.scale());
    }

    @Test
    void scaleNeverDropsBelowMinimumEvenUnderExtremeLoad() {
        DynamicResolutionScaler scaler = new DynamicResolutionScaler();
        for (int i = 0; i < 60; i++) {
            scaler.update(cost(60_000_000L, scaler.scale()));
        }
        assertEquals(0.70f, scaler.scale(), 1e-6);
    }

    @Test
    void scaleRecoversToFullResolutionWhenLoadDisappears() {
        DynamicResolutionScaler scaler = new DynamicResolutionScaler();
        for (int i = 0; i < 30; i++) {
            scaler.update(cost(25_000_000L, scaler.scale()));
        }
        assertTrue(scaler.scale() < 0.9f);
        for (int i = 0; i < 100; i++) {
            scaler.update(cost(8_000_000L, scaler.scale()));
        }
        assertEquals(1.0f, scaler.scale(), 1e-6);
    }

    @Test
    void steadyStateDoesNotOscillate() {
        DynamicResolutionScaler scaler = new DynamicResolutionScaler();
        for (int i = 0; i < 100; i++) {
            scaler.update(cost(21_000_000L, scaler.scale()));
        }
        float settled = scaler.scale();
        for (int i = 0; i < 50; i++) {
            scaler.update(cost(21_000_000L, scaler.scale()));
            assertEquals(settled, scaler.scale(), 0.021f);
        }
    }

    @Test
    void uiStaysNativeAndSceneTargetIsScaled() {
        DynamicResolutionScaler scaler = new DynamicResolutionScaler();
        for (int i = 0; i < 60; i++) {
            scaler.update(cost(40_000_000L, scaler.scale()));
        }
        assertEquals(1.0f, scaler.uiScale());
        assertEquals(1344, scaler.sceneWidth(1920));
        assertEquals(756, scaler.sceneHeight(1080));
    }

    @Test
    void missingMeasurementKeepsScaleAndBadArgumentsAreRejected() {
        DynamicResolutionScaler scaler = new DynamicResolutionScaler();
        assertEquals(1.0f, scaler.update(0));
        assertThrows(IllegalArgumentException.class, () -> new DynamicResolutionScaler(0, 0.7f));
        assertThrows(IllegalArgumentException.class, () -> new DynamicResolutionScaler(1, 0f));
        assertThrows(IllegalArgumentException.class, () -> new DynamicResolutionScaler(1, 1.1f));
    }
}
