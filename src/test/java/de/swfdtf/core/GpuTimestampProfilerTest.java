package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1245} headless: Doppelpufferung, Stall-Freiheit und Pass-/Frame-Bilanz des
 * {@link GpuTimestampProfiler} mit simulierter GPU-Uhr (echter GPU-Beleg: {@code GpuTimestampProfilerGpuTest}).
 */
class GpuTimestampProfilerTest {

    /** Simulierte GPU: Zeitstempel werden erst nach {@code latencyFrames} „verfügbar“. */
    private static final class FakeGpu implements GpuTimestampProfiler.IntervalQueries {
        final Map<Integer, long[]> intervals = new HashMap<>();
        final Map<Integer, Long> readyAtFrame = new HashMap<>();
        long gpuClock;
        long cpuFrame;
        int latencyFrames;
        int blockingReads;

        @Override
        public int create() {
            intervals.put(intervals.size(), new long[2]);
            return intervals.size() - 1;
        }

        @Override
        public void delete(int interval) {
            intervals.remove(interval);
        }

        @Override
        public void begin(int interval) {
            intervals.get(interval)[0] = gpuClock;
        }

        @Override
        public void end(int interval) {
            intervals.get(interval)[1] = gpuClock;
            readyAtFrame.put(interval, cpuFrame + latencyFrames);
        }

        @Override
        public boolean available(int interval) {
            return readyAtFrame.getOrDefault(interval, Long.MAX_VALUE) <= cpuFrame;
        }

        @Override
        public long nanos(int interval) {
            if (!available(interval)) {
                blockingReads++;
            }
            long[] i = intervals.get(interval);
            return i[1] - i[0];
        }
    }

    @Test
    void doubleBufferedPassesSumToFrameTimeWithoutBlockingReads() {
        FakeGpu gpu = new FakeGpu();
        gpu.latencyFrames = 1;
        List<GpuTimestampProfiler.FrameTiming> out = new ArrayList<>();
        try (GpuTimestampProfiler profiler = new GpuTimestampProfiler(gpu, 2)) {
            for (int f = 0; f < 50; f++) {
                gpu.cpuFrame = f;
                profiler.beginFrame();
                for (GpuTimestampProfiler.Pass p : GpuTimestampProfiler.Pass.values()) {
                    gpu.gpuClock += 3_000;
                    profiler.beginPass(p);
                    gpu.gpuClock += 100_000L * (p.ordinal() + 1);
                    profiler.endPass(p);
                }
                gpu.gpuClock += 2_000;
                profiler.endFrame();
                profiler.poll().ifPresent(out::add);
            }
            assertEquals(48, out.size());
            assertEquals(0, profiler.droppedFrames());
        }
        assertEquals(0, gpu.blockingReads, "kein blockierendes GL_QUERY_RESULT");
        for (GpuTimestampProfiler.FrameTiming t : out) {
            assertEquals(1_500_000, t.sumPassNanos());
            assertEquals(1_517_000, t.frameNanos());
            assertTrue(t.deviation() <= 0.05, "Abweichung " + t.deviation());
        }
    }

    @Test
    void lateResultsAreDroppedInsteadOfStalling() {
        FakeGpu gpu = new FakeGpu();
        gpu.latencyFrames = 5;
        try (GpuTimestampProfiler profiler = new GpuTimestampProfiler(gpu, 2)) {
            for (int f = 0; f < 10; f++) {
                gpu.cpuFrame = f;
                profiler.beginFrame();
                profiler.beginPass(GpuTimestampProfiler.Pass.GEOMETRY);
                gpu.gpuClock += 1000;
                profiler.endPass(GpuTimestampProfiler.Pass.GEOMETRY);
                profiler.endFrame();
            }
            assertEquals(8, profiler.droppedFrames());
            assertFalse(profiler.poll().isPresent());
            gpu.cpuFrame = 100;
            profiler.collectAvailable();
            assertEquals(1000, profiler.poll().orElseThrow().pass(GpuTimestampProfiler.Pass.GEOMETRY));
            assertThrows(IllegalStateException.class, () -> profiler.endPass(GpuTimestampProfiler.Pass.TEXT));
        }
        assertEquals(0, gpu.blockingReads);
    }
}
