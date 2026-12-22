package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link EmergencySaveHook} ohne Fremdprozess: Budget, Fehlerpfad und Atomarität ({@code #5476}). */
class EmergencySaveHookTest {

    private static final Duration BUDGET = Duration.ofSeconds(5);

    @TempDir
    Path tmp;

    @Test
    void savedOutcomeWritesCompleteFileAndLeavesNoTempFile() throws IOException {
        Path target = tmp.resolve("quick.ksav");
        byte[] payload = "dialogue-42".getBytes(StandardCharsets.UTF_8);
        EmergencySaveHook hook = new EmergencySaveHook(target, () -> payload, BUDGET, MonotonicClock.system());

        EmergencySaveHook.Result result = hook.onBackground();

        assertEquals(EmergencySaveHook.Outcome.SAVED, result.outcome());
        assertTrue(result.elapsedNanos() >= 0);
        assertArrayEquals(payload, Files.readAllBytes(target));
        assertEquals(List.of("quick.ksav"), listNames());
    }

    @Test
    void encoderFailureKeepsPreviousSave() throws IOException {
        Path target = tmp.resolve("quick.ksav");
        Files.write(target, "old-state".getBytes(StandardCharsets.UTF_8));
        EmergencySaveHook hook = new EmergencySaveHook(target, () -> {
            throw new IOException("encoder broke");
        }, BUDGET, MonotonicClock.system());

        assertEquals(EmergencySaveHook.Outcome.FAILED, hook.onBackground().outcome());
        assertArrayEquals("old-state".getBytes(StandardCharsets.UTF_8), Files.readAllBytes(target));
        assertEquals(List.of("quick.ksav"), listNames());
    }

    @Test
    void overrunDiscardsTempFileAndKeepsPreviousSave() throws IOException {
        Path target = tmp.resolve("quick.ksav");
        Files.write(target, "old-state".getBytes(StandardCharsets.UTF_8));
        AtomicLong now = new AtomicLong(1_000L);
        MonotonicClock clock = now::get;
        EmergencySaveHook hook = new EmergencySaveHook(target, () -> {
            now.addAndGet(Duration.ofSeconds(2).toNanos());
            return "new-state".getBytes(StandardCharsets.UTF_8);
        }, Duration.ofSeconds(1), clock);

        EmergencySaveHook.Result result = hook.onBackground();

        assertEquals(EmergencySaveHook.Outcome.OVERRUN, result.outcome());
        assertEquals(Duration.ofSeconds(2).toNanos(), result.elapsedNanos());
        assertArrayEquals("old-state".getBytes(StandardCharsets.UTF_8), Files.readAllBytes(target));
        assertEquals(List.of("quick.ksav"), listNames());
    }

    @Test
    void readerNeverObservesPartialFileWhileSavesRepeat() throws Exception {
        Path target = tmp.resolve("quick.ksav");
        int size = 2 * 1024 * 1024;
        List<byte[]> payloads = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            byte[] payload = new byte[size];
            Arrays.fill(payload, (byte) ('a' + i));
            payloads.add(payload);
        }
        int[] next = {1};
        EmergencySaveHook hook = new EmergencySaveHook(target, () -> payloads.get(next[0]++),
                BUDGET, MonotonicClock.system());
        Files.write(target, payloads.get(0));
        AtomicBoolean done = new AtomicBoolean(false);
        List<String> problems = new ArrayList<>();

        Thread reader = new Thread(() -> {
            while (!done.get()) {
                try {
                    byte[] seen = Files.readAllBytes(target);
                    if (seen.length != size) {
                        problems.add("partial file of " + seen.length + " bytes");
                    } else if (seen[0] != seen[size - 1]) {
                        problems.add("mixed content");
                    }
                } catch (IOException ex) {
                    problems.add("read failed: " + ex.getMessage());
                }
            }
        });
        reader.start();
        try {
            for (int i = 1; i < payloads.size(); i++) {
                assertEquals(EmergencySaveHook.Outcome.SAVED, hook.onBackground().outcome());
            }
        } finally {
            done.set(true);
            reader.join(30_000L);
        }

        assertTrue(problems.isEmpty(), "Leser sah inkonsistente Stände: " + problems);
        assertArrayEquals(payloads.get(payloads.size() - 1), Files.readAllBytes(target));
    }

    @Test
    void nonPositiveBudgetIsRejected() {
        Path target = tmp.resolve("quick.ksav");
        assertThrows(IllegalArgumentException.class, () -> new EmergencySaveHook(
                target, () -> new byte[0], Duration.ZERO, MonotonicClock.system()));
    }

    private List<String> listNames() throws IOException {
        List<String> names = new ArrayList<>();
        try (var stream = Files.list(tmp)) {
            stream.forEach(p -> names.add(p.getFileName().toString()));
        }
        names.sort(null);
        return names;
    }
}
