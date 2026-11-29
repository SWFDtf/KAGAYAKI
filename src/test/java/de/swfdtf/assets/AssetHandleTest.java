package de.swfdtf.assets;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des asynchronen, referenzgezählten {@link AssetHandle} / {@link AssetCache} ({@code #5626}).
 */
class AssetHandleTest {

    /** Simulierte native Ressource (z. B. GPU-Textur) mit globaler Lebend-Zählung. */
    private static final class Resource {
        final AssetGuid guid;
        volatile boolean freed;

        Resource(AssetGuid guid) {
            this.guid = guid;
        }
    }

    private final AtomicInteger live = new AtomicInteger();
    private final Map<Resource, Boolean> allocated = new ConcurrentHashMap<>();

    private Resource allocate(AssetGuid guid) {
        Resource r = new Resource(guid);
        live.incrementAndGet();
        allocated.put(r, Boolean.TRUE);
        return r;
    }

    private void free(Resource r) {
        assertTrue(!r.freed, "Doppelte Freigabe");
        r.freed = true;
        live.decrementAndGet();
        allocated.remove(r);
    }

    @Test
    void nonBlockingQueriesAwaitAndCallbacks() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        CountDownLatch gate = new CountDownLatch(1);
        AssetCache<Resource> cache = new AssetCache<>(executor, guid -> {
            awaitUninterruptibly(gate);
            return allocate(guid);
        }, this::free);
        AssetGuid guid = AssetGuid.newGuid();
        AssetHandle<Resource> handle = cache.acquire(guid);
        AtomicReference<Resource> callback = new AtomicReference<>();
        CountDownLatch callbackDone = new CountDownLatch(1);
        handle.onReady(value -> {
            callback.set(value);
            callbackDone.countDown();
        });

        long start = System.nanoTime();
        assertEquals(AssetHandle.State.LOADING, handle.state());
        assertNull(handle.getNow(), "getNow darf nicht blockieren");
        assertTrue(System.nanoTime() - start < TimeUnit.MILLISECONDS.toNanos(200));

        AssetHandle<Resource> second = cache.acquire(guid);
        assertEquals(2, cache.referenceCount(guid));
        gate.countDown();
        Resource resource = handle.await(Duration.ofSeconds(5));
        assertSame(resource, second.await());
        assertSame(resource, handle.getNow());
        assertTrue(handle.isReady());
        // onReady läuft asynchron auf dem Lade-Thread; await() kann vor dem Callback zurückkehren.
        assertTrue(callbackDone.await(5, TimeUnit.SECONDS), "onReady-Callback muss ausgelöst werden");
        assertSame(resource, callback.get());
        assertEquals(1, cache.loadCount(), "Gleiche GUID wird nur einmal geladen");

        handle.release();
        handle.release();
        assertEquals(AssetHandle.State.RELEASED, handle.state());
        assertThrows(IllegalStateException.class, handle::getNow);
        assertEquals(1, live.get(), "Noch ein Handle lebt");
        second.close();
        assertTrue(resource.freed, "Freigabe des letzten Handles entlädt das Asset");
        assertEquals(0, live.get());
        assertEquals(0, cache.size());
        executor.shutdown();
    }

    @Test
    void releaseWhileLoadingUnloadsAfterLoadAndFailuresAreReported() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        CountDownLatch gate = new CountDownLatch(1);
        AssetGuid broken = AssetGuid.newGuid();
        AssetCache<Resource> cache = new AssetCache<>(executor, guid -> {
            awaitUninterruptibly(gate);
            if (guid.equals(broken)) {
                throw new IllegalStateException("Datei defekt");
            }
            return allocate(guid);
        }, this::free);

        AssetHandle<Resource> early = cache.acquire(AssetGuid.newGuid());
        early.release();
        AssetHandle<Resource> failing = cache.acquire(broken);
        AtomicReference<Throwable> error = new AtomicReference<>();
        failing.onError(error::set);
        gate.countDown();
        assertThrows(ExecutionException.class, failing::await);
        assertEquals(AssetHandle.State.FAILED, failing.state());
        assertTrue(failing.error().orElseThrow() instanceof IllegalStateException);
        assertTrue(error.get() instanceof IllegalStateException);
        failing.release();
        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));

        assertEquals(0, live.get(), "Während des Ladens freigegebenes Asset muss nach dem Laden entladen werden");
        assertEquals(1, cache.loadCount());
        assertEquals(1, cache.unloadCount());
        assertEquals(List.of(), cache.orphanedResources());
    }

    /**
     * Akzeptanz {@code #5626}: Freigabe des letzten Handles entlädt das Asset; der Leak-Test meldet nach
     * 64.000 nebenläufigen Acquire-/Retain-/Release-Operationen auf 8 Threads null verwaiste Ressourcen.
     */
    @Test
    void leakTestReportsZeroOrphanedResources() throws Exception {
        ExecutorService loaders = Executors.newFixedThreadPool(4);
        AssetCache<Resource> cache = new AssetCache<>(loaders, this::allocate, this::free);
        List<AssetGuid> guids = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            guids.add(AssetGuid.newGuid());
        }
        int threads = 8;
        ExecutorService users = Executors.newFixedThreadPool(threads);
        List<Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            long seed = t;
            futures.add(users.submit(() -> {
                SplittableRandom random = new SplittableRandom(seed);
                List<AssetHandle<Resource>> held = new ArrayList<>();
                for (int op = 0; op < 8_000; op++) {
                    int action = random.nextInt(10);
                    if (action < 4 || held.isEmpty()) {
                        held.add(cache.acquire(guids.get(random.nextInt(guids.size()))));
                    } else if (action < 6) {
                        AssetHandle<Resource> h = held.get(random.nextInt(held.size()));
                        held.add(h.retain());
                    } else {
                        AssetHandle<Resource> h = held.remove(random.nextInt(held.size()));
                        if (h.isReady()) {
                            assertTrue(!h.getNow().freed, "Benutztes Asset wurde vorzeitig entladen");
                        }
                        h.release();
                    }
                }
                held.forEach(AssetHandle::release);
            }));
        }
        for (Future<?> f : futures) {
            f.get(60, TimeUnit.SECONDS);
        }
        users.shutdown();
        loaders.shutdown();
        assertTrue(loaders.awaitTermination(30, TimeUnit.SECONDS));

        assertEquals(List.of(), cache.orphanedResources(), "Verwaiste Ressourcen gemeldet");
        assertEquals(0, cache.size());
        assertEquals(0, cache.residentCount());
        assertEquals(0, live.get(), "Lebende Ressourcen nach vollständiger Freigabe");
        assertTrue(allocated.isEmpty());
        assertEquals(cache.loadCount(), cache.unloadCount());
        assertTrue(cache.loadCount() >= guids.size());
    }

    private static void awaitUninterruptibly(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
