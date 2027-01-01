package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code DETECTIVE_BOARD} ({@code #3032}): generierte Vorlage mit Tatort-Hotspots, 10 sammelbaren
 * Beweisstücken, Verhörszenen und interaktiver Pinnwand; der {@link TemplateBotRunner} löst den Fall durch korrekte
 * Beweis-Verknüpfung bis zum Überführungs-Ending.
 */
@Timeout(120)
class DetectiveBoardStarterTest {

    @Test
    void falldeklariertZehnBeweisstuecke() {
        assertEquals(10, new DetectiveBoardStarter().evidenceIds().size());
        assertEquals(10, DetectiveBoardStarter.EVIDENCE_COUNT);
    }

    @Test
    void botLoestDenFallDurchKorrekteVerknuepfungBisZumUeberfuehrungsEnding() {
        DetectiveBoardStarter.Result result = new DetectiveBoardStarter().solve();

        assertTrue(result.solved(), "Täter muss überführt werden");
        assertEquals(DetectiveBoardStarter.CULPRIT, result.accused());
        assertEquals(DetectiveBoardStarter.ENDING_CONVICTION, result.ending());
        assertTrue(result.labels().contains("refuted_" + DetectiveBoardStarter.CULPRIT),
                "Widerlegungs-Label des Täters fehlt");
    }

    @Test
    void nurEchteWiderspruecheWerdenGeprueftUndGlaubwuerdigkeitBleibtErhalten() {
        DetectiveBoardStarter.Result result = new DetectiveBoardStarter().solve();

        assertEquals(1, result.presented(), "nur das Beweisstück gegen das Alibi darf geprüft werden");
        assertEquals(100, result.credibility(), "ohne Fehlprüfung darf keine Glaubwürdigkeit verloren gehen");
        assertEquals(1, result.labels().size());
    }

    @Test
    void generierteVorlageBestehtValidationGateUndEnthaeltHotspotsVerhoereUndPinnwand(@TempDir Path dir)
            throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("detective"), "Detektiv", "2D", ProjectTemplateGenerator.TemplateType.DETECTIVE_BOARD);

        TemplateValidationGate.GateResult result = new TemplateValidationGate().validate(root);
        assertTrue(result.passed(), () -> result.outcomes().toString());
        assertEquals(TemplateValidationGate.Stage.values().length, result.outcomes().size());

        VJavaLinter.LintReport lint = VJavaLinter.lint(root);
        assertEquals(0, lint.errorCount(), () -> lint.issues().toString());
        assertEquals(0, lint.warningCount(), () -> lint.issues().toString());

        VJavaAst.ProjectAst ast = ProjectScanner.scan(root);
        assertNotNull(ast.screens().get("detective_hud"));
        assertNotNull(ast.screens().get("detective_board"));
        VJavaAst.ScreenDef hotspots = ast.screens().get("crime_scene_hotspots");
        assertNotNull(hotspots);
        long hotspotCount = hotspots.items().stream()
                .flatMap(item -> item.children().stream())
                .filter(child -> "hotspot".equalsIgnoreCase(child.keyword()))
                .count();
        assertEquals(3, hotspotCount, "Tatort-Screen muss 3 klickbare Hotspots enthalten");

        for (String label : List.of("start", "investigation_hub", "hotspot_library", "hotspot_garden",
                "hotspot_kitchen", "interrogate_gardener", "interrogate_butler", "interrogate_cook",
                "evidence_board", "link_butler", "refuted_butler", "ending_conviction")) {
            assertNotNull(ast.labels().get(label), label);
        }
    }

    @Test
    void templateBotRunnerLoestGeneriertenFallBisZumUeberfuehrungsEnding(@TempDir Path dir) throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("detective"), "Detektiv", "2D", ProjectTemplateGenerator.TemplateType.DETECTIVE_BOARD);
        TemplateManifest manifest = OfficialTemplateCatalog.manifestFor(
                ProjectTemplateGenerator.TemplateType.DETECTIVE_BOARD);

        TemplateBotRunner runner = new TemplateBotRunner();
        TemplateBotRunner.BotRun run = runner.run(root, manifest, 3023L, 1200);
        TemplateBotRunner.BotRun replay = runner.run(root, manifest, 3023L, 1200);

        assertTrue(run.errors().isEmpty(), () -> run.errors().toString());
        assertEquals(run.finalChecksum(), replay.finalChecksum(), "Bot-Lauf muss deterministisch sein");
        assertTrue(run.scriptRestarts() >= 1, "Bot muss den Fall vollständig durchspielen");
        assertTrue(((Number) Objects.requireNonNull(run.variables().get("convictions_count"))).intValue() >= 1,
                "Überführungs-Ending muss erreicht werden");
        assertEquals(DetectiveBoardStarter.ENDING_CONVICTION, run.variables().get("last_ending"));
        assertEquals(DetectiveBoardStarter.CULPRIT, run.variables().get("last_accused"));
        assertEquals(Boolean.TRUE, run.variables().get("last_evidence_linked"));
        assertEquals("refuted_" + DetectiveBoardStarter.CULPRIT, run.variables().get("last_refuted_label"));
        assertEquals(DetectiveBoardStarter.EVIDENCE_COUNT,
                ((Number) Objects.requireNonNull(run.variables().get("last_clues_collected"))).intValue());
    }
}
