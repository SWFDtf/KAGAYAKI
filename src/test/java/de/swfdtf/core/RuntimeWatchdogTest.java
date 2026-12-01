package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den {@link RuntimeWatchdog} ({@code #3249}).
 */
class RuntimeWatchdogTest {

    /**
     * Akzeptanz {@code #3249}: Ein künstlich provozierter Lock-Deadlock erzeugt innerhalb von 6 Sekunden
     * einen vollständigen Thread-Dump inklusive Lock-Informationen und geschriebener Diagnose-Datei.
     */
    @Test
    @Timeout(value = 15, unit = TimeUnit.SECONDS)
    void provokedLockDeadlockProducesFullThreadDumpWithinSixSeconds(@TempDir Path dumpDir)
            throws InterruptedException, IOException {
        EngineLogger logger = new EngineLogger();
        ReentrantLock lockA = new ReentrantLock();
        ReentrantLock lockB = new ReentrantLock();
        CountDownLatch firstLocksAcquired = new CountDownLatch(2);
        CountDownLatch deadlockCreated = new CountDownLatch(1);
        CountDownLatch dumpReceived = new CountDownLatch(1);

        Thread threadA = new Thread(() -> {
            lockA.lock();
            try {
                firstLocksAcquired.countDown();
                firstLocksAcquired.await();
                lockB.lockInterruptibly();
                lockB.unlock();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            } finally {
                lockA.unlock();
            }
        }, "test-deadlock-A");

        Thread threadB = new Thread(() -> {
            lockB.lock();
            try {
                firstLocksAcquired.countDown();
                firstLocksAcquired.await();
                lockA.lockInterruptibly();
                lockA.unlock();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            } finally {
                lockB.unlock();
            }
        }, "test-deadlock-B");

        try (RuntimeWatchdog watchdog = new RuntimeWatchdog(
                logger,
                dumpDir,
                RuntimeWatchdog.DEFAULT_HANG_THRESHOLD_NANOS,
                RuntimeWatchdog.DEFAULT_POLL_INTERVAL_MILLIS,
                RuntimeWatchdog.DEFAULT_DUMP_COOLDOWN_NANOS,
                dump -> {
                    if (dump.kind() == RuntimeWatchdog.TriggerKind.DEADLOCK) {
                        dumpReceived.countDown();
                    }
                }
        )) {
            long startNanos = System.nanoTime();
            threadA.start();
            threadB.start();
            assertTrue(firstLocksAcquired.await(2, TimeUnit.SECONDS));
            // Kurz warten, bis beide Threads sicher in lockInterruptibly() blockieren.
            awaitWaitingState(threadA, threadB);
            deadlockCreated.countDown();

            watchdog.start();
            assertTrue(dumpReceived.await(6, TimeUnit.SECONDS),
                    "Deadlock-Dump muss innerhalb von 6 Sekunden erzeugt werden");
            long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            assertTrue(elapsedMillis < 6_000L, "Erkennung dauerte zu lange: " + elapsedMillis + " ms");

            RuntimeWatchdog.DiagnosticDump dump = watchdog.recordedDumps().stream()
                    .filter(d -> d.kind() == RuntimeWatchdog.TriggerKind.DEADLOCK)
                    .findFirst()
                    .orElseThrow();

            assertTrue(dump.affectedThreadIds().contains(threadA.threadId()));
            assertTrue(dump.affectedThreadIds().contains(threadB.threadId()));
            assertNotNull(dump.dumpFile());
            assertTrue(Files.isRegularFile(dump.dumpFile()));
            String fileContent = Files.readString(dump.dumpFile(), StandardCharsets.UTF_8);
            assertEquals(dump.fullThreadDump(), fileContent);
            assertTrue(fileContent.contains("test-deadlock-A"));
            assertTrue(fileContent.contains("test-deadlock-B"));
            assertTrue(fileContent.contains("Locked ownable synchronizers:"));
            assertTrue(fileContent.contains("RuntimeWatchdogTest"));
            System.out.printf("[#3249] Deadlock-Dump nach %d ms erzeugt (%d Zeichen)%n",
                    elapsedMillis, fileContent.length());
        } finally {
            threadA.interrupt();
            threadB.interrupt();
            threadA.join(2_000L);
            threadB.join(2_000L);
        }
        assertFalse(threadA.isAlive());
        assertFalse(threadB.isAlive());
        assertTrue(deadlockCreated.getCount() == 0);
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void stalledMonitoredThreadTriggersHangDump(@TempDir Path dumpDir)
            throws InterruptedException, IOException {
        EngineLogger logger = new EngineLogger();
        CountDownLatch releaseRender = new CountDownLatch(1);
        CountDownLatch hangDetected = new CountDownLatch(1);

        Thread stalledRender = new Thread(() -> {
            try {
                releaseRender.await();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }, "kagayaki-render-stalled");

        try (RuntimeWatchdog watchdog = new RuntimeWatchdog(
                logger,
                dumpDir,
                150_000_000L,
                50L,
                5_000_000_000L,
                dump -> {
                    if (dump.kind() == RuntimeWatchdog.TriggerKind.HANG) {
                        hangDetected.countDown();
                    }
                }
        )) {
            stalledRender.start();
            watchdog.registerThread("Main", Thread.currentThread());
            watchdog.registerThread("Render", stalledRender);
            watchdog.registerThread("Audio", Thread.currentThread());
            watchdog.start();

            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
            while (hangDetected.getCount() > 0 && System.nanoTime() < deadline) {
                watchdog.heartbeat("Main");
                watchdog.heartbeat("Audio");
                Thread.sleep(25);
            }

            assertEquals(0L, hangDetected.getCount(), "Hängender Render-Thread muss erkannt werden");
            RuntimeWatchdog.DiagnosticDump dump = watchdog.recordedDumps().getFirst();
            assertEquals(RuntimeWatchdog.TriggerKind.HANG, dump.kind());
            assertTrue(dump.affectedThreadIds().contains(stalledRender.threadId()));
            assertTrue(dump.summary().contains("Render"));
            assertNotNull(dump.dumpFile());
            String content = Files.readString(dump.dumpFile(), StandardCharsets.UTF_8);
            assertTrue(content.contains("kagayaki-render-stalled"));
        } finally {
            releaseRender.countDown();
            stalledRender.join(2_000L);
        }
    }

    @Test
    void activeHeartbeatsProduceNoFalseAlarmsAndDefaultThresholdIsFiveSeconds() {
        EngineLogger logger = new EngineLogger();
        try (RuntimeWatchdog watchdog = new RuntimeWatchdog(logger, null)) {
            assertEquals(5_000_000_000L, watchdog.hangThresholdNanos());
            watchdog.registerThread("Main", Thread.currentThread());
            watchdog.heartbeatCurrentThread();
            assertTrue(watchdog.pollOnce().isEmpty());
            assertTrue(watchdog.recordedDumps().isEmpty());
            watchdog.unregisterThread("Main");
        }
    }

    private static void awaitWaitingState(Thread a, Thread b) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (System.nanoTime() < deadline) {
            if ((a.getState() == Thread.State.WAITING || a.getState() == Thread.State.BLOCKED)
                    && (b.getState() == Thread.State.WAITING || b.getState() == Thread.State.BLOCKED)) {
                return;
            }
            Thread.sleep(5);
        }
    }
}
