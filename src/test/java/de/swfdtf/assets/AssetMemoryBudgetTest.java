package de.swfdtf.assets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #5643}: Kategorie-Budget mit LRU-Verdrängung und Schutz aktiver Handles. */
class AssetMemoryBudgetTest {

    private static final long MB = 1024L * 1024L;
    private static final AssetMemoryBudget.Category TEX = AssetMemoryBudget.Category.TEXTURE;

    private final ExecutorService loaders = Executors.newFixedThreadPool(4);
    private final List<AssetGuid> unloaded = Collections.synchronizedList(new ArrayList<>());

    @AfterEach
    void shutdown() {
        loaders.shutdownNow();
    }

    private AssetCache<AssetGuid> cache() {
        return new AssetCache<>(loaders, guid -> guid, unloaded::add);
    }

    @Test
    void evictsLeastRecentlyUsedFirstAndKeepsUsedBytesWithinLimit() throws Exception {
        AssetCache<AssetGuid> cache = cache();
        AssetMemoryBudget<AssetGuid> budget = new AssetMemoryBudget<>(cache, Map.of(TEX, 100 * MB));
        AssetGuid a = AssetGuid.newGuid();
        AssetGuid b = AssetGuid.newGuid();
        AssetGuid c = AssetGuid.newGuid();
        AssetGuid d = AssetGuid.newGuid();
        AssetHandle<AssetGuid> ha = budget.acquire(a, TEX, 40 * MB);
        AssetHandle<AssetGuid> hb = budget.acquire(b, TEX, 40 * MB);
        ha.await();
        hb.await();
        ha.release();
        hb.release();
        budget.acquire(a, TEX, 40 * MB).release();
        assertEquals(80 * MB, budget.usedBytes(TEX));

        budget.acquire(c, TEX, 40 * MB).release();
        assertFalse(budget.isResident(b), "b war am längsten unbenutzt (LRU) und muss verdrängt sein");
        assertTrue(budget.isResident(a));
        assertEquals(80 * MB, budget.usedBytes(TEX));

        budget.acquire(d, TEX, 60 * MB).release();
        assertFalse(budget.isResident(a), "a ist nun das älteste unbenutzte Asset");
        assertTrue(budget.isResident(c));
        assertEquals(100 * MB, budget.usedBytes(TEX));
        assertEquals(2, budget.evictionCount());
        assertTrue(budget.peakBytes(TEX) <= 100 * MB);
        assertTrue(unloaded.containsAll(List.of(a, b)), "Verdrängte Assets müssen im Cache entladen werden");
    }

    @Test
    void activeHandlesAreProtectedAndOverflowFailsWithoutSideEffects() throws Exception {
        AssetCache<AssetGuid> cache = cache();
        AssetMemoryBudget<AssetGuid> budget = new AssetMemoryBudget<>(cache, Map.of(TEX, 100 * MB));
        AssetGuid held = AssetGuid.newGuid();
        AssetGuid idle = AssetGuid.newGuid();
        AssetHandle<AssetGuid> active = budget.acquire(held, TEX, 60 * MB);
        budget.acquire(idle, TEX, 30 * MB).release();

        assertThrows(AssetMemoryBudget.BudgetExceededException.class,
                () -> budget.acquire(AssetGuid.newGuid(), TEX, 50 * MB).release());
        assertTrue(budget.isResident(held), "geschütztes Asset darf nie verdrängt werden");
        assertEquals(90 * MB, budget.usedBytes(TEX), "fehlgeschlagener acquire verändert nichts");
        assertThrows(AssetMemoryBudget.BudgetExceededException.class,
                () -> budget.acquire(AssetGuid.newGuid(), TEX, 101 * MB));

        AssetGuid fitsAfterEviction = AssetGuid.newGuid();
        budget.acquire(fitsAfterEviction, TEX, 40 * MB).release();
        assertFalse(budget.isResident(idle));
        assertEquals(100 * MB, budget.usedBytes(TEX));
        active.release();
        assertEquals(AssetHandle.State.RELEASED, active.state());
    }

