package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die generationelle Entity-ID-Registry ({@code #3422}).
 */
class EntityRegistryTest {

    @Test
    void handleLayoutPacksIndexGenerationAndFlags() {
        long handle = EntityHandle.pack(123_456, EntityHandle.MAX_GENERATION, 0xA5);
        assertEquals(123_456, EntityHandle.index(handle));
        assertEquals(EntityHandle.MAX_GENERATION, EntityHandle.generation(handle));
        assertEquals(0xA5, EntityHandle.flags(handle));
        assertTrue(EntityHandle.isDeferred(handle));
        long cleared = EntityHandle.withFlags(handle, 0);
        assertEquals(0, EntityHandle.flags(cleared));
        assertEquals(123_456, EntityHandle.index(cleared));
        assertThrows(IllegalArgumentException.class, () -> EntityHandle.pack(0, 1 << 24, 0));
        assertThrows(IllegalArgumentException.class, () -> EntityHandle.pack(0, 1, 256));
        assertFalse(new EntityRegistry(4).isAlive(EntityHandle.NULL));
    }

    /**
     * Akzeptanz {@code #3422}: 1 Mio. Spawn/Despawn-Zyklen, 0 falsche {@code isAlive()}-Treffer auf veraltete
     * Handles.
     */
    @Test
    void millionSpawnDespawnCyclesProduceZeroStaleAliveHits() {
        int cycles = 1_000_000;
        int liveSetSize = 1024;
        EntityRegistry registry = new EntityRegistry(liveSetSize + 1);
        SplittableRandom random = new SplittableRandom(3422);
        long[] live = new long[liveSetSize];
        for (int i = 0; i < liveSetSize; i++) {
            live[i] = registry.spawn(i & 0x7F);
        }
        long[] stale = new long[cycles];
        int falseHits = 0;
        for (int cycle = 0; cycle < cycles; cycle++) {
            int victim = random.nextInt(liveSetSize);
            long old = live[victim];
            assertTrue(registry.despawn(old));
            stale[cycle] = old;
            live[victim] = registry.spawn();
            if (registry.isAlive(old)) {
                falseHits++;
            }
            if (registry.despawn(old)) {
                falseHits++;
            }
        }
        for (long handle : stale) {
            if (registry.isAlive(handle)) {
                falseHits++;
            }
        }
        assertEquals(0, falseHits, "stale handles must never be reported alive");
        for (long handle : live) {
            assertTrue(registry.isAlive(handle));
        }
        assertEquals(liveSetSize, registry.aliveCount());
        assertTrue(registry.highWater() <= liveSetSize + 1, "slots must be recycled, not leaked");
    }

    @Test
    void exhaustedGenerationRetiresSlotInsteadOfWrappingAround() {
        EntityRegistry registry = new EntityRegistry(1);
        long first = registry.spawn();
        long previous = first;
        int spawned = 1;
        while (true) {
            registry.despawn(previous);
            if (registry.retiredSlots() == 1) {
                break;
            }
            previous = registry.spawn();
            spawned++;
        }
        assertEquals(EntityHandle.MAX_GENERATION, spawned);
        assertThrows(IllegalStateException.class, registry::spawn);
        assertFalse(registry.isAlive(first));
        assertFalse(registry.isAlive(previous));
    }

    @Test
    void concurrentSpawnDespawnKeepsHandlesUniqueAndStaleHandlesDead() throws InterruptedException {
        int threads = 8;
        int perThread = 50_000;
        EntityRegistry registry = new EntityRegistry(threads * 64);
        Set<Long> survivors = ConcurrentHashMap.newKeySet();
        AtomicInteger staleHits = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        Thread[] workers = new Thread[threads];
        for (int t = 0; t < threads; t++) {
            int seed = t;
            workers[t] = new Thread(() -> {
                SplittableRandom random = new SplittableRandom(seed);
                long[] mine = new long[32];
                for (int i = 0; i < mine.length; i++) {
                    mine[i] = registry.spawn();
                }
                awaitQuietly(start);
                for (int i = 0; i < perThread; i++) {
                    int slot = random.nextInt(mine.length);
                    long old = mine[slot];
                    registry.despawn(old);
                    mine[slot] = registry.spawn();
                    if (registry.isAlive(old)) {
                        staleHits.incrementAndGet();
                    }
                }
                for (long handle : mine) {
                    survivors.add(handle);
                }
            });
            workers[t].start();
        }
        start.countDown();
        for (Thread worker : workers) {
            worker.join();
        }
        assertEquals(0, staleHits.get());
        assertEquals(threads * 32, survivors.size());
        Set<Integer> indices = new HashSet<>();
        for (long handle : survivors) {
            assertTrue(registry.isAlive(handle));
            assertTrue(indices.add(EntityHandle.index(handle)), "two live handles share a slot");
        }
        assertEquals(threads * 32, registry.aliveCount());
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
