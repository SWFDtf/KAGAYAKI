package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests für {@link ExposureMonitor} (Ziel #1778) und {@link ShadowCatcherAlpha} (Ziel #1798). */
class Ch04A8ExposureShadowCatcherTest {

    @Test
    void ch04a81778ExactlyFullScaleIsNotClippedButJustAboveIsBrightRed() {
        assertNotEquals(ExposureMonitor.CLIP_ARGB, ExposureMonitor.falseColor(1.0f));
        assertNotEquals(ExposureMonitor.CLIP_ARGB, ExposureMonitor.falseColor(0.999f));
        assertEquals(ExposureMonitor.CLIP_ARGB, ExposureMonitor.falseColor(Math.nextUp(1.0f)));
        assertEquals(ExposureMonitor.CLIP_ARGB, ExposureMonitor.falseColor(1.5f));
        assertEquals(0xFF000000, ExposureMonitor.falseColor(Float.NaN));
    }

    @Test
    void ch04a81778ClippingCountAndHistogramIgnoreNonFiniteAndCountOnlyStrictOverflow() {
        float[] values = {0.0f, 0.5f, 1.0f, 1.2f, Float.NaN, 1.0f, Math.nextUp(1.0f)};

        assertEquals(2, ExposureMonitor.clippedCount(new float[]{1.0f, Math.nextUp(1.0f), 2.0f}));
        assertEquals(2, ExposureMonitor.clippedCount(values));
        int[] bins = ExposureMonitor.histogram(values);
        assertEquals(1, bins[0]);
        assertEquals(1, bins[50]);
        assertEquals(2, bins[100]);
        int sum = 0;
        for (int b : bins) {
            sum += b;
        }
        assertEquals(4, sum);
    }

    @Test
    void ch04a81798CatcherIsTransparentOutsideShadowAndReachesZeroAtAoRadius() {
        assertEquals(0.0f, ShadowCatcherAlpha.shadowAlpha(1.0f, 1.0f, 1.0f), 0.0f);
        assertEquals(1.0f, ShadowCatcherAlpha.shadowAlpha(0.0f, 1.0f, 1.0f), 0.0f);
        assertEquals(0.5f, ShadowCatcherAlpha.shadowAlpha(0.5f, 1.0f, 1.0f), 1.0e-6f);
        assertEquals(0.0f, ShadowCatcherAlpha.ambientOcclusion(2.0, 2.0), 0.0f);
        assertEquals(0.0f, ShadowCatcherAlpha.ambientOcclusion(3.0, 2.0), 0.0f);
        assertEquals(1.0f, ShadowCatcherAlpha.ambientOcclusion(0.0, 2.0), 0.0f);
        assertEquals(0.25f, ShadowCatcherAlpha.ambientOcclusion(1.0, 2.0), 1.0e-6f);
        assertThrows(IllegalArgumentException.class, () -> ShadowCatcherAlpha.ambientOcclusion(1.0, 0.0));
    }

    @Test
    void ch04a81798PremultipliedToStraightOnExportKeepsAlphaSafe() {
        assertEquals(0.4f, ShadowCatcherAlpha.straightChannel(0.2f, 0.5f), 1.0e-6f);
        assertEquals(0.0f, ShadowCatcherAlpha.straightChannel(0.0f, 0.0f), 0.0f);
    }
}
