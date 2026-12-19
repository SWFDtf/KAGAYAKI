package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit-Tests für {@link IdleFrameThrottler} ({@code #5479}). Der GPU-Last-Beleg steht in
 * {@code de.swfdtf.gpu.IdleFrameThrottlerGpuTest}.
 */
class IdleFrameThrottlerTest {

    @Test
    void staticTextboxRendersOnlyOnceThenOnlyOnChange() {
        IdleFrameThrottler throttler = new IdleFrameThrottler();
        assertTrue(throttler.shouldRender(42L, false), "erster Frame wird gerendert");
        for (int i = 0; i < 100; i++) {
            assertFalse(throttler.shouldRender(42L, false));
        }
        assertTrue(throttler.shouldRender(43L, false), "Zustandsänderung rendert");
        assertFalse(throttler.shouldRender(43L, false));
        assertEquals(2, throttler.renderedFrames());
        assertEquals(101, throttler.skippedFrames());
        assertTrue(throttler.skippedRatio() > 0.9);
    }

    @Test
    void animationAlwaysRenders() {
        IdleFrameThrottler throttler = new IdleFrameThrottler();
        for (int i = 0; i < 10; i++) {
            assertTrue(throttler.shouldRender(1L, true));
        }
        assertEquals(10, throttler.renderedFrames());
    }

    @Test
    void invalidateForcesExactlyOneRender() {
        IdleFrameThrottler throttler = new IdleFrameThrottler();
        throttler.shouldRender(1L, false);
        assertFalse(throttler.shouldRender(1L, false));
        throttler.invalidate();
        assertTrue(throttler.shouldRender(1L, false));
        assertFalse(throttler.shouldRender(1L, false));
    }

    @Test
    void keepAliveRendersAfterMaxSkippedFrames() {
        IdleFrameThrottler throttler = new IdleFrameThrottler(3);
        assertTrue(throttler.shouldRender(5L, false));
        assertFalse(throttler.shouldRender(5L, false));
        assertFalse(throttler.shouldRender(5L, false));
        assertFalse(throttler.shouldRender(5L, false));
        assertTrue(throttler.shouldRender(5L, false));
    }

    @Test
    void negativeKeepAliveIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new IdleFrameThrottler(-1));
        assertEquals(0.0, new IdleFrameThrottler().skippedRatio());
    }
}
