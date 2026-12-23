package de.swfdtf.core;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft den {@link ContentionSampler} (#1352): Ein absichtlich gehaltener Lock eines benannten Threads erscheint als
 * Wartestelle mit Besitzer und Stacktrace des Wartenden.
 */
@Timeout(60)
class ContentionSamplerTest {

    private static final String OWNER = "render-contention-test";
    private static final String WAITER = "sim-contention-test";

    @Test
    void lockHeldByNamedThreadAppearsAsSpanWithStacktrace() throws Exception {
        Assumptions.assumeTrue(ManagementFactory.getThreadMXBean().isThreadContentionMonitoringSupported(),
                "JVM ohne Contention-Messung");
        ContentionSampler sampler = new ContentionSampler();
        Object lock = new Object();
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        Thread owner = new Thread(() -> {
            synchronized (lock) {
                held.countDown();
                try {
                    release.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }, OWNER);
        Thread waiter = new Thread(() -> {
            synchronized (lock) {
                // Der Lock wird erst nach dem Loslassen des Besitzers erworben.
            }
        }, WAITER);
        owner.setDaemon(true);
        waiter.setDaemon(true);
        owner.start();
        assertTrue(held.await(10, TimeUnit.SECONDS));
        waiter.start();

        try {
            ContentionSampler.Span span = awaitSpanFrom(sampler, OWNER);
            assertEquals(WAITER, span.blockedThread());
            assertEquals(OWNER, span.ownerThread());
            assertNotNull(span.lockName());
            assertFalse(span.stack().isEmpty(), "Stacktrace des wartenden Threads");
            assertTrue(span.stack().stream().anyMatch(f -> f.getClassName().equals(ContentionSamplerTest.class
                    .getName())), "Stacktrace zeigt den Test-Aufrufer: " + span.stack());
        } finally {
            release.countDown();
            waiter.join(TimeUnit.SECONDS.toMillis(10));
        }
    }

    private static ContentionSampler.Span awaitSpanFrom(ContentionSampler sampler, String owner)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (System.nanoTime() < deadline) {
            List<ContentionSampler.Span> spans = sampler.sample(32);
            for (ContentionSampler.Span s : spans) {
                if (owner.equals(s.ownerThread())) {
                    return s;
                }
            }
            Thread.sleep(20);
        }
        throw new AssertionError("Keine Contention-Spanne mit Besitzer " + owner);
    }
}
