package de.swfdtf.net;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5825}: nach 24 h Offline-Betrieb werden alle Ereignisse genau einmal zugestellt; die
 * Warteschlange bleibt unter 5 MB.
 */
class DurableEventQueueTest {

    private static final long FIVE_MB = 5L * 1024 * 1024;
    private static final long HOUR = 3_600_000L;

    @TempDir
    Path tmp;

    /** Simulierter Server: zählt jede Sequenz und prüft die Nutzdaten. */
    private static final class Server implements DurableEventQueue.BatchSender {
        boolean online;
        double failureRate;
        final SplittableRandom random = new SplittableRandom(7);
        final Map<Long, Integer> received = new HashMap<>();
        final Map<Long, String> payloads = new HashMap<>();
        int batches;

        @Override
        public void send(java.util.List<DurableEventQueue.Entry> batch) throws IOException {
            if (!online || random.nextDouble() < failureRate) {
                throw new IOException("offline");
            }
            batches++;
            for (DurableEventQueue.Entry e : batch) {
                received.merge(e.sequence(), 1, Integer::sum);
                payloads.put(e.sequence(), new String(e.payload(), StandardCharsets.UTF_8));
            }
        }
    }

    private static byte[] event(long n) {
        return ("{\"event\":\"frame_stats\",\"v\":1,\"fields\":{\"frameP50Micros\":" + (16_000 + n % 900)
                + ",\"frameP99Micros\":" + (21_000 + n % 1700) + "},\"n\":" + n + ",\"pad\":\"0123456789abcdef\"}")
                .getBytes(StandardCharsets.UTF_8);
    }

    private static DurableEventQueue.Config config() {
        return new DurableEventQueue.Config(FIVE_MB, 200, 1_000, 300_000, false);
    }

    @Test
    void after24HoursOfflineAllEventsAreDeliveredExactlyOnceAndQueueStaysBelow5Mb() throws Exception {
        Path journal = tmp.resolve("events.journal");
        Server server = new Server();
        DurableEventQueue queue = DurableEventQueue.open(journal, config(), server, 42);
        long enqueued = 0;
        long maxJournal = 0;
        long attemptsOffline = 0;
        // 24 h offline, ein Ereignis alle 5 s, pump alle 10 s; nach 12 h Neustart des Prozesses.
        for (long t = 0; t < 24 * HOUR; t += 5_000) {
            assertTrue(queue.enqueue(event(enqueued), t) > 0, "Journal-Grenze erreicht");
            enqueued++;
            if (t % 10_000 == 0) {
                queue.pump(t);
            }
            maxJournal = Math.max(maxJournal, queue.journalSizeBytes());
            if (t == 12 * HOUR) {
                attemptsOffline += queue.sendAttempts();
                queue.close();
                queue = DurableEventQueue.open(journal, config(), server, 43);
                assertEquals(enqueued, queue.pendingCount(), "Neustart darf nichts verlieren");
            }
        }
        attemptsOffline += queue.sendAttempts();
        assertEquals(17_280, enqueued);
        assertEquals(enqueued, queue.pendingCount());
        assertTrue(server.received.isEmpty());
        assertTrue(attemptsOffline < 1_500, "Backoff muss Versuche begrenzen: " + attemptsOffline);
        assertTrue(Math.max(maxJournal, queue.maxObservedJournalBytes()) < FIVE_MB, "Journal: " + maxJournal);

        // Netz zurück, aber wackelig (30 % Fehlversuche): alles muss genau einmal ankommen.
        server.online = true;
        server.failureRate = 0.3;
        long t = 24 * HOUR;
        while (queue.pendingCount() > 0 && t < 30 * HOUR) {
            queue.pump(t);
            t += 1_000;
            maxJournal = Math.max(maxJournal, queue.journalSizeBytes());
        }
        assertEquals(0, queue.pendingCount());
        assertEquals(enqueued, server.received.size());
        for (long seq = 1; seq <= enqueued; seq++) {
            assertEquals(1, server.received.getOrDefault(seq, 0), "Sequenz " + seq + " nicht genau einmal");
            assertTrue(server.payloads.get(seq).contains("\"n\":" + (seq - 1) + ","), "Nutzdaten vertauscht");
        }
        assertTrue(maxJournal < FIVE_MB);
        assertTrue(queue.compactions() > 0, "Journal muss kompaktiert werden");
        assertTrue(queue.journalSizeBytes() < 64 * 1024, "nach Zustellung bleibt nur ein kleiner Rest");
        queue.close();

        // Nach erneutem Start wird nichts doppelt gesendet.
        DurableEventQueue reopened = DurableEventQueue.open(journal, config(), server, 44);
        assertEquals(0, reopened.pendingCount());
        assertEquals(0, reopened.pump(31 * HOUR));
        assertTrue(reopened.enqueue(event(1), 31 * HOUR) > enqueued, "Sequenzen werden nie wiederverwendet");
        reopened.close();
    }

