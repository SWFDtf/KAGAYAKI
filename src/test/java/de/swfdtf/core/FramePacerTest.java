package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * #5539: {@link FramePacer} gegen ein simuliertes 120-Hz-Display. Das ersetzt keine Messung an echter 120-Hz-Hardware.
 */
class FramePacerTest {

    private static final double PERIOD = 1e9 / 119.88;

    @Test
    void fortyFpsOnSimulated120HzKeepsIntervalsStable() {
        FramePacer pacer = new FramePacer(120.0, 40.0);
        assertEquals(3, pacer.vblanksPerFrame());
        Random random = new Random(5539);
        long now = 1_000_000L;
        long previous = 0;
        long min = Long.MAX_VALUE;
        long max = 0;
        for (int frame = 0; frame < 2_000; frame++) {
            now = pacer.frameStartNanos(now);
            long cost = 5_000_000L + random.nextInt(7_000_000);
            pacer.recordFrameCost(cost);
            long swap = Math.max(now + cost, pacer.earliestSwapNanos());
            long vblank = (long) (Math.floor(swap / PERIOD) + 1);
            long present = Math.round(vblank * PERIOD) + random.nextInt(200_000) - 100_000;
            pacer.recordPresent(present);
            if (frame > 100) {
                min = Math.min(min, present - previous);
                max = Math.max(max, present - previous);
            }
            previous = present;
            now = present;
        }
        assertTrue(max - min < 1_000_000, "Schwankung " + (max - min) + " ns");
        assertEquals(3 * PERIOD, (max + min) / 2.0, 500_000.0);
        assertEquals(PERIOD, pacer.estimatedPeriodNanos(), 20_000.0);
    }

    @Test
    void roundsDownToVsyncMultiple() {
        assertEquals(1, new FramePacer(60.0, 60.0).vblanksPerFrame());
        assertEquals(2, new FramePacer(60.0, 40.0).vblanksPerFrame());
        assertEquals(1, new FramePacer(59.94, 60.0).vblanksPerFrame());
    }
}
