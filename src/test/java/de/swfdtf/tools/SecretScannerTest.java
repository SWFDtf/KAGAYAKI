package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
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
 * Belegt #3238: Der Secret-Scanner blockiert einen Dummy-RSA-Schlüssel mit Exit-Code 1.
 */
class SecretScannerTest {

    /** Zur Laufzeit zusammengesetzt, damit der Testquelltext selbst keine Fundstelle ist. */
    private static final String PEM_HEADER = "-----BEGIN " + "RSA PRIVATE KEY-----";

    @Test
    void dummyRsaKeyIsDetectedWithExitCodeOne(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("leak.txt");
        Files.writeString(file, "x\n" + PEM_HEADER + "\nMIIBOgIBAAJBAKj34GkxFhD90vcNLYLInFEX6Ppy1tPf9Cnzj4p4\n"
                + "-----END RSA PRIVATE KEY-----\n", StandardCharsets.UTF_8);

        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        int exit = SecretScanner.run(new String[]{file.toString()},
                new ByteArrayInputStream(new byte[0]), new PrintStream(captured, true, StandardCharsets.UTF_8));

        assertEquals(SecretScanner.EXIT_FINDINGS, exit);
        assertTrue(captured.toString(StandardCharsets.UTF_8).contains("privater Schlüssel (PEM)"));
    }

    @Test
    void cleanTextPassesWithExitCodeZero() throws IOException {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        int exit = SecretScanner.run(new String[]{"--stdin"},
                new ByteArrayInputStream("val x = 1;\nclass Foo {}\n".getBytes(StandardCharsets.UTF_8)),
                new PrintStream(captured, true, StandardCharsets.UTF_8));

        assertEquals(SecretScanner.EXIT_CLEAN, exit);
        assertEquals("", captured.toString(StandardCharsets.UTF_8));
    }

    @Test
    void awsKeyAndGithubTokenAreDetected() {
        List<SecretScanner.Finding> findings = SecretScanner.scan("diff",
                "+key = \"AKIAABCDEFGHIJKLMNOP\"\n+t = \"ghp_" + "a".repeat(36) + "\"\n");

        assertEquals(2, findings.size());
        assertEquals(1, findings.get(0).line());
        assertEquals(2, findings.get(1).line());
    }

    @Test
    void ordinaryCodeIsNotFlagged() {
        assertTrue(SecretScanner.scan("src", "private static final String NAME = \"Kagayaki\";\n").isEmpty());
        assertTrue(SecretScanner.scan("src", "int token = 3;\n").isEmpty());
    }
}
