package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2729}: "du" in einer Sie-Beziehung wird gemeldet. */
class Chapter9RegisterTest {

    @Test
    void wrongAddressIsReportedPerSpeaker(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("script.vjava"), """
                define b = Character("Butler");
                define f = Character("Freundin");

                config:
                    register_b = "formal"
                    register_f = "informal"

                label start:
                    b "May I help you?"
                    if True:
                        b "Your coat, please."
                    f "Are you coming?"
                    f "Thank you."

                translate german strings:
                    old "May I help you?"
                    new "Kann ich dir helfen?"
                    old "Your coat, please."
                    new "Darf ich Ihren Mantel nehmen?"
                    old "Are you coming?"
                    new "Kommen Sie mit?"
                    old "Thank you."
                    new "Danke. Sie sind schon da."
                """);
        List<QaFinding> findings = RegisterQaCheck.check(ProjectScanner.scan(dir), "german");
        assertEquals(2, findings.size(), findings.toString());
        assertTrue(findings.get(0).message().startsWith("b: \"dir\""));
        assertTrue(findings.get(1).message().startsWith("f: \"Sie\""));
    }
}
