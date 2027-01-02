package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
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
 * Akzeptanztest für {@code COOP_LOCAL_ONLINE} ({@code #3036}): vollständige Koop-Vorlage für lokalen Splitscreen
 * und Loopback-Netzwerk-Session; zwei virtuelle Spieler-Clients lösen das Koop-Tor-Rätsel synchron innerhalb von
 * 600 Ticks.
 */
@Timeout(120)
class CoopGateStarterTest {

    @Test
    void zweiVirtuelleClientsLoesenDasTorSynchronInnerhalb600Ticks() {
        CoopGateStarter.Result result = new CoopGateStarter().run();

        assertEquals("IN_GAME", result.lobbyState(), "Lobby muss mit zwei bereiten Spielern starten");
        assertTrue(result.gateOpenTick() > 0, "Tor öffnet nie");
        assertTrue(result.gateOpenTick() <= CoopGateStarter.MAX_TICKS,
                "Tor öffnet erst bei Tick " + result.gateOpenTick());
        assertTrue(result.clientsAgree(), "beide Clients müssen denselben Zustand wie der Server sehen");
    }

    @Test
    void lokalerSplitscreenHatUeberlappungsfreieViewportsUndLoestTorInnerhalb600Ticks() {
        CoopGateStarter.Session session = new CoopGateStarter.Session(CoopGateStarter.Mode.LOCAL_SPLITSCREEN);
        session.advanceTicks(CoopGateStarter.MAX_TICKS);

        assertTrue(session.viewportsNonOverlapping(), "Splitscreen-Viewports dürfen nicht überlappen");
        assertTrue(session.snapshot().gateOpen(), "Koop-Tor muss im Splitscreen öffnen");
        assertTrue(session.gateOpenTick() > 0 && session.gateOpenTick() <= CoopGateStarter.MAX_TICKS,
                "Öffnungstick außerhalb 1..600: " + session.gateOpenTick());
        assertTrue(session.clientsAgree());
    }

    @Test
    void generierteVorlageBestehtValidationGateOhneFehlerOderWarnungen(@TempDir Path dir) throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("coop"), "Koop", "2D", ProjectTemplateGenerator.TemplateType.COOP_LOCAL_ONLINE);

        TemplateValidationGate.GateResult result = new TemplateValidationGate().validate(root);
        assertTrue(result.passed(), () -> result.outcomes().toString());
        assertEquals(TemplateValidationGate.Stage.values().length, result.outcomes().size());

        VJavaLinter.LintReport lint = VJavaLinter.lint(root);
        assertEquals(0, lint.errorCount(), () -> lint.issues().toString());
        assertEquals(0, lint.warningCount(), () -> lint.issues().toString());

        VJavaAst.ProjectAst ast = ProjectScanner.scan(root);
        assertNotNull(ast.screens().get("coop_hud"));
        for (String image : List.of("bg_coop_chamber", "player_1", "player_2",
                "plate_left", "plate_right", "gate_door")) {
            assertNotNull(ast.images().get(image), image);
        }
        for (String label : List.of("start", "mode_select", "play_splitscreen", "play_loopback",
                "puzzle_step", "step_fast", "step_fine", "gate_opened")) {
            assertNotNull(ast.labels().get(label), label);
        }
    }

    @Test
    void generiertesKoopRaetselWirdImLoopbackUndSplitscreenSynchronInnerhalb600TicksGeloest(@TempDir Path dir)
            throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("coop"), "Koop", "2D", ProjectTemplateGenerator.TemplateType.COOP_LOCAL_ONLINE);
        VJavaAst.ProjectAst ast = ProjectScanner.scan(root);

        // 1. Loopback-Netzwerk-Session mit zwei virtuellen Clients im generierten Skript
        ScriptRuntime loopback = runCoopScript(ast, 1);
        assertEquals(ScriptRuntime.Status.ENDED, loopback.getStatus());
        assertEquals("LOOPBACK_ONLINE", loopback.getStateStore().get("coop_mode"));
        assertEquals("IN_GAME", loopback.getStateStore().get("lobby_state"));
        assertTrue(loopback.getStateStore().getBoolean("gate_open", false));
        assertTrue(loopback.getStateStore().getBoolean("clients_agree", false));
        assertTrue(loopback.getStateStore().getBoolean("plate_left_active", false));
        assertTrue(loopback.getStateStore().getBoolean("plate_right_active", false));
        int loopbackTicks = number(loopback.getStateStore().get("coop_ticks"));
        assertTrue(loopbackTicks > 0 && loopbackTicks <= CoopGateStarter.MAX_TICKS,
                "Loopback-Tor öffnete erst bei Tick " + loopbackTicks);

        // 2. Lokaler Splitscreen im generierten Skript
        ScriptRuntime split = runCoopScript(ast, 0);
        assertEquals(ScriptRuntime.Status.ENDED, split.getStatus());
        assertEquals("LOCAL_SPLITSCREEN", split.getStateStore().get("coop_mode"));
        assertTrue(split.getStateStore().getBoolean("gate_open", false));
        assertTrue(split.getStateStore().getBoolean("split_non_overlapping", false));
        int splitTicks = number(split.getStateStore().get("coop_ticks"));
        assertTrue(splitTicks > 0 && splitTicks <= CoopGateStarter.MAX_TICKS,
                "Splitscreen-Tor öffnete erst bei Tick " + splitTicks);

        // 3. TemplateBotRunner deterministisch über die Vorlage
        TemplateManifest manifest = OfficialTemplateCatalog.manifestFor(
                ProjectTemplateGenerator.TemplateType.COOP_LOCAL_ONLINE);
        TemplateBotRunner runner = new TemplateBotRunner();
        TemplateBotRunner.BotRun run = runner.run(root, manifest, 3023L, 1200);
        TemplateBotRunner.BotRun replay = runner.run(root, manifest, 3023L, 1200);

        assertTrue(run.errors().isEmpty(), () -> run.errors().toString());
        assertEquals(run.finalChecksum(), replay.finalChecksum(), "Bot-Lauf muss deterministisch sein");
        assertTrue(number(run.variables().get("puzzles_solved")) >= 1, "Bot muss das Tor-Rätsel lösen");
        int botGateTick = number(run.variables().get("last_gate_open_tick"));
        assertTrue(botGateTick > 0 && botGateTick <= CoopGateStarter.MAX_TICKS,
                "Bot öffnete Tor erst bei Tick " + botGateTick);
        assertEquals(Boolean.TRUE, run.variables().get("last_clients_agree"));
    }

    private static ScriptRuntime runCoopScript(VJavaAst.ProjectAst ast, int modeChoice) {
        ScriptRuntime runtime = new ScriptRuntime(ast);
        runtime.start();
        int steps = 0;
        while (runtime.getStatus() != ScriptRuntime.Status.ENDED && steps < 100) {
            steps++;
            if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
                runtime.advance();
            } else if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                runtime.choose("mode_select".equals(runtime.getCurrentLabel()) ? modeChoice : 0);
            } else {
                runtime.update(1.0 / 60.0);
            }
        }
        return runtime;
    }

    private static int number(Object value) {
        return ((Number) Objects.requireNonNull(value)).intValue();
    }
}
