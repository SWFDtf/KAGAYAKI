package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft die Bildratengrenze für variable Bildwiederholrate ({@code #5538}) rechnerisch. Die automatische Erkennung auf
 * einem echten VRR-Monitor ist damit nicht belegt.
 */
class VrrFrameLimitTest {

    private static final float EPS = 1e-4f;

    @Test
    void adaptiveDisplayIsLimitedThreeHertzBelowMaximum() {
        assertEquals(141f, VrrFrameLimit.limitHz(144f, VrrFrameLimit.Sync.ADAPTIVE), EPS);
        assertEquals(117f, VrrFrameLimit.limitHz(120f, VrrFrameLimit.Sync.ADAPTIVE), EPS);
    }

    @Test
    void fixedAndUnknownDisplaysKeepTheFullMaximum() {
        assertEquals(144f, VrrFrameLimit.limitHz(144f, VrrFrameLimit.Sync.FIXED), EPS);
        assertEquals(144f, VrrFrameLimit.limitHz(144f, VrrFrameLimit.Sync.UNKNOWN), EPS);
    }

    @Test
    void lowMaximumIsNotPushedBelowTheMargin() {
        assertEquals(3f, VrrFrameLimit.limitHz(3f, VrrFrameLimit.Sync.ADAPTIVE), EPS);
        assertThrows(IllegalArgumentException.class, () -> VrrFrameLimit.limitHz(0f, VrrFrameLimit.Sync.FIXED));
    }
}
