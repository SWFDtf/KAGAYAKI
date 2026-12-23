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

class DocTestRunnerTest {

    private static final String HEAD = """
            module rechnen

            /// Verdoppelt eine Zahl.
            /// ```vjava
            """;
    private static final String TAIL = """
            /// ```
            def doppelt(x: Int) -> Int:
                return x * 2
            """;

    @TempDir
    Path dir;

    private DocTestRunner.Report run(String... example) throws IOException {
        StringBuilder source = new StringBuilder(HEAD);
        for (String line : example) {
            source.append("/// ").append(line).append('\n');
        }
        Files.writeString(dir.resolve("rechnen.vjava"), source.append(TAIL));
        return DocTestRunner.run(dir);
    }

    @Test
    void correctExampleIsExecutedAndPasses() throws IOException {
        DocTestRunner.Report report = run("let a = doppelt(2)", "doppelt(a) // => 8");
        assertEquals(1, report.examples());
        assertTrue(report.passed(), report.failures().toString());
    }

    @Test
    void compileErrorFailsWithOriginalLine() throws IOException {
        DocTestRunner.Report report = run("let a = 1", "let b = doppelt(\"x\")");
        assertEquals(1, report.failures().size(), report.failures().toString());
        assertEquals(6, report.failures().get(0).line(), report.failures().toString());
    }

    @Test
    void syntaxErrorFailsWithOriginalLine() throws IOException {
        DocTestRunner.Report report = run("let a = 1", "let = )");
        assertEquals(6, report.failures().get(0).line(), report.failures().toString());
    }

    @Test
    void runtimeErrorFailsWithOriginalLine() throws IOException {
        DocTestRunner.Report report = run("let a = 0", "let b = 1", "let c = b / a");
        assertEquals(7, report.failures().get(0).line(), report.failures().toString());
    }

    @Test
    void wrongExpectedValueFailsWithLineAndNonZeroExit() throws IOException {
        DocTestRunner.Report report = run("let a = 2", "doppelt(a) // => 5");
        assertEquals(6, report.failures().get(0).line(), report.failures().toString());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int exit = DocTestRunner.runCli(new String[] {dir.toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8));
        assertEquals(1, exit);
        assertTrue(out.toString(StandardCharsets.UTF_8).contains("rechnen.vjava:6: erwartet 5, erhalten 4"),
                out.toString(StandardCharsets.UTF_8));
    }

    @Test
    void unclosedFenceIsReported() {
        var examples = DocTestRunner.extract(Path.of("a.vjava"), "/// ```vjava\n/// let a = 1\ndef f():\n");
        assertEquals(1, examples.size());
        assertEquals(1, examples.get(0).fenceLine());
        assertTrue(!examples.get(0).closed());
    }
}
