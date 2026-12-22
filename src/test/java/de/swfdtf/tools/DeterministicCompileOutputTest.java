package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link DeterministicCompileOutput} (Ziel #5307). Verschiedene Rechner sind hier durch verschiedene
 * Verzeichnisse, Schreibreihenfolgen und Zeitstempel nachgebildet; ein echter Zwei-Rechner-Vergleich fehlt.
 */
class DeterministicCompileOutputTest {

    private static final String MAIN = """
            label start:
                "Hallo"
                jump ende
            """;

    private static final String CHAPTER = """
            label ende:
                "Ende"
                return
            """;

    @Test
    void sameSourceInDifferentDirectoriesGivesIdenticalHash(@TempDir Path base) throws IOException {
        Path first = Files.createDirectories(base.resolve("rechner a").resolve("projekt"));
        Path second = Files.createDirectories(base.resolve("rechner b").resolve("anderer ordner").resolve("projekt"));
        writeProject(first, false, 1_000_000L);
        writeProject(second, true, 9_999_999_999L);

        DeterministicCompileOutput.Output a = DeterministicCompileOutput.compile(first, "start");
        DeterministicCompileOutput.Output b = DeterministicCompileOutput.compile(second, "start");

        assertEquals(a.sha256(), b.sha256());
        assertEquals(a.text(), b.text());
        assertFalse(a.text().contains(first.toString()));
        assertFalse(a.text().contains(base.toString()));
    }

    @Test
    void changedSourceChangesTheHash(@TempDir Path dir) throws IOException {
        writeProject(dir, false, 1_000_000L);
        String before = DeterministicCompileOutput.compile(dir, "start").sha256();

        Files.writeString(dir.resolve("main.vjava"), MAIN.replace("Hallo", "Servus"), StandardCharsets.UTF_8);
        String after = DeterministicCompileOutput.compile(dir, "start").sha256();

        assertNotEquals(before, after);
    }

    @Test
    void hashIsLowercaseHexOfSha256(@TempDir Path dir) throws IOException {
        writeProject(dir, false, 1_000_000L);

        String hash = DeterministicCompileOutput.compile(dir, "start").sha256();

        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"));
        assertEquals(DeterministicCompileOutput.sha256Hex(
                DeterministicCompileOutput.compile(dir, "start").text()), hash);
    }

    /** Schreibt das Projekt; {@code reversed} ändert die Reihenfolge und die Zeitstempel der Dateien. */
    private static void writeProject(Path dir, boolean reversed, long mtimeMillis) throws IOException {
        Path main = dir.resolve("main.vjava");
        Path chapter = dir.resolve("kapitel.vjava");
        if (reversed) {
            Files.writeString(chapter, CHAPTER, StandardCharsets.UTF_8);
            Files.writeString(main, MAIN, StandardCharsets.UTF_8);
        } else {
            Files.writeString(main, MAIN, StandardCharsets.UTF_8);
            Files.writeString(chapter, CHAPTER, StandardCharsets.UTF_8);
        }
        Files.setLastModifiedTime(main, FileTime.fromMillis(mtimeMillis));
        Files.setLastModifiedTime(chapter, FileTime.fromMillis(mtimeMillis + 5_000L));
    }
}
