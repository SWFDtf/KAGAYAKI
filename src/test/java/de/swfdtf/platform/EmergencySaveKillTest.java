package de.swfdtf.platform;

import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Erzwungenes Beenden eines echten Kindprozesses nach dem Hintergrundwechsel ({@code #5476}).
 *
 * <p>Das Kind spielt Dialogzeilen vor, sichert per {@link EmergencySaveHook} und läuft weiter. Der Elternprozess
 * beendet das Kind mit {@link Process#destroyForcibly()} und lädt den Spielstand neu. Die Zeile muss der
 * Position zum Hintergrundzeitpunkt entsprechen.</p>
 */
class EmergencySaveKillTest {

    @TempDir
    Path tmp;

    @Test
    void forcedTerminationAfterBackgroundKeepsDialogueProgress() throws Exception {
        Path savesDir = Files.createDirectories(tmp.resolve("saves"));
        Process child = startChild(savesDir, tmp.resolve("stage"), "once");
        try (BufferedReader out = new BufferedReader(new InputStreamReader(
                child.getInputStream(), StandardCharsets.UTF_8))) {
            String line = readLine(out);
            assertEquals("SAVED " + EmergencySaveChild.BACKGROUND_LINE + " SAVED", line);
            Thread.sleep(300);
            child.destroyForcibly();
            assertTrue(child.waitFor(30, TimeUnit.SECONDS), "Kind ließ sich nicht beenden");
        } finally {
            child.destroyForcibly();
        }

        SaveSlotData loaded = new SaveManager(savesDir).quickLoad(null);
        assertEquals(EmergencySaveChild.BACKGROUND_LINE, loaded.scriptPosition().statementIndex());
        assertEquals("chapter_one", loaded.scriptPosition().currentLabel());
    }

    @Test
    void killDuringRepeatedWritesNeverLeavesPartialSave() throws Exception {
        Path savesDir = Files.createDirectories(tmp.resolve("saves"));
        Process child = startChild(savesDir, tmp.resolve("stage"), "loop");
        int lastReported = 0;
        try (BufferedReader out = new BufferedReader(new InputStreamReader(
                child.getInputStream(), StandardCharsets.UTF_8))) {
            List<String> lines = new ArrayList<>();
            long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(1500);
            while (System.nanoTime() < deadline) {
                lines.add(readLine(out));
            }
            child.destroyForcibly();
            assertTrue(child.waitFor(30, TimeUnit.SECONDS), "Kind ließ sich nicht beenden");
            lastReported = lastSavedLine(lines);
        } finally {
            child.destroyForcibly();
        }

        assertTrue(lastReported > 0, "Kind hat vor dem Beenden keine Sicherung gemeldet");
        SaveSlotData loaded = new SaveManager(savesDir).loadSlot(SaveManager.QUICK_SAVE_SLOT);
        int position = loaded.scriptPosition().statementIndex();
        assertTrue(position >= lastReported,
                "Gespeicherte Zeile " + position + " liegt hinter der letzten gemeldeten " + lastReported);
    }

    private static int lastSavedLine(List<String> lines) {
        int last = 0;
        for (String line : lines) {
            if (line != null && line.startsWith("SAVED ")) {
                last = Integer.parseInt(line.split(" ")[1]);
            }
        }
        return last;
    }

    private static String readLine(BufferedReader out) throws Exception {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return out.readLine();
            } catch (java.io.IOException ex) {
                throw new java.io.UncheckedIOException(ex);
            }
        }).get(60, TimeUnit.SECONDS);
    }

    private static Process startChild(Path savesDir, Path staging, String mode) throws Exception {
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        ProcessBuilder builder = new ProcessBuilder(
                java.toString(),
                "-cp", System.getProperty("java.class.path"),
                EmergencySaveChild.class.getName(),
                savesDir.toString(), staging.toString(), mode);
        builder.redirectError(ProcessBuilder.Redirect.INHERIT);
        return builder.start();
    }
}
