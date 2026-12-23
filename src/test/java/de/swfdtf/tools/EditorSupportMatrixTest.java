package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@link EditorSupportMatrix} ({@code #5395}): Die Matrix wird aus CI-Testergebnissen
 * (JUnit-XML) erzeugt.
 */
class EditorSupportMatrixTest {

    private static final String REPORT = """
            <?xml version="1.0" encoding="UTF-8"?>
            <testsuite name="editor-support" tests="5">
              <testcase name="support[VS Code|1.90|Breakpoints]" classname="ci"/>
              <testcase name="support[VS Code|1.90|Hover]" classname="ci"><failure message="x"/></testcase>
              <testcase name="support[IntelliJ|2025.2|Hover]" classname="ci"/>
              <testcase name="support[Neovim|0.10|Hover]" classname="ci"><skipped/></testcase>
              <testcase name="unrelated" classname="ci"/>
            </testsuite>
            """;

    @TempDir
    Path tempDir;

    @Test
    void matrixIsGeneratedFromJUnitReports() throws IOException {
        Files.writeString(tempDir.resolve("TEST-editor.xml"), REPORT, StandardCharsets.UTF_8);

        List<EditorSupportMatrix.Entry> entries = EditorSupportMatrix.readJUnitReports(tempDir);
        String md = EditorSupportMatrix.markdown(entries);

        assertEquals(3, entries.size(), "Skipped und fremde Testfälle gehören nicht in die Matrix");
        assertTrue(md.contains("## VS Code\n\n| Feature | 1.90 |\n"), md);
        assertTrue(md.contains("| Breakpoints | ja |"), md);
        assertTrue(md.contains("| Hover | nein |"), md);
        assertTrue(md.contains("## IntelliJ"), md);
        assertTrue(md.contains("| Hover | ja |"), md);
        assertTrue(!md.contains("Neovim"), md);
    }
}
