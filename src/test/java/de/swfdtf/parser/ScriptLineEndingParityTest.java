package de.swfdtf.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft, dass LF-, CRLF-, CR- und UTF-8-BOM-Skripte beim Parsen und Scannen identische Zeilennummern liefern
 * ({@code #5501}).
 */
class ScriptLineEndingParityTest {

    @TempDir
    Path tempDir;

    @Test
    void parseErrorLineNumbersMatchAcrossLfCrlfCrAndBom() throws IOException {
        String lfScript = "label start:\n    \"Zeile 2\"\n    \"Zeile 3\"\n  \"Falsch eingerückt\"\n";
        int expectedLine = parseErrorLine(tempDir.resolve("lf.vjava"), lfScript.getBytes(StandardCharsets.UTF_8));
        int crlfLine = parseErrorLine(
                tempDir.resolve("crlf.vjava"),
                lfScript.replace("\n", "\r\n").getBytes(StandardCharsets.UTF_8));
        int crLine = parseErrorLine(
                tempDir.resolve("cr.vjava"),
                lfScript.replace("\n", "\r").getBytes(StandardCharsets.UTF_8));
        int bomCrlfLine = parseErrorLine(
                tempDir.resolve("bom_crlf.vjava"),
                ("\uFEFF" + lfScript.replace("\n", "\r\n")).getBytes(StandardCharsets.UTF_8));

        assertEquals(4, expectedLine);
        assertEquals(expectedLine, crlfLine);
        assertEquals(expectedLine, crLine);
        assertEquals(expectedLine, bomCrlfLine);
    }

    @Test
    void projectScannerPreservesLineNumbersAndUtf8ForBomCrlfScripts() throws IOException {
        Path lfProject = Files.createDirectories(tempDir.resolve("lf_project"));
        Path crlfProject = Files.createDirectories(tempDir.resolve("crlf_project"));
        String script = "label start:\n    \"Grüße 日本語\"\nlabel second:\n    \"Ende\"\n";

        Files.writeString(lfProject.resolve("main.vjava"), script, StandardCharsets.UTF_8);
        Files.writeString(
                crlfProject.resolve("main.vjava"),
                "\uFEFF" + script.replace("\n", "\r\n"),
                StandardCharsets.UTF_8);

        VJavaAst.ProjectAst lfAst = ProjectScanner.scan(lfProject);
        VJavaAst.ProjectAst crlfAst = ProjectScanner.scan(crlfProject);

        assertEquals(lfAst.labels().get("start").lineNumber(), crlfAst.labels().get("start").lineNumber());
        assertEquals(lfAst.labels().get("second").lineNumber(), crlfAst.labels().get("second").lineNumber());
        VJavaAst.SayStatement crlfSay = (VJavaAst.SayStatement) crlfAst.labels().get("start").statements().get(0);
        assertTrue(crlfSay.text().contains("Grüße 日本語"));
    }

    private static int parseErrorLine(Path file, byte[] bytes) throws IOException {
        Files.write(file, bytes);
        VJavaParseException ex = assertThrows(VJavaParseException.class, () -> VJavaParser.parse(file));
        return ex.getLineNumber();
    }
}
