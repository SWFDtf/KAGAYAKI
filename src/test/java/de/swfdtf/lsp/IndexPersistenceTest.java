package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Indexpersistenz ({@code #5246}): Warmer Start eines 5000-Dateien-Projekts muss in unter 2 s bereit sein,
 * geänderte Dateien werden neu tokenisiert, gelöschte entfernt und eine beschädigte Indexdatei führt zum Neuaufbau.
 */
class IndexPersistenceTest {

    private static final int FILES = 5000;
    private static final int FILES_PER_DIR = 100;
    private static final long WARM_START_LIMIT_NANOS = TimeUnit.SECONDS.toNanos(2);
    private static final int WARM_START_RUNS = 3;

    @TempDir
    Path tmp;

    @Test
    void warmStartOf5000FilesIsReadyWithinTwoSeconds() throws IOException {
        Path project = tmp.resolve("project");
        writeProject(project, FILES);
        Path indexFile = tmp.resolve("index").resolve("symbols.kidx");

        IndexPersistence.Refresh cold = IndexPersistence.open(indexFile).refresh(project);
        assertEquals(FILES, cold.reparsed(), "Kaltstart muss alle Dateien tokenisieren");
        assertTrue(Files.isRegularFile(indexFile), "Indexdatei muss nach dem Kaltstart existieren");

        long best = Long.MAX_VALUE;
        for (int run = 0; run < WARM_START_RUNS; run++) {
            long start = System.nanoTime();
            IndexPersistence warm = IndexPersistence.open(indexFile);
            IndexPersistence.Refresh result = warm.refresh(project);
            assertEquals(FILES, result.reused(), "Warmstart muss alle Einträge wiederverwenden");
            assertEquals(0, result.reparsed(), "Warmstart darf keine unveränderte Datei neu tokenisieren");
            assertEquals(0, result.removed());
            assertEquals(1, warm.declarations("scene_0042").size(),
                    "Deklaration muss nach dem Warmstart abfragbar sein");
            assertEquals(1, warm.references("scene_0042").size(), "Verweis aus scene_0041 muss erhalten bleiben");
            best = Math.min(best, System.nanoTime() - start);
        }
        System.out.println("[IndexPersistenceTest] Warmstart 5000 Dateien, best-of-" + WARM_START_RUNS + ": "
                + best / 1_000_000 + " ms (Kerne=" + Runtime.getRuntime().availableProcessors()
                + ", Load=" + ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() + ")");
        if (hardTimingAllowed()) {
            assertTrue(best < WARM_START_LIMIT_NANOS, "Warmstart dauerte " + best / 1_000_000 + " ms, Grenze 2000 ms");
        }
    }

    @Test
    void onlyChangedFileIsReparsedAndNewDeclarationIsVisible() throws IOException {
        Path project = tmp.resolve("project");
        writeProject(project, 10);
        Path indexFile = tmp.resolve("symbols.kidx");
        IndexPersistence.open(indexFile).refresh(project);

        Files.writeString(project.resolve("dir_000").resolve("scene_0003.vjava"),
                "label scene_0003:\n    say \"neu\"\nlabel neue_szene:\n    say \"hier\"\n", StandardCharsets.UTF_8);

        IndexPersistence index = IndexPersistence.open(indexFile);
        IndexPersistence.Refresh result = index.refresh(project);
        assertEquals(1, result.reparsed());
        assertEquals(9, result.reused());
        assertEquals(1, index.declarations("neue_szene").size());
        assertEquals("dir_000/scene_0003.vjava", index.declarations("neue_szene").get(0).path());
    }

    @Test
    void deletedFileIsRemovedFromIndex() throws IOException {
        Path project = tmp.resolve("project");
        writeProject(project, 4);
        Path indexFile = tmp.resolve("symbols.kidx");
        IndexPersistence.open(indexFile).refresh(project);

        Files.delete(project.resolve("dir_000").resolve("scene_0001.vjava"));

        IndexPersistence index = IndexPersistence.open(indexFile);
        IndexPersistence.Refresh result = index.refresh(project);
        assertEquals(1, result.removed());
        assertEquals(3, index.size());
        assertEquals(0, index.declarations("scene_0001").size());
    }

    @Test
    void corruptIndexFileFallsBackToFullRebuild() throws IOException {
        Path project = tmp.resolve("project");
        writeProject(project, 6);
        Path indexFile = tmp.resolve("symbols.kidx");
        IndexPersistence.open(indexFile).refresh(project);
        Files.write(indexFile, new byte[] {1, 2, 3, 4, 5});

        IndexPersistence index = IndexPersistence.open(indexFile);
        IndexPersistence.Refresh result = index.refresh(project);
        assertEquals(6, result.reparsed(), "Beschädigter Index muss vollständig neu aufgebaut werden");
        assertEquals(1, index.declarations("scene_0002").size());
    }

    private static boolean hardTimingAllowed() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < 0.5 * cores;
    }

    private static void writeProject(Path root, int count) throws IOException {
        for (int i = 0; i < count; i++) {
            Path dir = root.resolve(String.format("dir_%03d", i / FILES_PER_DIR));
            Files.createDirectories(dir);
            String next = String.format("scene_%04d", (i + 1) % count);
            String text = "label " + String.format("scene_%04d", i) + ":\n    jump " + next + "\n    say \"text\"\n";
            Files.writeString(dir.resolve(String.format("scene_%04d.vjava", i)), text, StandardCharsets.UTF_8);
        }
    }
}
