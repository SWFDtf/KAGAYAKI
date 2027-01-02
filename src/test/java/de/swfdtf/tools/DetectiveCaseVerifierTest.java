package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link DetectiveCaseVerifier} ({@code #3060}, {@code DETECTIVE_BOARD}):
 * statische Prüfung eines Detektiv-Projekts auf Sackgassen, unerreichbare Pflichtindizien
 * ({@value DetectiveCaseVerifier#CODE_UNREACHABLE_MANDATORY_CLUE}) und fehlende Tatmotive.
 */
class DetectiveCaseVerifierTest {

    @Test
    void generatedDetectiveBoardTemplateIsStaticallySolvable(@TempDir Path dir) throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("detective_ok"), "Detektiv", "2D",
                ProjectTemplateGenerator.TemplateType.DETECTIVE_BOARD);

        DetectiveCaseVerifier.VerificationReport report = DetectiveBoardStarter.verifyGeneratedCase(root);

        assertTrue(report.solvable(), () -> "Unerwartete Diagnosen: " + report.diagnostics());
        assertEquals(0, report.errorCount());
        assertTrue(report.diagnostics().isEmpty(), () -> report.diagnostics().toString());
        assertTrue(report.reachableNodes().contains("ending_conviction"));
    }

    @Test
    void reportsCaseDeadend004WhenMandatoryClueIsUnreachableInProjectScript(@TempDir Path dir) throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("detective_broken_clue"), "Detektiv", "2D",
                ProjectTemplateGenerator.TemplateType.DETECTIVE_BOARD);

        // Dialogpfad zum Hotspot Bibliothek (der Pflichtindiz clue2 liefert) aus dem Menü entfernen
        Path mainScript = root.resolve("main.vjava");
        String original = Files.readString(mainScript, StandardCharsets.UTF_8);
        String broken = original.replaceFirst("(?m)^ *\"Hotspot Bibliothek [^\n]*\n", "");
        assertFalse(original.equals(broken), "Test-Setup muss den Dialogpfad tatsächlich entfernen");
        Files.writeString(mainScript, broken, StandardCharsets.UTF_8);

        DetectiveCaseVerifier.VerificationReport report = DetectiveCaseVerifier.verify(root);

        assertFalse(report.solvable());
        assertTrue(report.hasCode(DetectiveCaseVerifier.CODE_UNREACHABLE_MANDATORY_CLUE),
                () -> "Erwartet CASE_DEADEND_004, erhalten: " + report.diagnostics());
        assertTrue(report.diagnostics().stream().anyMatch(d ->
                DetectiveCaseVerifier.CODE_UNREACHABLE_MANDATORY_CLUE.equals(d.code())
                        && "clue2".equals(d.subject())),
                () -> "Pflichtindiz clue2 muss mit CASE_DEADEND_004 gemeldet werden: " + report.diagnostics());
    }

    @Test
    void detectsDeadEndsMissingEndingsMissingMotivesAndOptionalCluesInCaseGraph() {
        DetectiveCaseVerifier.CaseGraph brokenGraph = new DetectiveCaseVerifier.CaseGraph(
                "start",
                Map.of(
                        "start", Set.of("dead_room"),
                        "dead_room", Set.of(),
                        "hidden_room", Set.of("ending_conviction"),
                        "ending_conviction", Set.of()),
                Set.of("ending_conviction"),
                List.of(
                        new DetectiveCaseVerifier.ClueSpec("key_evidence", true, Set.of("hidden_room")),
                        new DetectiveCaseVerifier.ClueSpec("flavor_note", false, Set.of("hidden_room"))),
                List.of(new DetectiveCaseVerifier.SuspectSpec("butler", true, "")));

        DetectiveCaseVerifier.VerificationReport report = DetectiveCaseVerifier.verify(brokenGraph);

        assertFalse(report.solvable());
        assertTrue(report.hasCode(DetectiveCaseVerifier.CODE_DEAD_END));
        assertTrue(report.hasCode(DetectiveCaseVerifier.CODE_NO_CONVICTION_ENDING));
        assertTrue(report.hasCode(DetectiveCaseVerifier.CODE_MISSING_MOTIVE));
        assertTrue(report.hasCode(DetectiveCaseVerifier.CODE_UNREACHABLE_MANDATORY_CLUE));
        assertTrue(report.hasCode(DetectiveCaseVerifier.CODE_UNREACHABLE_OPTIONAL_CLUE));
    }
}
