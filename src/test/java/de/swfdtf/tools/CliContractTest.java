package de.swfdtf.tools;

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

/**
 * Belegt {@code #3265}: Alle CLI-Unterkommandos ({@code lint}, {@code build}, {@code pack}, {@code test},
 * {@code bench}) liefern ihre dokumentierten Exit-Codes und gegen {@code cli-report.schema.json} gültige
 * JSON-Berichte.
 */
class CliContractTest {

    @Test
    void allContractSubcommandsPassAndMatchJsonSchema(@TempDir Path dir) throws IOException {
        Path project = dir.resolve("starter");
        ProjectTemplateGenerator.generate(project, "CliContract", "2D",
                ProjectTemplateGenerator.TemplateType.STARTER);

        assertValidContract(new String[] {"lint", project.toString(), "--json"}, 0);
        assertValidContract(new String[] {"build", project.toString(), dir.resolve("out-build").toString(), "--json"},
                0);
        assertValidContract(new String[] {"pack", project.toString(), dir.resolve("game.vpak").toString(), "--json"},
                0);
        assertValidContract(new String[] {"test", project.toString(), "--json"}, 0);
        assertValidContract(new String[] {"bench", project.toString(), "--json"}, 0);
    }

    @Test
    void failureAndUsageExitCodesMatchSchemaContract(@TempDir Path dir) throws IOException {
        Path broken = dir.resolve("broken");
        Files.createDirectories(broken);
        Files.writeString(broken.resolve("main.vjava"),
                "label start:\n    jump does_not_exist\n", StandardCharsets.UTF_8);

        assertValidContract(new String[] {"lint", broken.toString(), "--json"}, 1);
        assertValidContract(new String[] {"build", broken.toString(), dir.resolve("b").toString(), "--json"}, 1);
        assertValidContract(new String[] {"pack", dir.resolve("missing").toString(),
            dir.resolve("m.vpak").toString(), "--json"}, 1);
        assertValidContract(new String[] {"test", broken.toString(), "--json"}, 1);
        assertValidContract(new String[] {"bench", dir.resolve("missing").toString(), "--json"}, 1);
        assertValidContract(new String[] {"lint", "--json"}, 2);
    }

    @Test
    void schemaValidatorRejectsInvalidCliReport() {
        List<String> errors = CliReportSchema.validate("{\"schemaVersion\":\"9.9\",\"command\":\"unknown\"}");
        assertTrue(!errors.isEmpty(), "ungültiges JSON-Dokument muss abgelehnt werden");
    }

    private static void assertValidContract(String[] args, int expectedExit) {
        ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
        ByteArrayOutputStream errBuf = new ByteArrayOutputStream();
        int exit = StudioCliRunner.run(args,
                new PrintStream(outBuf, true, StandardCharsets.UTF_8),
                new PrintStream(errBuf, true, StandardCharsets.UTF_8));
        String json = outBuf.toString(StandardCharsets.UTF_8).trim();
        assertEquals(expectedExit, exit, "stdout=" + json + " stderr=" + errBuf.toString(StandardCharsets.UTF_8));
        List<String> violations = CliReportSchema.validate(json);
        assertEquals(List.of(), violations, "Schema-Verstöße für " + String.join(" ", args) + ": " + json);
    }
}
