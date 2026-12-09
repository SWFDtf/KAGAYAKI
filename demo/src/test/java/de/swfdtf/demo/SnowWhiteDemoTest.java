package de.swfdtf.demo;

import de.swfdtf.demo.model.CharacterStatus;
import de.swfdtf.demo.model.StoryCheckpointSummary;
import de.swfdtf.demo.service.SnowWhiteConsoleNarrator;
import de.swfdtf.demo.service.SnowWhiteEngineService;
import de.swfdtf.demo.story.SnowWhiteStoryRunner;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.tools.StandaloneBuilder;
import de.swfdtf.tools.TranslationCoverageAuditor;
import de.swfdtf.tools.VJavaLinter;
import de.swfdtf.tools.VpakArchiver;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenAstBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-End-Verifikation des Schneewittchen-vJava-Demo-Projekts.
 */
class SnowWhiteDemoTest {

    private static Path resolveProjectDir() {
        Path direct = Path.of("project");
        return Files.isDirectory(direct) ? direct : Path.of("demo", "project");
    }

    @Test
    void projectPassesVJavaLinterCleanly(@TempDir Path tempDir) throws Exception {
        SnowWhiteEngineService service = new SnowWhiteEngineService(resolveProjectDir());
        service.ensureAssets();

        VJavaLinter.LintReport report = service.runLint();
        assertTrue(report.isClean(), "VJavaLinter fand Probleme: " + report.issues());

        StandaloneBuilder.BuildResult export = service.exportStandalone(tempDir.resolve("dist"));
        assertTrue(Files.isRegularFile(export.vpakFile()));
        try (VpakArchiver.VpakArchive archive = VpakArchiver.open(export.vpakFile())) {
            assertTrue(archive.contains("project.vjava.json"));
            assertTrue(archive.contains("main.vjava"));
            assertTrue(archive.contains("kapitel/01_vorgeschichte_und_spiegel.vjava"));
            assertTrue(archive.contains("kapitel/02_flucht_und_zwerge.vjava"));
            assertTrue(archive.contains("kapitel/03_drei_mordversuche.vjava"));
            assertTrue(archive.contains("kapitel/04_glassarg_und_hochzeit.vjava"));
            assertTrue(archive.contains("ui/screens.vjava"));
            assertTrue(archive.contains("tl/english/translations.vjava"));
        }
    }

    @Test
    void fullSnowWhiteStoryExecutesAllSevenChaptersAndStates(@TempDir Path tempDir) throws Exception {
        SnowWhiteEngineService service = new SnowWhiteEngineService(resolveProjectDir());
        SnowWhiteStoryRunner runner = new SnowWhiteStoryRunner(service, new SnowWhiteConsoleNarrator());

        List<StoryCheckpointSummary> timeline = runner.runAutoDemo(tempDir.resolve("saves"));
        assertFalse(timeline.isEmpty());

        Set<Integer> chapters = timeline.stream()
                .map(StoryCheckpointSummary::kapitelNummer)
                .collect(Collectors.toSet());
        assertEquals(Set.of(1, 2, 3, 4, 5, 6, 7), chapters, "Alle 7 Kapitel müssen durchlaufen werden");

        Set<CharacterStatus> states = timeline.stream()
                .map(StoryCheckpointSummary::schneewittchenState)
                .collect(Collectors.toSet());
        assertTrue(states.contains(CharacterStatus.LEBENDIG));
        assertTrue(states.contains(CharacterStatus.SCHLAFEND));
        assertTrue(states.contains(CharacterStatus.OHNMAECHTIG));
        assertTrue(states.contains(CharacterStatus.VERGIFTET));
        assertTrue(states.contains(CharacterStatus.ERLOEST));

        StoryCheckpointSummary last = timeline.get(timeline.size() - 1);
        assertEquals(7, last.kapitelNummer());
        assertEquals(CharacterStatus.ERLOEST, last.schneewittchenState());
    }

