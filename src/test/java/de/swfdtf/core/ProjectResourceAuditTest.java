package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ProjectResourceAudit} ({@code #1789}). */
class ProjectResourceAuditTest {

    @TempDir
    Path project;

    @Test
    void cleanProjectExitsZero() throws IOException {
        write("main.vjava", "show \"assets/textures/hero.png\"\nload \"assets/materials/hero.json\"\n");
        write("assets/materials/hero.json", "{\"albedo\": \"../textures/hero.png\"}");
        binary("assets/textures/hero.png");

        ProjectResourceAudit.Report report = ProjectResourceAudit.analyze(project);
        assertTrue(report.isClean());
        assertEquals(List.of(), report.orphans());
        assertEquals(2, report.assetCount());
        assertEquals(2, report.reachableCount());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int exit = ProjectResourceAudit.run(new String[] {project.toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(out, true, StandardCharsets.UTF_8));
        assertEquals(ProjectResourceAudit.EXIT_CLEAN, exit);
    }

    @Test
    void unreferencedAssetsAreListedAndExitOne() throws IOException {
        write("main.vjava", "show \"assets/textures/hero.png\"\n");
        binary("assets/textures/hero.png");
        binary("assets/textures/unused.png");
        binary("assets/old/old.glb");

        ProjectResourceAudit.Report report = ProjectResourceAudit.analyze(project);
        assertEquals(List.of("assets/old/old.glb", "assets/textures/unused.png"), report.orphans());
        assertEquals(3, report.assetCount());
        assertEquals(1, report.reachableCount());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PrintStream stream = new PrintStream(out, true, StandardCharsets.UTF_8);
        int exit = ProjectResourceAudit.run(new String[] {project.toString()}, stream, stream);
        assertEquals(ProjectResourceAudit.EXIT_ORPHANS, exit);
        String text = out.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("assets/old/old.glb"));
        assertTrue(text.contains("assets/textures/unused.png"));
    }

    @Test
    void missingDirectoryReturnsErrorExitCode() {
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        PrintStream errStream = new PrintStream(err, true, StandardCharsets.UTF_8);
        int exit = ProjectResourceAudit.run(new String[] {project.resolve("nope").toString()},
                new PrintStream(new ByteArrayOutputStream()), errStream);
        assertEquals(ProjectResourceAudit.EXIT_ERROR, exit);
    }

    private void write(String rel, String text) throws IOException {
        Path file = project.resolve(rel);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }

    private void binary(String rel) throws IOException {
        Path file = project.resolve(rel);
        Files.createDirectories(file.getParent());
        Files.write(file, new byte[] {(byte) 0x89, 'P', 'N', 'G'});
    }
}
