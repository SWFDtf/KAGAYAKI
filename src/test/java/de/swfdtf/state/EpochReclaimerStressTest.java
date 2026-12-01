package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #2230}: 100.000 parallele Snapshot-Reads und -Writes laufen unter JUnit-Concurrency-Stresstest
 * ohne {@code UseAfterFree} oder Speicherleck.
 */
class EpochReclaimerStressTest {

    private static final int OPERATIONS = 100_000;
    private static final int THREADS = 8;
    private static final int GRID_FLOATS = 16 * 1024;

    /** HAMT-Version mit Freigabe-Markierung zur Erkennung von Use-after-free. */
    private record TrieVersion(PersistentStateTrie trie, long version, AtomicBoolean freed) {
    }

    @Test
    void hundredThousandParallelSnapshotReadsAndWritesWithoutUseAfterFreeOrLeak() throws Exception {
        EpochReclaimer reclaimer = new EpochReclaimer();
        CowArena arena = new CowArena();
        CowArena.Buffer initial = arena.allocateFloats(GRID_FLOATS);
        int pages = initial.pageCount();
        AtomicReference<CowArena.Buffer> grid = new AtomicReference<>(initial);
        AtomicReference<TrieVersion> trie = new AtomicReference<>(
                new TrieVersion(PersistentStateTrie.empty(), 0, new AtomicBoolean()));
        AtomicInteger nextOp = new AtomicInteger();
        AtomicLong reads = new AtomicLong();
        AtomicLong writes = new AtomicLong();
        AtomicLong trieRetired = new AtomicLong();
        AtomicLong trieFreed = new AtomicLong();
        AtomicLong violations = new AtomicLong();
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);
        for (int t = 0; t < THREADS; t++) {
            Thread worker = new Thread(() -> {
                try {
                    start.await();
                    ThreadLocalRandom rnd = ThreadLocalRandom.current();
                    while (nextOp.getAndIncrement() < OPERATIONS) {
                        if (rnd.nextInt(4) == 0) {
                            write(reclaimer, grid, trie, rnd, trieRetired, trieFreed);
                            writes.incrementAndGet();
                        } else {
                            if (!read(reclaimer, grid, trie, rnd)) {
                                violations.incrementAndGet();
                            }
                            reads.incrementAndGet();
                        }
                    }
                } catch (Throwable e) {
                    errors.add(e);
                } finally {
                    done.countDown();
                }
            });
            worker.start();
        }
        start.countDown();
        assertTrue(done.await(120, TimeUnit.SECONDS), "Stresstest hängt");
        assertTrue(errors.isEmpty(), () -> "Fehler: " + errors);
        assertEquals(0, violations.get(), "UseAfterFree in Snapshot-Reads");
        assertEquals(OPERATIONS, reads.get() + writes.get());

        reclaimer.drain();
        assertEquals(0, reclaimer.pendingCount(), "alle zurückgezogenen Blöcke freigegeben");
        assertEquals(reclaimer.retiredCount(), reclaimer.reclaimedCount());
        assertEquals(trieRetired.get(), trieFreed.get());
        assertEquals(pages, arena.livePages(), "nur die aktuelle Version lebt (kein Leck)");
        CowArena.Buffer last = grid.get();
        assertTrue(last.isAlive());
        assertFalse(trie.get().freed().get());
        last.release();
        assertEquals(0, arena.livePages(), "nach Freigabe der letzten Version keine Seite mehr belegt");
        System.out.printf("#2230 EBR: %d Reads, %d Writes, %d freigegeben, Epoche %d%n",
                reads.get(), writes.get(), reclaimer.reclaimedCount(), reclaimer.epoch());
    }

    private static void write(EpochReclaimer reclaimer, AtomicReference<CowArena.Buffer> grid,
                              AtomicReference<TrieVersion> trie, ThreadLocalRandom rnd,
                              AtomicLong trieRetired, AtomicLong trieFreed) {
        while (true) {
            try (EpochReclaimer.Guard ignored = reclaimer.pin()) {
                CowArena.Buffer current = grid.get();
                CowArena.Buffer next = current.snapshot();
                float version = next.getFloat(0) + 1;
                int cell = rnd.nextInt(1, GRID_FLOATS);
                next.setFloat(0, version);
                next.setFloat(cell, version);
                if (grid.compareAndSet(current, next)) {
                    reclaimer.retire(current::release);
                    break;
                }
                next.release();
            }
        }
        while (true) {
            try (EpochReclaimer.Guard ignored = reclaimer.pin()) {
                TrieVersion current = trie.get();
                TrieVersion next = new TrieVersion(current.trie().put("k" + rnd.nextInt(256), current.version() + 1),
                        current.version() + 1, new AtomicBoolean());
                if (trie.compareAndSet(current, next)) {
                    trieRetired.incrementAndGet();
                    reclaimer.retire(() -> {
                        current.freed().set(true);
                        trieFreed.incrementAndGet();
                    });
                    break;
                }
            }
        }
    }

    private static boolean read(EpochReclaimer reclaimer, AtomicReference<CowArena.Buffer> grid,
                                AtomicReference<TrieVersion> trie, ThreadLocalRandom rnd) {
        try (EpochReclaimer.Guard ignored = reclaimer.pin()) {
            CowArena.Buffer snapshot = grid.get();
            TrieVersion version = trie.get();
            float v0 = snapshot.getFloat(0);
            float any = snapshot.getFloat(rnd.nextInt(GRID_FLOATS));
            int size = version.trie().size();
            boolean poisoned = Float.isNaN(v0) || v0 < 0 || any < 0 || any > v0 || size > 256;
            return !poisoned && snapshot.isAlive() && !version.freed().get();
        } catch (CowArena.UseAfterFreeException e) {
            return false;
        }
    }
}
