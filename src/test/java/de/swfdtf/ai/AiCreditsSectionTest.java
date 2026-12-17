package de.swfdtf.ai;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt das Akzeptanzkriterium von {@code #6043}: Ein Projekt mit KI-Assets enthält den Hinweis automatisch im
 * Abspann.
 */
class AiCreditsSectionTest {

    @TempDir
    Path project;

    @Test
    void projectWithAiAssetsGetsCreditLinesAutomaticallyFromSidecars() throws Exception {
        Files.createDirectories(project.resolve("assets"));
        AiResponse response = new LocalMockAiProvider("local-mock")
                .generate(AiRequest.of(AiCapability.TEXT_GENERATION, "Dialog"));
        AiProvenance.writeAsset(project.resolve("assets/dialog.txt"), response,
                Instant.parse("2026-11-30T10:15:30Z"), "kagayaki.raw");
        Files.writeString(project.resolve("assets/haus.txt"), "von Hand geschrieben");

        List<String> lines = AiCreditsSection.scanProject(project);

        assertEquals(1, lines.size());
        assertEquals("assets/dialog.txt: KI-erzeugt mit local-mock, Modell kagayaki-local-mock 1.0.0, 2026-11-30",
                lines.get(0));
        assertEquals("KI-Unterstützung", AiCreditsSection.HEADING);
    }

    @Test
    void projectWithoutAiAssetsGetsNoCreditLines() throws Exception {
        Files.createDirectories(project.resolve("assets"));
        Files.writeString(project.resolve("assets/haus.txt"), "von Hand geschrieben");

        assertTrue(AiCreditsSection.scanProject(project).isEmpty());
    }
}
