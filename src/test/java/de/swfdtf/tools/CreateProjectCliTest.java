package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link CreateProjectCli}: Standardziel, Vorlagenwahl, optionale Startklasse und Überschreibschutz.
 */
class CreateProjectCliTest {

    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private int run(Path dir, String... args) {
        return CreateProjectCli.run(args, dir, new PrintStream(new ByteArrayOutputStream()),
                new PrintStream(err, true, StandardCharsets.UTF_8));
    }

    @Test
    void createsLintCleanStarterInProjectFolderWithoutMain(@TempDir Path dir) throws IOException {
        assertEquals(0, run(dir));
        assertTrue(Files.isRegularFile(dir.resolve("project/project.vjava.json")));
        assertTrue(VJavaLinter.lint(dir.resolve("project")).isClean());
        assertFalse(Files.exists(dir.resolve("src")));
    }

    @Test
    void writesSmallMainOnRequestIntoChosenDirectory(@TempDir Path dir) throws IOException {
        assertEquals(0, run(dir, "--dir", "spiel", "--template", "minimal", "--with-main"));
        assertTrue(Files.isRegularFile(dir.resolve("spiel/main.vjava")));
        assertTrue(Files.readString(dir.resolve("src/main/java/game/Main.java")).contains("de.swfdtf.Main.main(args)"));
    }

    @Test
    void refusesNonEmptyDirectoryAndExistingMain(@TempDir Path dir) throws IOException {
        Path keep = Files.createDirectories(dir.resolve("project")).resolve("keep.txt");
        Files.writeString(keep, "bleibt");
        assertEquals(2, run(dir));
        assertEquals("bleibt", Files.readString(keep));
        assertFalse(Files.exists(dir.resolve("project/project.vjava.json")));

        Path main = Files.createDirectories(dir.resolve("src/main/java/game")).resolve("Main.java");
        Files.writeString(main, "eigen");
        assertEquals(2, run(dir, "--dir", "neu", "--with-main"));
        assertEquals("eigen", Files.readString(main));
        assertFalse(Files.exists(dir.resolve("neu")));
    }

    @Test
    void rejectsUnknownTemplateAndSwitchBeforeWriting(@TempDir Path dir) {
        assertEquals(2, run(dir, "--template", "gibtsnicht"));
        assertTrue(err.toString(StandardCharsets.UTF_8).contains("TOP_DOWN_RPG"));
        assertEquals(2, run(dir, "--unbekannt", "x"));
        assertEquals(2, run(dir, "--dir"));
        assertFalse(Files.exists(dir.resolve("project")));
    }
}
