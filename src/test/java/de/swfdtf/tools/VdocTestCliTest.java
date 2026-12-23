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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1164}: der CLI-Lauf {@code vdoc-test} meldet das fehlgeschlagene Beispiel mit
 * Quelldatei und Kommentarzeile.
 */
class VdocTestCliTest {

    @TempDir
    Path root;

    @Test
    void cliReportsFailingExampleWithFileAndCommentLine() throws IOException {
        Files.writeString(root.resolve("demo.vjava"), """
                module demo
                /// Addiert zwei Zahlen.
                /// ```vjava
                /// module ex
                /// def example() -> Int:
                ///     return 2 + 3
                /// ```
                /// expect: 6
                def add(a: Int, b: Int) -> Int:
                    return a + b
                """, StandardCharsets.UTF_8);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        int exit = VdocTestCli.run(root, new PrintStream(buffer, true, StandardCharsets.UTF_8));

        String output = buffer.toString(StandardCharsets.UTF_8);
        assertEquals(1, exit, output);
        assertTrue(output.contains("demo.vjava:3: vdoc-test: erwartet 6, erhalten 5"), output);
        assertTrue(output.contains("1 fehlgeschlagen"), output);
    }
}
