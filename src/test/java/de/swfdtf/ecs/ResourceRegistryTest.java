package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die Singleton-Resource-Registry mit RW-Lock-Guards und Scheduler-Integration ({@code #3436}).
 */
class ResourceRegistryTest {

    private static final int FRAMES = 50;

    /** Test-Ressource {@code Time}. */
    static final class Time {
        private double elapsed;
    }

    /** Gemeinsamer Beobachtungszustand eines Frames. */
    static final class Probe {
        private final AtomicInteger activeReaders = new AtomicInteger();
        private final AtomicBoolean writerActive = new AtomicBoolean();
        private final AtomicBoolean violation = new AtomicBoolean();
        private final AtomicInteger readersOverlapped = new AtomicInteger();
        private volatile CountDownLatch bothReadersInside = new CountDownLatch(2);
    }

    private static Probe probe;

    @ReadResource(Time.class)
    static final class AnimationSystem implements EcsSystem {
        @Override
        public void update(EcsWorld world, double deltaSeconds) {
            readWhileOtherReaderIsInside(world);
        }
    }

    @ReadResource(Time.class)
    static final class AudioClockSystem implements EcsSystem {
        @Override
        public void update(EcsWorld world, double deltaSeconds) {
            readWhileOtherReaderIsInside(world);
        }
    }

    @WriteResource(Time.class)
    static final class TimeAdvanceSystem implements EcsSystem {
        @Override
        public void update(EcsWorld world, double deltaSeconds) {
            try (ResourceRegistry.Guard<Time> time = world.resources().write(Time.class)) {
                if (!probe.writerActive.compareAndSet(false, true) || probe.activeReaders.get() != 0) {
                    probe.violation.set(true);
                }
                time.get().elapsed += deltaSeconds;
                probe.writerActive.set(false);
            }
        }
    }

    private static void readWhileOtherReaderIsInside(EcsWorld world) {
        try (ResourceRegistry.Guard<Time> time = world.resources().read(Time.class)) {
            probe.activeReaders.incrementAndGet();
            if (probe.writerActive.get()) {
                probe.violation.set(true);
            }
            CountDownLatch latch = probe.bothReadersInside;
            latch.countDown();
            try {
                // Beide Leser halten gleichzeitig ihren Read-Guard: nur bei echter Parallelität erreichbar.
                if (latch.await(5, TimeUnit.SECONDS)) {
                    probe.readersOverlapped.incrementAndGet();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (time.get().elapsed < 0) {
                probe.violation.set(true);
            }
            probe.activeReaders.decrementAndGet();
        }
    }

    /**
     * Akzeptanz {@code #3436}: Zwei Systeme mit {@code @ReadResource(Time)} laufen parallel, während
     * {@code @WriteResource(Time)} exklusiv serialisiert wird.
     */
    @Test
    void twoReadersOfTimeRunInParallelWhileTheWriterIsSerializedExclusively() throws Exception {
        String timeKey = SystemScheduler.resourceKey(Time.class);
        SystemScheduler.Schedule schedule = new SystemScheduler()
                .add(new AnimationSystem())
                .add(new TimeAdvanceSystem())
                .add(new AudioClockSystem())
                .build();
        assertEquals(List.of(List.of("AnimationSystem"), List.of("TimeAdvanceSystem"), List.of("AudioClockSystem")),
                schedule.batches(), "registration order puts the writer between the readers");

        SystemScheduler.Schedule parallel = new SystemScheduler()
                .add(new AnimationSystem())
                .add(new AudioClockSystem())
                .add(new TimeAdvanceSystem())
                .build();
        assertEquals(List.of(List.of("AnimationSystem", "AudioClockSystem"), List.of("TimeAdvanceSystem")),
                parallel.batches());
        assertTrue(parallel.conflicts().contains(new SystemScheduler.Conflict("AnimationSystem", "TimeAdvanceSystem",
                SystemScheduler.ConflictKind.READ_WRITE, timeKey)));
        assertTrue(parallel.conflicts().contains(new SystemScheduler.Conflict("AudioClockSystem",
                "TimeAdvanceSystem", SystemScheduler.ConflictKind.READ_WRITE, timeKey)));
        assertFalse(parallel.conflicts().stream().anyMatch(c -> c.first().equals("AnimationSystem")
                && c.second().equals("AudioClockSystem")), "two readers never conflict");

        ExecutorService executor = Executors.newFixedThreadPool(4);
        try (EcsWorld world = new EcsWorld(16)) {
            world.resources().insert(Time.class, new Time());
            for (int frame = 0; frame < FRAMES; frame++) {
                probe = new Probe();
                parallel.run(world, 0.5, executor);
                assertEquals(2, probe.readersOverlapped.get(), "both readers held Time concurrently");
                assertFalse(probe.violation.get(), "writer must be exclusive");
            }
            try (ResourceRegistry.Guard<Time> time = world.resources().read(Time.class)) {
                assertEquals(FRAMES * 0.5, time.get().elapsed, 1e-9);
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void writeGuardExcludesReadersAtRuntime() throws Exception {
        ResourceRegistry resources = new ResourceRegistry();
        resources.insert(Time.class, new Time());
        CountDownLatch readerDone = new CountDownLatch(1);
        AtomicBoolean readerSawWriter = new AtomicBoolean();
        AtomicBoolean writerHolding = new AtomicBoolean();
        Thread reader;
        try (ResourceRegistry.Guard<Time> write = resources.write(Time.class)) {
            assertTrue(write.isExclusive());
            writerHolding.set(true);
            reader = new Thread(() -> {
                try (ResourceRegistry.Guard<Time> read = resources.read(Time.class)) {
                    readerSawWriter.set(writerHolding.get());
                    read.get();
                }
                readerDone.countDown();
            });
            reader.start();
            assertFalse(readerDone.await(200, TimeUnit.MILLISECONDS), "reader must block while writer holds Time");
            write.get().elapsed = 1.0;
            writerHolding.set(false);
        }
        assertTrue(readerDone.await(5, TimeUnit.SECONDS));
        reader.join();
        assertFalse(readerSawWriter.get());
        try (ResourceRegistry.Guard<Time> read = resources.read(Time.class)) {
            assertThrows(IllegalStateException.class, () -> read.set(new Time()));
        }
        assertThrows(IllegalArgumentException.class, () -> resources.read(String.class));
    }
}
