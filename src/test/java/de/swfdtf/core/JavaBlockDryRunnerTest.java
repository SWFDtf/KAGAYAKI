package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft den {@link JavaBlockDryRunner} (#1335): Ergebnis, Ausnahme und Abbruch nach Zeitlimit ohne Blockieren. */
@Timeout(60)
class JavaBlockDryRunnerTest {

    @Test
    void blockThatFinishesInTimeReportsOk() {
        JavaBlockDryRunner.Result r = JavaBlockDryRunner.run(() -> { }, Duration.ofMillis(500));
        assertEquals(JavaBlockDryRunner.Outcome.OK, r.outcome());
        assertNull(r.error());
    }

    @Test
    void exceptionInsideBlockIsReportedWithCause() {
        JavaBlockDryRunner.Result r = JavaBlockDryRunner.run(() -> {
            throw new NullPointerException("absichtlich");
        }, Duration.ofMillis(500));
        assertEquals(JavaBlockDryRunner.Outcome.EXCEPTION, r.outcome());
        assertInstanceOf(NullPointerException.class, r.error());
    }

    @Test
    void endlessBlockThatReactsToInterruptIsAbortedAfterTimeout() throws InterruptedException {
        CountDownLatch ended = new CountDownLatch(1);
        long start = System.nanoTime();
        JavaBlockDryRunner.Result r = JavaBlockDryRunner.run(() -> {
            try {
                while (true) {
                    Thread.sleep(5);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                ended.countDown();
            }
        }, Duration.ofMillis(200));
        long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        assertEquals(JavaBlockDryRunner.Outcome.TIMEOUT, r.outcome());
        assertTrue(elapsedMillis < 5_000, "Abbruch nach dem Zeitlimit, gemessen " + elapsedMillis + " ms");
        assertTrue(ended.await(5, TimeUnit.SECONDS), "Der abgebrochene Block beendet sich");
    }

    @Test
    void nonPositiveTimeoutIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> JavaBlockDryRunner.run(() -> { }, Duration.ZERO));
    }
}
