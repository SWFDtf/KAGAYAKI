package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4624}: 3 Frames-in-Flight laufen 10 000 Frames (mit asynchronen Uploads auf einer
 * eigenen Transfer-Queue) ohne CPU-GPU-Hazard laut {@link SynchronizationValidator}.
 */
class TimelineFrameSchedulerTest {

    private static void gpuWork(long nanos) {
        long end = System.nanoTime() + nanos;
        while (System.nanoTime() < end) {
            Thread.onSpinWait();
        }
    }

    @Test
    void threeFramesInFlightRunTenThousandFramesWithoutSynchronizationHazards() {
        SynchronizationValidator validator = new SynchronizationValidator();
        AtomicLong gpuFrames = new AtomicLong();
        AtomicLong lastGpuFrame = new AtomicLong();
        long[] orderViolations = new long[1];
        try (TimelineFrameScheduler.SimulatedQueue graphics = new TimelineFrameScheduler.SimulatedQueue("graphics");
             TimelineFrameScheduler.SimulatedQueue transfer = new TimelineFrameScheduler.SimulatedQueue("transfer")) {
            TimelineFrameScheduler scheduler = new TimelineFrameScheduler(3, graphics, transfer, validator);
            for (int i = 0; i < 10_000; i++) {
                TimelineFrameScheduler.Frame frame = scheduler.beginFrame();
                if (i % 4 == 0) {
                    scheduler.uploadAsync(() -> gpuWork(15_000));
                }
                long n = frame.number();
                scheduler.submitFrame(frame, () -> {
                    if (lastGpuFrame.getAndSet(n) != n - 1) {
                        orderViolations[0]++;
                    }
                    gpuWork(20_000);
                    gpuFrames.incrementAndGet();
                });
            }
            scheduler.close();
            assertNull(graphics.failure());
            assertNull(transfer.failure());
            assertEquals(10_000, gpuFrames.get());
            assertEquals(10_000, scheduler.graphicsTimeline().value());
            assertEquals(2_500, scheduler.transferTimeline().value());
            assertEquals(0, orderViolations[0]);
            assertTrue(scheduler.maxFramesInFlight() <= 3, "max " + scheduler.maxFramesInFlight());
            assertTrue(scheduler.maxFramesInFlight() >= 2, "CPU und GPU sollen sich überlappen");
            assertTrue(scheduler.cpuWaits() > 0, "CPU muss bei voller Pipeline auf die Timeline warten");
        }
        assertEquals(List.of(), validator.hazards());
        assertTrue(validator.checks() >= 10_000 * 3L);
    }

    @Test
    void validatorDetectsHazardsWhenSynchronizationIsMissing() throws InterruptedException {
        SynchronizationValidator validator = new SynchronizationValidator();
        CountDownLatch gpuStarted = new CountDownLatch(1);
        CountDownLatch hostWrote = new CountDownLatch(1);
        try (TimelineFrameScheduler.SimulatedQueue queue = new TimelineFrameScheduler.SimulatedQueue("raw")) {
            validator.hostWrite("ring", 1);
            // GPU liest den Ring, die CPU überschreibt ihn ohne Warten auf die Timeline → WRITE_AFTER_READ.
            queue.submit2(new TimelineFrameScheduler.SubmitInfo2(List.of(), () -> {
                validator.deviceReadBegin("ring", 1);
                gpuStarted.countDown();
                try {
                    hostWrote.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                validator.deviceReadEnd("ring", 1);
            }, List.of()));
            assertTrue(gpuStarted.await(5, TimeUnit.SECONDS));
            validator.hostWrite("ring", 2);
            hostWrote.countDown();
            // Lesen eines Uploads ohne Warten auf die Transfer-Timeline → READ_AFTER_WRITE.
            TimelineSemaphore done = new TimelineSemaphore("done", 0);
            queue.submit2(new TimelineFrameScheduler.SubmitInfo2(List.of(), () -> {
                validator.deviceReadBegin("upload-7", 7);
                validator.deviceReadEnd("upload-7", 7);
            }, List.of(new TimelineFrameScheduler.SemaphoreSubmitInfo(done, 1,
                    TimelineFrameScheduler.PipelineStage.ALL_COMMANDS.mask()))));
            done.await(1);
        }
        List<SynchronizationValidator.Hazard> hazards = validator.hazards();
        assertTrue(hazards.stream().anyMatch(h -> h.type() == SynchronizationValidator.HazardType.WRITE_AFTER_READ
                && h.resource().equals("ring")), hazards.toString());
        assertTrue(hazards.stream().anyMatch(h -> h.type() == SynchronizationValidator.HazardType.READ_AFTER_WRITE
                && h.resource().equals("upload-7")), hazards.toString());
    }

    @Test
    void timelineSemaphoreIsMonotonicAndSchedulerChecksFrameProtocol() {
        TimelineSemaphore sem = new TimelineSemaphore("t", 5);
        assertThrows(IllegalStateException.class, () -> sem.signal(5));
        sem.signal(6);
        assertFalse(sem.await(6));
        assertEquals(6, sem.value());
        try (TimelineFrameScheduler.SimulatedQueue q = new TimelineFrameScheduler.SimulatedQueue("q")) {
            TimelineFrameScheduler scheduler = new TimelineFrameScheduler(2, q, q, new SynchronizationValidator());
            TimelineFrameScheduler.Frame frame = scheduler.beginFrame();
            assertThrows(IllegalStateException.class, scheduler::beginFrame);
            assertThrows(IllegalArgumentException.class, () -> scheduler.submitFrame(
                    new TimelineFrameScheduler.Frame(99, 1, "x"), () -> { }));
            scheduler.submitFrame(frame, () -> { });
            scheduler.waitIdle();
            assertEquals(1, scheduler.graphicsTimeline().value());
        }
        try (TimelineFrameScheduler.SimulatedQueue a = new TimelineFrameScheduler.SimulatedQueue("a")) {
            assertThrows(IllegalArgumentException.class,
                    () -> new TimelineFrameScheduler(0, a, a, new SynchronizationValidator()));
        }
    }
}
