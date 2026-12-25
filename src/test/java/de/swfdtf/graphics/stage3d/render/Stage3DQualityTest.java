package de.swfdtf.graphics.stage3d.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Stage3DQualityTest {

    private static void run(Stage3DQuality quality, float frame, float seconds) {
        for (float t = 0; t < seconds; t += frame) {
            quality.frame(frame);
        }
    }

    @Test
    void slowFramesLowerResolutionAndShadows() {
        Stage3DQuality quality = new Stage3DQuality();
        run(quality, 1f / 30, 20);
        assertEquals(0.5f, quality.scale());
        assertEquals(512, quality.shadowSize());
    }

    @Test
    void sixtyFramesKeepFullResolution() {
        Stage3DQuality quality = new Stage3DQuality();
        run(quality, 1f / 60, 30);
        assertEquals(1f, quality.scale());
        assertEquals(2048, quality.shadowSize());
    }

    @Test
    void recoversButWaitsLongerAfterAFailedStepUp() {
        Stage3DQuality quality = new Stage3DQuality();
        run(quality, 1f / 40, 2.1f);
        float low = quality.scale();
        assertTrue(low < 1);
        run(quality, 1f / 60, 8);
        assertTrue(quality.scale() > low);
        // Die hoehere Stufe ist zu langsam: zurueck, und so bald nicht wieder.
        run(quality, 1f / 40, 1.5f);
        float back = quality.scale();
        run(quality, 1f / 60, 8);
        assertEquals(back, quality.scale());
    }

    @Test
    void gapsFromLoadingDoNotCount() {
        Stage3DQuality quality = new Stage3DQuality();
        for (int i = 0; i < 100; i++) {
            assertFalse(quality.frame(1f));
        }
        assertEquals(1f, quality.scale());
    }
}
