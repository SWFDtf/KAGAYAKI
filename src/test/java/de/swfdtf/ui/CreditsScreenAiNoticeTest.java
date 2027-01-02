package de.swfdtf.ui;

import de.swfdtf.ai.AiCapability;
import de.swfdtf.ai.AiCreditsSection;
import de.swfdtf.ai.AiProvenance;
import de.swfdtf.ai.AiResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #6043}: Ein Projekt mit KI-Assets enthält den KI-Hinweis automatisch im Abspann.
 */
class CreditsScreenAiNoticeTest {

    private static final Instant WHEN = Instant.parse("2026-10-15T10:30:00Z");

    @Test
    void projectWithAiAssetsAutomaticallyIncludesAiNoticeInCredits(@TempDir Path projectDir) throws IOException {
        Path asset = projectDir.resolve("assets/images/bg_forest.png");
        Files.createDirectories(asset.getParent());
        AiResponse response = new AiResponse(
                "local-img",
                "sketch-v1",
                "1.2.0",
                AiCapability.IMAGE_GENERATION,
                "image/png",
                "fake-png".getBytes(StandardCharsets.UTF_8));
        AiProvenance.writeAsset(asset, response, WHEN, "png-importer");

        CreditsScreen screen = new CreditsScreen(projectDir);
        screen.setSections(List.of(new CreditsScreen.CreditSection("Engine", List.of("KAGAYAKI"))));
        screen.onShow();

        List<CreditsScreen.CreditSection> sections = screen.getSections();
        assertEquals(2, sections.size(), "Abspann muss den KI-Hinweis automatisch anhängen");
        assertEquals("Engine", sections.get(0).heading());
        assertEquals(AiCreditsSection.HEADING, sections.get(1).heading());
        assertEquals(1, sections.get(1).entries().size());
        String line = sections.get(1).entries().get(0);
        assertTrue(line.contains("assets/images/bg_forest.png"), line);
        assertTrue(line.contains("KI-erzeugt"), line);
        assertTrue(line.contains("local-img"), line);
        assertTrue(line.contains("sketch-v1"), line);
        assertTrue(line.contains("1.2.0"), line);
    }

    @Test
    void projectWithoutAiAssetsDoesNotAddEmptyAiSection(@TempDir Path projectDir) {
        CreditsScreen screen = new CreditsScreen(projectDir);
        screen.setSections(List.of(new CreditsScreen.CreditSection("Story", List.of("Autor"))));
        screen.onShow();

        assertEquals(1, screen.getSections().size());
        assertEquals("Story", screen.getSections().get(0).heading());
    }
}
