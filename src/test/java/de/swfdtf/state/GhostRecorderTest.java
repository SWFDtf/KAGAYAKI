package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den Ring-Buffer-Ghost-Recorder ({@code #1111}).
 */
class GhostRecorderTest {

    private static final double OMEGA = 2 * Math.PI / 4.0;

    private static float[] truth(double seconds) {
        return new float[] {
            (float) (100 * Math.cos(OMEGA * seconds)),
            (float) (50 * Math.sin(OMEGA * seconds)),
            (float) (OMEGA * seconds),
        };
    }

    private static void recordSixtySeconds(GhostRecorder recorder, int ticks) {
        for (int t = 0; t < ticks; t++) {
            float[] p = truth(t / (double) GhostRecorder.TICKS_PER_SECOND);
            recorder.record(p[0], p[1], p[2], (byte) (t % 4));
        }
    }

    @Test
    void sixtySecondGhostFitsBudgetAndInterpolatesWithinHalfPixel() {
        GhostRecorder recorder = new GhostRecorder(60);
        recordSixtySeconds(recorder, 60 * GhostRecorder.TICKS_PER_SECOND);

        assertTrue(recorder.memoryBytes() < 200 * 1024);
        Random random = new Random(7);
        double maxError = 0;
        for (int i = 0; i < 2_000; i++) {
            double tick = recorder.firstTick() + 1 + random.nextDouble()
                    * (recorder.lastTick() - recorder.firstTick() - 3);
            float[] got = recorder.sampleAt(tick);
            float[] want = truth(tick / GhostRecorder.TICKS_PER_SECOND);
            maxError = Math.max(maxError, Math.hypot(got[0] - want[0], got[1] - want[1]));
        }
        assertTrue(maxError < 0.5, "max error " + maxError);
    }

    @Test
    void ringOverwritesOldestFramesAndKeepsAnimationState() {
        GhostRecorder recorder = new GhostRecorder(60);
        recordSixtySeconds(recorder, 130 * GhostRecorder.TICKS_PER_SECOND);

        assertEquals(70 * GhostRecorder.TICKS_PER_SECOND, recorder.firstTick());
        assertEquals(130 * GhostRecorder.TICKS_PER_SECOND - 1, recorder.lastTick());
        long tick = 100L * GhostRecorder.TICKS_PER_SECOND + 17;
        assertEquals((byte) (tick % 4), recorder.animAt(tick));
        float[] got = recorder.sampleAt(tick);
        float[] want = truth(tick / (double) GhostRecorder.TICKS_PER_SECOND);
        assertEquals(want[0], got[0], 0.5f);
        assertEquals(want[1], got[1], 0.5f);
    }

    @Test
    void sampleBeforeRecordingIsRejected() {
        assertThrows(IllegalStateException.class, () -> new GhostRecorder(1).sampleAt(0));
    }
}
