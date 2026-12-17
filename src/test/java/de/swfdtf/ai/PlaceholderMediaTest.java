package de.swfdtf.ai;

import de.swfdtf.assets.AssetMeta;
import de.swfdtf.tools.ExportPreFlightChecker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft Platzhalter-Sprachausgabe und Storyboardbilder samt Release-Meldung ({@code #6046}, {@code #6047}).
 */
class PlaceholderMediaTest {

    @TempDir
    Path project;

    private PlaceholderMedia media() {
        AiProviderRegistry registry = new AiProviderRegistry(AiProjectPolicy.LOCAL_ONLY);
        registry.register(new LocalMockAiProvider("local-media",
                EnumSet.of(AiCapability.SPEECH_SYNTHESIS, AiCapability.IMAGE_GENERATION)));
        return new PlaceholderMedia(registry);
    }

    @Test
    void unreplacedPlaceholderVoiceIsAnErrorAndBlocksTheReleaseCheck() throws IOException {
        Path voice = project.resolve("audio/hallo.wav");
        Files.createDirectories(voice.getParent());
        media().generateVoice(voice, "Hallo Welt", "platzhalter", Instant.EPOCH);

        AssetMeta meta = AssetMeta.read(AssetMeta.sidecarOf(voice));
        assertEquals("VOICE", meta.settings().get(PlaceholderMedia.KIND_SETTING, ""));

        List<PlaceholderAudit.Finding> findings = PlaceholderAudit.scan(project);
        assertEquals(1, findings.size());
        assertEquals(PlaceholderAudit.Severity.ERROR, findings.get(0).severity());
        assertEquals(PlaceholderKind.VOICE, findings.get(0).kind());

        ExportPreFlightChecker.PreFlightReport report = new ExportPreFlightChecker().check(project);
        ExportPreFlightChecker.CheckItem item = report.checks().stream()
                .filter(c -> c.name().equals("KI-Platzhalter")).findFirst().orElseThrow();
        assertEquals(ExportPreFlightChecker.CheckStatus.FAIL, item.status());
        assertFalse(report.readyForRelease());
    }

    @Test
    void unreplacedStoryboardImageIsOnlyAWarning() throws IOException {
        Path image = project.resolve("storyboard/szene1.ppm");
        Files.createDirectories(image.getParent());
        media().generateStoryboardImage(image, "Wald bei Nacht", Instant.EPOCH);

        List<PlaceholderAudit.Finding> findings = PlaceholderAudit.scan(project);
        assertEquals(1, findings.size());
        assertEquals(PlaceholderAudit.Severity.WARNING, findings.get(0).severity());
        assertEquals(PlaceholderKind.STORYBOARD_IMAGE, findings.get(0).kind());

        ExportPreFlightChecker.PreFlightReport report = new ExportPreFlightChecker().check(project);
        ExportPreFlightChecker.CheckItem item = report.checks().stream()
                .filter(c -> c.name().equals("KI-Platzhalter")).findFirst().orElseThrow();
        assertEquals(ExportPreFlightChecker.CheckStatus.WARN, item.status());
    }

    @Test
    void replacedPlaceholderIsNoLongerReported() throws IOException {
        Path voice = project.resolve("audio/hallo.wav");
        Files.createDirectories(voice.getParent());
        media().generateVoice(voice, "Hallo Welt", "platzhalter", Instant.EPOCH);

        Files.write(voice, new byte[] {1, 2, 3});

        assertTrue(PlaceholderAudit.scan(project).isEmpty());
    }

    @Test
    void cleanProjectPassesThePlaceholderCheck() throws IOException {
        ExportPreFlightChecker.PreFlightReport report = new ExportPreFlightChecker().check(project);
        ExportPreFlightChecker.CheckItem item = report.checks().stream()
                .filter(c -> c.name().equals("KI-Platzhalter")).findFirst().orElseThrow();
        assertEquals(ExportPreFlightChecker.CheckStatus.PASS, item.status());
    }
}
