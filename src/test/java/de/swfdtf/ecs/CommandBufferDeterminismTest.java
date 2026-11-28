package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für thread-lokale Deferred-CommandBuffer mit deterministischem Sync-Point-Flush ({@code #3427}).
 */
class CommandBufferDeterminismTest {

    private static final int WORKERS = 8;
    private static final int PRE_EXISTING = 4_000;
    private static final int OPS_PER_WORKER = 3_000;

    private record Snapshot(long[] spawned, long[] handles, long[] masks) {
    }

    /**
     * Akzeptanz {@code #3427}: parallele Mutationen aus 8 Worker-Threads liefern nach dem Flush exakt
     * reproduzierbare Entity-IDs und Archetypes — unabhängig vom Thread-Timing und identisch zur sequentiellen
     * Referenz.
     */
    @Test
    void parallelMutationsFromEightWorkersFlushToReproducibleIdsAndArchetypes() throws InterruptedException {
        Snapshot reference = runTrial(false, 0);
        for (int trial = 1; trial <= 5; trial++) {
            Snapshot parallel = runTrial(true, trial);
            assertArrayEquals(reference.spawned(), parallel.spawned(), "spawned ids differ in trial " + trial);
            assertArrayEquals(reference.handles(), parallel.handles(), "alive entity ids differ in trial " + trial);
            assertArrayEquals(reference.masks(), parallel.masks(), "archetypes differ in trial " + trial);
        }
        assertTrue(reference.spawned().length > WORKERS * 100);
    }

    @Test
    void deferredHandlesAreScopedToTheirBufferAndThreadBindingIsRequired() {
        CommandBufferSet set = new CommandBufferSet(2);
        assertThrows(IllegalStateException.class, set::current);
        CommandBuffer first = set.bindCurrentThread(0);
        long deferred = first.spawn(0L);
        assertTrue(EntityHandle.isDeferred(deferred));
        assertThrows(IllegalArgumentException.class, () -> set.forWorker(1).despawn(deferred));
        set.unbindCurrentThread();

        try (EcsWorld world = new EcsWorld(64)) {
            ComponentType tag = world.component("Tag", 1);
            first.addComponent(deferred, tag);
            first.despawn(deferred);
            long kept = first.spawn(tag);
            first.removeComponent(kept, tag);
            assertEquals(5, set.pendingCommands());
            long[] spawned = set.flush(world);
            assertEquals(2, spawned.length);
            assertFalse(world.isAlive(spawned[0]));
            assertTrue(world.isAlive(spawned[1]));
            assertEquals(0L, world.archetypeMask(spawned[1]));
            assertEquals(0, set.pendingCommands());
        }
    }

    private static Snapshot runTrial(boolean parallel, int jitterSeed) throws InterruptedException {
        try (EcsWorld world = new EcsWorld(PRE_EXISTING + WORKERS * OPS_PER_WORKER + 16)) {
            ComponentType[] types = {
                world.component("Position", 12),
                world.component("Velocity", 12),
                world.component("Health", 4),
                world.component("Sprite", 8),
                world.component("Collider", 16)
            };
            long[] existing = new long[PRE_EXISTING];
            for (int i = 0; i < PRE_EXISTING; i++) {
                existing[i] = world.spawn(types[0]);
            }
            CommandBufferSet buffers = new CommandBufferSet(WORKERS);
            if (parallel) {
                recordInParallel(buffers, existing, types, jitterSeed);
            } else {
                for (int worker = 0; worker < WORKERS; worker++) {
                    record(buffers.forWorker(worker), worker, existing, types, null);
                }
            }
            long[] spawned = buffers.flush(world);
            long[] alive = world.aliveEntities();
            long[] masks = new long[alive.length];
            for (int i = 0; i < alive.length; i++) {
                masks[i] = world.archetypeMask(alive[i]);
            }
            return new Snapshot(spawned, alive, masks);
        }
    }

    private static void recordInParallel(CommandBufferSet buffers, long[] existing, ComponentType[] types,
                                         int jitterSeed) throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        List<Thread> threads = new ArrayList<>();
        for (int worker = 0; worker < WORKERS; worker++) {
            int id = worker;
            Thread thread = new Thread(() -> {
                try {
                    CommandBuffer buffer = buffers.bindCurrentThread(id);
                    start.await();
                    record(buffers.current(), id, existing, types, new SplittableRandom(jitterSeed * 31L + id));
                    assertEquals(id, buffer.workerId());
                } catch (Throwable t) {
                    failure.compareAndSet(null, t);
                } finally {
                    buffers.unbindCurrentThread();
                }
            }, "ecs-worker-" + id);
            threads.add(thread);
            thread.start();
        }
        start.countDown();
        for (Thread thread : threads) {
            thread.join();
        }
        assertNull(failure.get());
    }

    private static void record(CommandBuffer buffer, int worker, long[] existing, ComponentType[] types,
                               SplittableRandom jitter) {
        SplittableRandom script = new SplittableRandom(3427L * (worker + 1));
        List<Long> mine = new ArrayList<>();
        for (int op = 0; op < OPS_PER_WORKER; op++) {
            if (jitter != null && jitter.nextInt(64) == 0) {
                if (jitter.nextBoolean()) {
                    Thread.yield();
                } else {
                    LockSupport.parkNanos(jitter.nextInt(20_000));
                }
            }
            int kind = script.nextInt(10);
            ComponentType type = types[script.nextInt(types.length)];
            if (kind < 4 || mine.isEmpty()) {
                long mask = script.nextLong() & 0b11111L;
                mine.add(buffer.spawn(mask));
            } else if (kind < 6) {
                buffer.addComponent(pick(script, mine, existing), type);
            } else if (kind < 8) {
                buffer.removeComponent(pick(script, mine, existing), type);
            } else {
                buffer.despawn(pick(script, mine, existing));
            }
        }
    }

    private static long pick(SplittableRandom script, List<Long> mine, long[] existing) {
        if (script.nextBoolean()) {
            return mine.get(script.nextInt(mine.size()));
        }
        return existing[script.nextInt(existing.length)];
    }
}
