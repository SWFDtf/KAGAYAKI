package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt den pure-Java-Anteil von {@code #5531}: Die Jitter-Messung liefert für simulierte Anzeigezeitpunkte die
 * erwartete Größe. Der Messlauf unter iOS und macOS mit Metal ist nicht Teil dieses Tests.
 */
class FramePacingJitterTest {

    private static final long FRAME_NANOS = 16_666_667L;

    @Test
    void perfectlyRegularFramesHaveZeroJitter() {
        FramePacingJitter jitter = new FramePacingJitter(10);
        for (int i = 0; i < 20; i++) {
            jitter.frameShown(i * FRAME_NANOS);
        }

        assertEquals(0.0, jitter.jitterMillis(), 1e-9);
        assertTrue(jitter.withinLimit(0.5));
    }

    @Test
    void alternatingIntervalsWithQuarterMillisecondSpreadStayBelowLimit() {
        FramePacingJitter jitter = new FramePacingJitter(10);
        long now = 0;
        for (int i = 0; i < 20; i++) {
            jitter.frameShown(now);
            now += (i % 2 == 0) ? 16_400_000L : 16_900_000L;
        }

        assertEquals(0.25, jitter.jitterMillis(), 0.01);
        assertTrue(jitter.withinLimit(0.5));
    }

    @Test
    void largeStallExceedsLimit() {
        FramePacingJitter jitter = new FramePacingJitter(4);
        long now = 0;
        for (int i = 0; i < 6; i++) {
            jitter.frameShown(now);
            now += (i == 3) ? 50_000_000L : FRAME_NANOS;
        }

        assertFalse(jitter.withinLimit(0.5));
    }

    @Test
    void fewerThanTwoIntervalsReportZeroAndInvalidWindowIsRejected() {
        FramePacingJitter jitter = new FramePacingJitter(3);
        jitter.frameShown(0L);
        jitter.frameShown(FRAME_NANOS);

        assertEquals(0.0, jitter.jitterMillis());
        assertThrows(IllegalArgumentException.class, () -> new FramePacingJitter(1));
    }
}