    @Test
    void verifiesHudScreenLocalizationAndRollbackBarrier(@TempDir Path tempDir) throws Exception {
        SnowWhiteEngineService service = new SnowWhiteEngineService(resolveProjectDir());
        try (SnowWhiteEngineService.SessionContext ctx = service.createHeadlessSession(tempDir.resolve("saves"))) {
            ScriptSession session = ctx.session();
            session.start();

            Screen hud = service.buildHudScreen(session);
            assertNotNull(hud);
            assertEquals("maerchen_hud", hud.getName());

            // Englische Übersetzung für den Prolog prüfen
            session.getLocalizationManager().setLanguage("english");
            String translated = session.getLocalizationManager().translateDialogue(
                    "prolog_01",
                    "Ach, hätte ich doch ein Kind, so weiß wie Schnee, so rot wie Blut und so schwarz wie Ebenholz!"
            );
            assertTrue(translated.contains("as white as snow"));
            session.getLocalizationManager().setLanguage("deutsch");

            long firstCheckpointId = session.getStateStore().getCheckpoints().get(0).id();
            boolean sawRollbackBarrierInChapter7 = false;

            // Schnell bis ans Ende vorrücken und block_rollback verifizieren
            int guard = 0;
            while (session.getRuntime().getStatus() != ScriptRuntime.Status.ENDED && guard++ < 400) {
                if ("kapitel_7_hochzeit_und_ende".equals(session.getRuntime().getCurrentLabel())
                        && session.getStateStore().isRollbackBlocked()) {
                    assertFalse(session.rollback(), "Rollback direkt an der block_rollback-Barriere muss scheitern");
                    sawRollbackBarrierInChapter7 = true;
                }
                switch (session.getRuntime().getStatus()) {
                    case WAITING_DIALOGUE, PAUSING -> session.advance();
                    case WAITING_MENU -> session.choose(1);
                    case WAITING_INPUT -> session.submitInput("");
                    default -> session.update(1.0 / 60.0);
                }
            }

            assertEquals(ScriptRuntime.Status.ENDED, session.getRuntime().getStatus());
            assertTrue(sawRollbackBarrierInChapter7, "block_rollback-Barriere in Kapitel 7 muss gegriffen haben");
            assertFalse(session.getStateStore().jumpToCheckpoint(firstCheckpointId),
                    "Sprung über die block_rollback-Barriere zurück nach Kapitel 1 muss blockiert sein");
            assertEquals("BESTRAFT", session.getStateStore().getString("stiefmutter_status", ""));
            assertTrue(session.getEndingsManager().isUnlocked("ending_hochzeit"));
            assertEquals(5, session.getAchievementManager().getUnlockedCount());
            assertEquals(5, session.getGalleryManager().getUnlockedCount());
        }
    }

