package de.swfdtf.tools;

import de.swfdtf.parser.HotReloadWatcher.ReloadDelta;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #5360}: Erkennung externer Speicherungen und Latenz bis zum Reload-Callback. */
class ExternalEditorHotReloadTest {

    private static final int ROUNDS = 5;
    private static final long BUDGET_NANOS = TimeUnit.MILLISECONDS.toNanos(500);

    @TempDir
    Path projectRoot;

    @Test
    void externalSaveTriggersCallbackWithinBudgetBestOfFiveRounds() throws Exception {
        Path script = projectRoot.resolve("intro.vjava");
        Files.writeString(script, "label intro");
        LinkedBlockingQueue<Long> callbackNanos = new LinkedBlockingQueue<>();
        ExternalEditorHotReload hotReload = new ExternalEditorHotReload(
                projectRoot, 10, delta -> callbackNanos.add(System.nanoTime()));

        hotReload.start();
        try {
            long best = Long.MAX_VALUE;
            for (int round = 1; round <= ROUNDS; round++) {
                // Länge wächst pro Runde, damit die Dateigröße den Stempel auch bei grobem Zeitstempel ändert.
                Files.writeString(script, "label intro " + "x".repeat(round));
                long savedNanos = System.nanoTime();
                Long reloadedNanos = callbackNanos.poll(2, TimeUnit.SECONDS);
                assertNotNull(reloadedNanos, "Kein Reload-Callback in Runde " + round);
                best = Math.min(best, reloadedNanos - savedNanos);
            }
            assertTrue(best < BUDGET_NANOS, "Beste Latenz " + best + " ns liegt nicht unter 500 ms");
            assertNull(hotReload.lastError());
        } finally {
            hotReload.close();
        }
    }

    @Test
    void noCallbackWithoutFileChange() throws Exception {
        Files.writeString(projectRoot.resolve("intro.vjava"), "label intro");
        LinkedBlockingQueue<ReloadDelta> deltas = new LinkedBlockingQueue<>();
        ExternalEditorHotReload hotReload = new ExternalEditorHotReload(projectRoot, 10, deltas::add);

        hotReload.start();
        try {
            assertNull(deltas.poll(200, TimeUnit.MILLISECONDS));
        } finally {
            hotReload.close();
        }
    }

    @Test
    void callbackFailureIsRecordedAndPollingContinues() throws Exception {
        Path script = projectRoot.resolve("intro.vjava");
        Files.writeString(script, "label intro");
        LinkedBlockingQueue<Long> calls = new LinkedBlockingQueue<>();
        ExternalEditorHotReload hotReload = new ExternalEditorHotReload(projectRoot, 10, delta -> {
            calls.add(System.nanoTime());
            throw new IllegalStateException("Studio nicht erreichbar");
        });

        hotReload.start();
        try {
            Files.writeString(script, "label intro a");
            assertNotNull(calls.poll(2, TimeUnit.SECONDS));
            Files.writeString(script, "label intro bb");
            assertNotNull(calls.poll(2, TimeUnit.SECONDS), "Polling darf nach Callback-Fehler nicht stoppen");
            assertNotNull(hotReload.lastError());
            assertEquals("Studio nicht erreichbar", hotReload.lastError().getMessage());
        } finally {
            hotReload.close();
        }
    }

    @Test
    void rejectsNonPositiveIntervalAndMissingRoot() throws IOException {
        assertThrows(IllegalArgumentException.class,
                () -> new ExternalEditorHotReload(projectRoot, 0, delta -> { }));
        assertThrows(NullPointerException.class,
                () -> new ExternalEditorHotReload(projectRoot, 10, null));
        Path missing = projectRoot.resolve("missing");
        assertThrows(IllegalArgumentException.class,
                () -> new ExternalEditorHotReload(missing, 10, delta -> { }));
        assertFalse(Files.exists(missing));
    }
}
