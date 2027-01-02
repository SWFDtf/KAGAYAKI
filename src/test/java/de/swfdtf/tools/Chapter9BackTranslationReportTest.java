package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2684}: Rückübersetzung im LQA-Bericht. */
class Chapter9BackTranslationReportTest {

    @TempDir
    Path dir;

    @Test
    void aLostNegationShowsUpAsCriticalInTheReport() throws IOException {
        Files.writeString(dir.resolve("s.vjava"), "translate english strings:\n    old \"Öffne die Tür nicht.\"\n"
                + "    new \"Open the door.\"\n    old \"Geh jetzt.\"\n    new \"Go now.\"\n");
        Files.writeString(dir.resolve("back.json"),
                "{\"Open the door.\": \"Öffne die Tür.\", \"Go now.\": \"Geh jetzt.\"}");
        Files.writeString(dir.resolve("lqa.json"), "{\"backTranslations\": \"back.json\"}");

        LqaAuditRunner.Report report = LqaAuditRunner.auditProject(dir);

        assertEquals(1, report.issues().size());
        assertEquals("BACK_QA_NEGATION_MISMATCH", report.issues().get(0).check());
        assertEquals(LqaAuditRunner.Severity.CRITICAL, report.issues().get(0).severity());
        assertTrue(report.toHtml().contains("Rückübersetzung"));
        assertTrue(!report.passed());
    }
}