    @Test
    void tutorialShowcasesCoreDslCommandsWithoutNewImageFiles(@TempDir Path tempDir) throws Exception {
        Path projectDir = resolveProjectDir();
        SnowWhiteEngineService service = new SnowWhiteEngineService(projectDir);
        service.ensureAssets();

        // Exakt die 33 angestammten PNG-Dateien (6 Hintergründe + 27 Figuren/Layer/Items), keine neuen Bilddateien!
        try (Stream<Path> images = Files.walk(projectDir.resolve("assets/images"))) {
            long pngCount = images.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".png"))
                    .count();
            assertEquals(33L, pngCount, "Es dürfen keine neuen Bilddateien angelegt worden sein");
        }

        VJavaAst.ProjectAst ast = ProjectScanner.scan(projectDir);
        assertFalse(ast.configValues().isEmpty(), "config:-Block muss als Tutorial vorhanden sein");
        assertFalse(ast.includes().isEmpty(), "include-Direktiven müssen als Tutorial vorhanden sein");
        assertTrue(ast.screens().containsKey("befehls_spickzettel"), "Befehls-Spickzettel-Screen muss existieren");

        // 100 % englische Übersetzungsabdeckung inkl. aller neuen Tutorial-Hinweise
        TranslationCoverageAuditor.LanguageCoverage en = new TranslationCoverageAuditor()
                .audit(ast)
                .findLanguage("english")
                .orElseThrow();
        assertEquals(100.0, en.coveragePercent(), 0.01, "Unübersetzt: " + en.untranslatedTexts());

        // Prüfe, dass alle zentralen AST-Statement-Klassen als Beispiel im Tutorial vertreten sind
        Set<Class<?>> statementTypes = new HashSet<>();
        for (VJavaAst.LabelNode label : ast.labels().values()) {
            collectStatementClasses(label.statements(), statementTypes);
        }
        for (Class<?> expected : List.of(
                VJavaAst.SayStatement.class,
                VJavaAst.NvlStatement.class,
                VJavaAst.WindowStatement.class,
                VJavaAst.SceneStatement.class,
                VJavaAst.ShowStatement.class,
                VJavaAst.HideStatement.class,
                VJavaAst.WithStatement.class,
                VJavaAst.PauseStatement.class,
                VJavaAst.PreloadStatement.class,
                VJavaAst.PlayStatement.class,
                VJavaAst.QueueStatement.class,
                VJavaAst.StopStatement.class,
                VJavaAst.VoiceStatement.class,
                VJavaAst.InputStatement.class,
                VJavaAst.MenuStatement.class,
                VJavaAst.IfStatement.class,
                VJavaAst.MatchStatement.class,
                VJavaAst.RepeatStatement.class,
                VJavaAst.WhileStatement.class,
                VJavaAst.RandomStatement.class,
                VJavaAst.SetBlockStatement.class,
                VJavaAst.LocalVarStatement.class,
                VJavaAst.ParallelStatement.class,
                VJavaAst.CallStatement.class,
                VJavaAst.ReturnStatement.class,
                VJavaAst.JumpStatement.class,
                VJavaAst.BlockRollbackStatement.class,
                VJavaAst.MoveStatement.class,
                VJavaAst.MovePathStatement.class,
                VJavaAst.RotateStatement.class,
                VJavaAst.ScaleStatement.class,
                VJavaAst.WasdInitStatement.class,
                VJavaAst.WasdStopStatement.class,
                VJavaAst.PhysicsInitStatement.class,
                VJavaAst.PhysicsStopStatement.class,
                VJavaAst.OnCollideStatement.class,
                VJavaAst.PatrolStatement.class,
                VJavaAst.FollowStatement.class,
                VJavaAst.SpawnStatement.class,
                VJavaAst.DespawnStatement.class,
                VJavaAst.AttachStatement.class,
                VJavaAst.Scene3DStatement.class,
                VJavaAst.Camera3DStatement.class,
                VJavaAst.Fog3DStatement.class,
                VJavaAst.Material3DStatement.class
        )) {
            assertTrue(statementTypes.contains(expected),
                    "Tutorial-Demo fehlt ein Praxisbeispiel für: " + expected.getSimpleName());
        }

        try (SnowWhiteEngineService.SessionContext ctx = service.createHeadlessSession(tempDir.resolve("saves"))) {
            Screen cheatSheet = ScreenAstBuilder.build(
                    ast.screens().get("befehls_spickzettel"),
                    ctx.session().getRuntime(),
                    action -> { }
            );
            assertNotNull(cheatSheet);
            assertTrue(cheatSheet.isModal());
        }
    }

    private static void collectStatementClasses(List<VJavaAst.Statement> statements, Set<Class<?>> out) {
        if (statements == null) {
            return;
        }
        for (VJavaAst.Statement stmt : statements) {
            out.add(stmt.getClass());
            if (stmt instanceof VJavaAst.IfStatement ifs) {
                ifs.branches().forEach(b -> collectStatementClasses(b.body(), out));
            } else if (stmt instanceof VJavaAst.MenuStatement menu) {
                menu.choices().forEach(c -> collectStatementClasses(c.body(), out));
            } else if (stmt instanceof VJavaAst.MatchStatement match) {
                match.cases().forEach(c -> collectStatementClasses(c.body(), out));
                collectStatementClasses(match.defaultBody(), out);
            } else if (stmt instanceof VJavaAst.ParallelStatement par) {
                collectStatementClasses(par.statements(), out);
            } else if (stmt instanceof VJavaAst.RepeatStatement rep) {
                collectStatementClasses(rep.body(), out);
            } else if (stmt instanceof VJavaAst.WhileStatement wh) {
                collectStatementClasses(wh.body(), out);
            } else if (stmt instanceof VJavaAst.RandomStatement rnd) {
                rnd.branches().forEach(b -> collectStatementClasses(b.body(), out));
            }
        }
    }
}
