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

/** {@code setupIde}: legt Gradle-Dateien an und ueberschreibt nichts. */
class IdeSetupTest {

    private static PrintStream sink() {
        return new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
    }

    @Test
    void createsBothFiles(@TempDir Path project) throws IOException {
        IdeSetup.run(project, sink());
        String build = Files.readString(project.resolve("build.gradle"));
        assertTrue(build.contains("io.github.swfdtf:kagayaki:" + de.swfdtf.core.EngineVersion.VERSION));
        assertTrue(build.contains("testGame"));
        assertTrue(Files.readString(project.resolve("settings.gradle")).startsWith("rootProject.name"));
    }

    @Test
    void neverOverwrites(@TempDir Path project) throws IOException {
        Files.writeString(project.resolve("build.gradle"), "meins");
        Files.writeString(project.resolve("settings.gradle.kts"), "meins");
        IdeSetup.run(project, sink());
        assertEquals("meins", Files.readString(project.resolve("build.gradle")));
        assertFalse(Files.exists(project.resolve("settings.gradle")));
    }
}
