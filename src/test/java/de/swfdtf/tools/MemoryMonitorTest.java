package de.swfdtf.tools;

import de.swfdtf.core.VramTracker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Headless-Teil zu {@code #1246}; die echte Texturallokation prüft {@code MemoryMonitorGpuTest}. */
@Timeout(30)
class MemoryMonitorTest {

    @Test
    void timeSeriesHoldsHeapAllocationRateGcAndVram() throws InterruptedException {
        VramTracker tracker = new VramTracker();
        try (MemoryMonitor monitor = new MemoryMonitor(tracker, 3)) {
            monitor.sample();
            byte[][] garbage = new byte[64][];
            for (int i = 0; i < garbage.length; i++) {
                garbage[i] = new byte[1 << 20];
            }
            System.gc();
            tracker.allocate(VramTracker.Kind.TEXTURE, 1, 16L << 20);
            tracker.allocate(VramTracker.Kind.BUFFER, 1, 4096);
            MemoryMonitor.Sample sample = monitor.sample();
            assertTrue(garbage[63].length > 0 && sample.heapUsed() > 0);
            assertTrue(!sample.heapUsedByPool().isEmpty());
            assertTrue(sample.allocationMbPerSecond() > 0);
            assertTrue(sample.gcCount() >= 1, "System.gc sichtbar");
            assertEquals(16L << 20, sample.textureBytes());
            assertEquals(4096, sample.bufferBytes());

            CountDownLatch latch = new CountDownLatch(4);
            monitor.addListener(s -> latch.countDown());
            monitor.start(10);
            assertTrue(latch.await(10, TimeUnit.SECONDS));
            assertThrows(IllegalStateException.class, () -> monitor.start(10));
            List<MemoryMonitor.Sample> series = monitor.series();
            assertEquals(3, series.size(), "Kapazität begrenzt");
            assertTrue(series.get(0).nanos() < series.get(2).nanos());
        }
    }

    @Test
    void trackerReplacesAndReleases() {
        VramTracker tracker = new VramTracker();
        tracker.allocate(VramTracker.Kind.TEXTURE, 7, 100);
        tracker.allocate(VramTracker.Kind.TEXTURE, 7, 300);
        assertEquals(300, tracker.bytes(VramTracker.Kind.TEXTURE));
        assertEquals(0, tracker.bytes(VramTracker.Kind.BUFFER));
        tracker.release(VramTracker.Kind.TEXTURE, 7);
        tracker.release(VramTracker.Kind.TEXTURE, 7);
        assertEquals(0, tracker.bytes(VramTracker.Kind.TEXTURE));
    }
}
