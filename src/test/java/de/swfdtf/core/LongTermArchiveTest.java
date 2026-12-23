package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #5616}: Start eines archivierten Projekts in einer isolierten Referenzumgebung. */
class LongTermArchiveTest {

    @TempDir
    Path dir;

    @Test
    void archivedDemoProjectStartsWithArchivedRuntimeOnly() throws Exception {
        Path archive = dir.resolve("demo.kgyarchive");
        LongTermArchive.create(Path.of("demo/project"), engineClasspath(), "de.swfdtf.StandaloneMain", archive);
        Path sandbox = dir.resolve("sandbox");

        LongTermArchive.LaunchResult result = LongTermArchive.launch(archive, sandbox,
                List.of("--project", "{project}", "--headless", "--smoke-test", "--start-label", "start"), 120);

        assertEquals(0, result.exitCode(), result.output());
        Path root = sandbox.toRealPath();
        assertTrue(result.javaCommand().startsWith(root.resolve("jre")), "Laufzeit stammt aus dem Archiv");
        int classPathIndex = result.command().indexOf("-cp") + 1;
        for (String entry : result.command().get(classPathIndex).split(File.pathSeparator)) {
            assertTrue(Path.of(entry).startsWith(root), "Klassenpfad außerhalb der Sandbox: " + entry);
        }
        assertTrue(result.output().contains("headless=true"), result.output());
        assertTrue(!result.output().contains("Exception") && !result.output().contains("Failed to"),
                result.output());
        assertTrue(Files.readString(root.resolve(LongTermArchive.EMULATION_DOC), StandardCharsets.UTF_8)
                .contains("de.swfdtf.StandaloneMain"));
    }

    @Test
    void archivedScriptIsExecutedByTheArchivedEngine() throws Exception {
        Path project = Files.createDirectories(dir.resolve("mini"));
        Files.copy(Path.of("demo/project/project.vjava.json"), project.resolve("project.vjava.json"));
        Files.writeString(project.resolve("main.vjava"), String.join("\n",
                "label start:",
                "    @->{",
                "        System.out.println(\"ARCHIV-SKRIPT \" + System.getProperty(\"user.home\"));",
                "    }<<",
                "    \"Ende\"",
                ""), StandardCharsets.UTF_8);
        Path archive = dir.resolve("mini.kgyarchive");
        LongTermArchive.create(project, engineClasspath(), "de.swfdtf.StandaloneMain", archive);
        Path sandbox = dir.resolve("mini-sandbox");

        LongTermArchive.LaunchResult result = LongTermArchive.launch(archive, sandbox,
                List.of("--project", "{project}", "--headless", "--smoke-test", "--start-label", "start"), 120);

        assertEquals(0, result.exitCode(), result.output());
        assertTrue(result.output().contains("ARCHIV-SKRIPT " + sandbox.toRealPath().resolve("home")),
                result.output());
    }

    @Test
    void manipulatedArchiveIsRejected() throws IOException {
        Path archive = dir.resolve("broken.kgyarchive");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archive))) {
            zip.putNextEntry(new ZipEntry("project/main.vjava"));
            zip.write("label start:".getBytes(StandardCharsets.UTF_8));
            zip.putNextEntry(new ZipEntry(LongTermArchive.MANIFEST));
            zip.write("0000  project/main.vjava\n".getBytes(StandardCharsets.UTF_8));
        }
        IOException error = assertThrows(IOException.class,
                () -> LongTermArchive.launch(archive, dir.resolve("s2"), List.of(), 10));
        assertTrue(error.getMessage().contains("Prüfsumme"), error.getMessage());
    }

    private static List<Path> engineClasspath() {
        return Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
                .filter(entry -> entry.contains("lwjgl") || entry.contains("joml") || entry.contains("gson")
                        || entry.endsWith("classes/java/main") || entry.endsWith("resources/main"))
                .map(Path::of)
                .filter(Files::exists)
                .toList();
    }
}
