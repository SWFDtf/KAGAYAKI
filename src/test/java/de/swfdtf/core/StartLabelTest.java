package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code --start-label} ({@code #5286}): Kommandozeile und Konstruktor-Kompatibilität. */
class StartLabelTest {

    @TempDir
    Path project;

    @Test
    void flagSetsStartLabel() throws IOException {
        Files.writeString(project.resolve("main.vjava"), "label start:\n    return\n");
        String dir = project.toString();
        assertEquals("kapitel2",
                EngineConfig.fromArgs(new String[] {"--project", dir, "--start-label", "kapitel2"}).startLabel());
        EngineConfig config = EngineConfig.fromArgs(new String[] {"--start-label=ende", "--project", dir});
        assertEquals("ende", config.startLabel());
        assertEquals("ende", config.toBuilder().build().startLabel());
        assertEquals("", EngineConfig.fromArgs(new String[] {"--project", dir}).startLabel());
    }
}