    @Test
    void backoffIsExponentialWithFullJitterAndCapped() throws Exception {
        Server server = new Server();
        DurableEventQueue q = DurableEventQueue.open(tmp.resolve("b.journal"), config(), server, 1);
        q.enqueue(event(0), 0);
        long now = 0;
        for (int attempt = 1; attempt <= 12; attempt++) {
            q.pump(now);
            assertEquals(attempt, q.failedAttempts());
            long delay = q.nextAttemptAtMillis() - now;
            long ceiling = Math.min(300_000, 1_000L << (attempt - 1));
            assertEquals(ceiling, q.backoffCeilingMillis(attempt));
            assertTrue(delay >= 1 && delay <= ceiling, "Versuch " + attempt + ": " + delay);
            assertEquals(0, q.pump(q.nextAttemptAtMillis() - 1), "vor Ablauf kein Versuch");
            now = q.nextAttemptAtMillis();
        }
        long distinct = java.util.stream.LongStream.rangeClosed(1, 200)
                .map(i -> q.backoffDelayMillis(10)).distinct().count();
        assertTrue(distinct > 100, "Jitter muss streuen");
        server.online = true;
        assertEquals(1, q.pump(now));
        assertEquals(0, q.failedAttempts());
        q.close();
    }

    @Test
    void tornTailIsTruncatedAndJournalCapRejectsInsteadOfGrowing() throws Exception {
        Path journal = tmp.resolve("t.journal");
        Server server = new Server();
        DurableEventQueue q = DurableEventQueue.open(journal, config(), server, 1);
        for (int i = 0; i < 10; i++) {
            q.enqueue(event(i), i);
        }
        q.close();
        long intact = Files.size(journal);
        Files.write(journal, new byte[] {1, 0, 0, 0, 0, 0, 0, 0, 11, 0, 0, 0, 99, 42}, StandardOpenOption.APPEND);
        DurableEventQueue reopened = DurableEventQueue.open(journal, config(), server, 1);
        assertEquals(10, reopened.pendingCount());
        assertEquals(intact, reopened.journalSizeBytes());
        assertEquals(11, reopened.enqueue(event(10), 20));
        reopened.close();

        DurableEventQueue.Config tiny = new DurableEventQueue.Config(4_096, 50, 1_000, 60_000, true);
        DurableEventQueue capped = DurableEventQueue.open(tmp.resolve("cap.journal"), tiny, server, 1);
        int accepted = 0;
        for (int i = 0; i < 100; i++) {
            if (capped.enqueue(event(i), i) > 0) {
                accepted++;
            }
            assertTrue(capped.journalSizeBytes() <= 4_096);
        }
        assertTrue(accepted > 10 && accepted < 100);
        assertEquals(100 - accepted, capped.rejectedCount());
        server.online = true;
        assertEquals(accepted, capped.pump(1_000));
        assertTrue(capped.enqueue(event(1), 2_000) > 0, "nach Zustellung wird wieder Platz frei");
        capped.close();
    }
}
