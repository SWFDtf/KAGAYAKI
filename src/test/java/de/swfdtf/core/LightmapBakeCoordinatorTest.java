package de.swfdtf.core;

import de.swfdtf.graphics.PathTracedLightmapBaker;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link LightmapBakeCoordinator} ({@code #1754}). */
class LightmapBakeCoordinatorTest {

    private static final int TEXELS_PER_SIDE = 4;
    private static final int SAMPLES = 16;
    private static final int BATCH = 4;

    @Test
    void backgroundBatchesMatchSingleForegroundPassBitForBit() throws InterruptedException {
        PathTracedLightmapBaker foreground = baker();
        foreground.accumulate(SAMPLES);
        float[] expected = foreground.image();

        try (LightmapBakeCoordinator coordinator = new LightmapBakeCoordinator(baker())) {
            coordinator.start(SAMPLES, BATCH);
            assertTrue(coordinator.await(60, TimeUnit.SECONDS));

            assertEquals(SAMPLES, coordinator.completedSamples());
            assertArrayEquals(expected, coordinator.image());
        }
    }

    @Test
    void imageIsRejectedWhileBakeRunsAndCancelStopsBetweenBlocks() throws InterruptedException {
        int huge = 5_000_000;
        try (LightmapBakeCoordinator coordinator = new LightmapBakeCoordinator(baker())) {
            coordinator.start(huge, 1);
            assertThrows(IllegalStateException.class, coordinator::image);
            assertThrows(IllegalStateException.class, () -> coordinator.start(10, 1));

            coordinator.cancel();
            assertTrue(coordinator.await(60, TimeUnit.SECONDS));

            assertTrue(coordinator.completedSamples() < huge, "Abbruch muss den Job vor dem Ende stoppen");
            assertTrue(coordinator.image().length > 0, "Bild nach Abbruch muss verfügbar sein");
        }
    }

    @Test
    void invalidSampleCountsAreRejected() {
        try (LightmapBakeCoordinator coordinator = new LightmapBakeCoordinator(baker())) {
            assertThrows(IllegalArgumentException.class, () -> coordinator.start(0, 1));
            assertThrows(IllegalArgumentException.class, () -> coordinator.start(1, 0));
        }
    }

    private static PathTracedLightmapBaker baker() {
        return new PathTracedLightmapBaker(PathTracedLightmapBaker.cornellBox(), TEXELS_PER_SIDE, true, 3, 1, 1754L);
    }
}
