package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft Priorität, Latenz und Abbruch des {@link RequestScheduler} ({@code #5261}). */
class RequestSchedulerTest {

    private static final int RUNS = 5;
    private static final long CHUNK_NANOS = 300_000L;
    private static final int CHUNKS = 3_000;

    @Test
    void interactiveRequestRunsWhileBackgroundIndexingIsStillRunning() throws Exception {
        long worstMillis = 0;
        try (RequestScheduler scheduler = new RequestScheduler()) {
            for (int run = 0; run < RUNS; run++) {
                CompletableFuture<Integer> indexing = scheduler.submit("index-" + run,
                        RequestScheduler.Priority.BACKGROUND, ctx -> {
                            int done = 0;
                            for (int i = 0; i < CHUNKS; i++) {
                                ctx.checkpoint();
                                busyWait(CHUNK_NANOS);
                                done++;
                            }
                            return done;
                        });
                Thread.sleep(20);
                long start = System.nanoTime();
                CompletableFuture<String> completion = scheduler.submit("completion-" + run,
                        RequestScheduler.Priority.INTERACTIVE, ctx -> "items");
                assertTrue("items".equals(completion.get(5, TimeUnit.SECONDS)));
                long millis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
                worstMillis = Math.max(worstMillis, millis);
                assertFalse(indexing.isDone(), "Indexierung muss beim Ergebnis der Vervollständigung noch laufen");
                scheduler.cancel("index-" + run);
                assertThrows(CancellationException.class, () -> indexing.get(5, TimeUnit.SECONDS));
            }
        }
        if (ProjectFixtures.timingEnforced()) {
            assertTrue(worstMillis < 100, "schlechteste Latenz " + worstMillis + " ms");
        }
    }

    @Test
    void cancelledQueuedRequestNeverRuns() throws Exception {
        AtomicBoolean ran = new AtomicBoolean();
        try (RequestScheduler scheduler = new RequestScheduler()) {
            CompletableFuture<Integer> blocker = scheduler.submit("blocker", RequestScheduler.Priority.BACKGROUND,
                    ctx -> {
                        for (int i = 0; i < CHUNKS; i++) {
                            ctx.checkpoint();
                            busyWait(CHUNK_NANOS);
                        }
                        return 0;
                    });
            CompletableFuture<Integer> queued = scheduler.submit("queued", RequestScheduler.Priority.BACKGROUND,
                    ctx -> {
                        ran.set(true);
                        return 1;
                    });
            assertTrue(scheduler.cancel("queued"));
            assertTrue(scheduler.cancel("blocker"));
            assertThrows(CancellationException.class, () -> blocker.get(5, TimeUnit.SECONDS));
            assertThrows(CancellationException.class, () -> queued.get(5, TimeUnit.SECONDS));
            assertFalse(ran.get());
        }
    }

    @Test
    void runningBackgroundRequestStopsAtNextCheckpointAfterCancel() throws Exception {
        AtomicInteger steps = new AtomicInteger();
        try (RequestScheduler scheduler = new RequestScheduler()) {
            CompletableFuture<Integer> work = scheduler.submit("long", RequestScheduler.Priority.BACKGROUND, ctx -> {
                for (int i = 0; i < CHUNKS; i++) {
                    ctx.checkpoint();
                    steps.incrementAndGet();
                    busyWait(CHUNK_NANOS);
                }
                return 0;
            });
            while (steps.get() < 3) {
                Thread.sleep(1);
            }
            assertTrue(scheduler.cancel("long"));
            assertThrows(CancellationException.class, () -> work.get(5, TimeUnit.SECONDS));
            assertTrue(steps.get() < CHUNKS, "Abbruch muss die Schleife vor dem Ende stoppen");
        }
    }

    @Test
    void cancelOfUnknownOrFinishedRequestReturnsFalse() throws Exception {
        try (RequestScheduler scheduler = new RequestScheduler()) {
            CompletableFuture<String> done = scheduler.submit("finished", RequestScheduler.Priority.INTERACTIVE,
                    ctx -> "ok");
            assertTrue("ok".equals(done.get(5, TimeUnit.SECONDS)));
            assertFalse(scheduler.cancel("finished"));
            assertFalse(scheduler.cancel("never-submitted"));
        }
    }

    private static void busyWait(long nanos) {
        long end = System.nanoTime() + nanos;
        while (System.nanoTime() < end) {
            Thread.onSpinWait();
        }
    }
}
