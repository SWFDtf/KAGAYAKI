package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests zu {@code #5552}: JVM-Optionen für das AppCDS-Startabbild. Die Messung der Startzeit steht im Abschlussbericht.
 */
class StartupArchiveTest {

    @TempDir
    Path tempDir;

    @Test
    void dumpAndUseOptionsReferenceTheSameAbsoluteArchive() {
        StartupArchive archive = StartupArchive.in(tempDir);
        Path expected = tempDir.toAbsolutePath().normalize().resolve(StartupArchive.FILE_NAME);
        assertEquals(expected, archive.file());
        assertEquals(List.of("-XX:ArchiveClassesAtExit=" + expected), archive.dumpOptions());
        assertEquals(List.of("-XX:SharedArchiveFile=" + expected, "-Xshare:auto"), archive.useOptions());
    }

    @Test
    void launchOptionsAreEmptyUntilTheArchiveExists() throws IOException {
        StartupArchive archive = StartupArchive.in(tempDir);
        assertFalse(archive.isPresent());
        assertEquals(List.of(), archive.launchOptions());
        Files.writeString(archive.file(), "archive");
        assertTrue(archive.isPresent());
        assertEquals(archive.useOptions(), archive.launchOptions());
    }

    @Test
    void relativePathsAreNormalizedToAbsoluteForm() {
        StartupArchive archive = new StartupArchive(Path.of("build", "..", "build", "x.jsa"));
        assertTrue(archive.file().isAbsolute());
        assertEquals(Path.of("build", "x.jsa").toAbsolutePath().normalize(), archive.file());
    }
}