    @Test
    void categoriesAreIndependent() {
        AssetCache<AssetGuid> cache = cache();
        AssetMemoryBudget<AssetGuid> budget = new AssetMemoryBudget<>(cache,
                Map.of(TEX, 10 * MB, AssetMemoryBudget.Category.AUDIO, 5 * MB));
        budget.acquire(AssetGuid.newGuid(), TEX, 10 * MB).release();
        budget.acquire(AssetGuid.newGuid(), AssetMemoryBudget.Category.AUDIO, 5 * MB).release();
        budget.acquire(AssetGuid.newGuid(), AssetMemoryBudget.Category.MESH, 900 * MB).release();
        assertEquals(10 * MB, budget.usedBytes(TEX));
        assertEquals(5 * MB, budget.usedBytes(AssetMemoryBudget.Category.AUDIO));
        assertEquals(Long.MAX_VALUE, budget.limit(AssetMemoryBudget.Category.MESH));
    }

    @Test
    void failedLoadReleasesItsReservation() throws Exception {
        AssetCache<AssetGuid> failing = new AssetCache<>(loaders, guid -> {
            throw new IllegalStateException("defekt");
        }, g -> { });
        AssetMemoryBudget<AssetGuid> budget = new AssetMemoryBudget<>(failing, Map.of(TEX, 50 * MB));
        AssetGuid guid = AssetGuid.newGuid();
        AssetHandle<AssetGuid> handle = budget.acquire(guid, TEX, 30 * MB);
        assertThrows(ExecutionException.class, handle::await);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (budget.isResident(guid) && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
        assertFalse(budget.isResident(guid));
        assertEquals(0, budget.usedBytes(TEX));
    }

    @Test
    void stressWithTwoHundredFiftySixMegabyteTextureBudgetNeverExceedsLimit() throws Exception {
        long limit = 256 * MB;
        AssetCache<AssetGuid> cache = cache();
        AssetMemoryBudget<AssetGuid> budget = new AssetMemoryBudget<>(cache, Map.of(TEX, limit));
        int textures = 400;
        List<AssetGuid> guids = new ArrayList<>();
        long[] sizes = new long[textures];
        Random sizeRandom = new Random(99);
        for (int i = 0; i < textures; i++) {
            guids.add(AssetGuid.newGuid());
            sizes[i] = (1 + sizeRandom.nextInt(48)) * MB;
        }
        AtomicBoolean done = new AtomicBoolean();
        AtomicLong maxObserved = new AtomicLong();
        AtomicInteger violations = new AtomicInteger();
        Thread monitor = new Thread(() -> {
            while (!done.get()) {
                long used = budget.usedBytes(TEX);
                maxObserved.accumulateAndGet(used, Math::max);
                if (used > limit) {
                    violations.incrementAndGet();
                }
            }
        });
        monitor.start();
        AtomicInteger acquired = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        ExecutorService workers = Executors.newFixedThreadPool(8);
        List<Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < 8; t++) {
            long seed = 1000 + t;
            futures.add(workers.submit(() -> {
                Random random = new Random(seed);
                for (int i = 0; i < 5000; i++) {
                    int index = random.nextInt(textures);
                    try {
                        AssetHandle<AssetGuid> handle = budget.acquire(guids.get(index), TEX, sizes[index]);
                        acquired.incrementAndGet();
                        if (random.nextInt(4) == 0) {
                            Thread.onSpinWait();
                        }
                        handle.release();
                    } catch (AssetMemoryBudget.BudgetExceededException e) {
                        rejected.incrementAndGet();
                    }
                }
                return null;
            }));
        }
        for (Future<?> future : futures) {
            future.get(120, TimeUnit.SECONDS);
        }
        done.set(true);
        monitor.join();
        workers.shutdownNow();

        assertEquals(0, violations.get(), "Speicher hat das Limit überschritten");
        assertTrue(budget.peakBytes(TEX) <= limit, "Spitze " + budget.peakBytes(TEX));
        assertTrue(maxObserved.get() <= limit);
        assertTrue(budget.usedBytes(TEX) <= limit);
        assertTrue(acquired.get() > 10000, "Stresstest hat zu wenig Zugriffe: " + acquired.get());
        assertTrue(budget.evictionCount() > 1000, "LRU-Verdrängung wurde nicht beansprucht");
        assertTrue(budget.peakBytes(TEX) > limit / 2, "Budget wurde nie nennenswert gefüllt");
    }
}
