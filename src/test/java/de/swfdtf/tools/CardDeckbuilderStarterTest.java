package de.swfdtf.tools;

import de.swfdtf.gameplay.CardCombatEngine.Outcome;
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
 * Akzeptanztest für {@code CARD_DECKBUILDER} ({@code #3038}): 18 Starter-Karten, 3 Gegner-Begegnungen,
 * Pfad-Auswahlkarte, Kartenshop und Bosskampf; {@link TemplateBotRunner} spielt eine komplette Run-Schleife bis
 * Sieg oder Niederlage ohne {@link NullPointerException} oder hängenden Zug.
 */
@Timeout(120)
class CardDeckbuilderStarterTest {

    private static final int SEED_COUNT = 30;

    @Test
    void startdeckHat18Karten() {
        assertEquals(18, new CardDeckbuilderStarter().starterDeck().size());
    }

    @Test
    void kompletteRunSchleifeEndetMitSiegOderNiederlageOhneFehler() {
        CardDeckbuilderStarter starter = new CardDeckbuilderStarter();
        int wins = 0;
        for (long seed = 1; seed <= SEED_COUNT; seed++) {
            CardDeckbuilderStarter.RunResult result = starter.playRun(seed);

            assertTrue(result.outcome() == Outcome.WON || result.outcome() == Outcome.LOST,
                    "Seed " + seed + " endete ohne Sieg oder Niederlage: " + result.outcome());
            assertTrue(result.combatsWon() <= 4, "zu viele Kämpfe gewonnen: " + result.combatsWon());
            assertTrue(result.turns() <= 4 * CardDeckbuilderStarter.MAX_TURNS_PER_COMBAT,
                    "Zugobergrenze über alle Kämpfe überschritten");
            if (result.outcome() == Outcome.WON) {
                wins++;
                assertEquals(4, result.combatsWon(), "Sieg erfordert alle drei Begegnungen und den Boss");
            }
        }
        assertTrue(wins > 0, "mindestens ein Seed muss die Run-Schleife gewinnen");
    }

    @Test
    void generierteVorlageBestehtValidationGateUndEnthaeltMapShopUndBoss(@TempDir Path dir) throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("deckbuilder"), "Deckbuilder", "2D",
                ProjectTemplateGenerator.TemplateType.CARD_DECKBUILDER);

        TemplateValidationGate.GateResult result = new TemplateValidationGate().validate(root);
        assertTrue(result.passed(), () -> result.outcomes().toString());
        assertEquals(TemplateValidationGate.Stage.values().length, result.outcomes().size());

        VJavaLinter.LintReport lint = VJavaLinter.lint(root);
        assertEquals(0, lint.errorCount(), () -> lint.issues().toString());
        assertEquals(0, lint.warningCount(), () -> lint.issues().toString());

        VJavaAst.ProjectAst ast = ProjectScanner.scan(root);
        assertNotNull(ast.screens().get("deckbuilder_hud"));
        assertNotNull(ast.screens().get("deck_map_screen"));
        for (String label : List.of("start", "map_hub", "path_map", "card_shop", "buy_heavy_strike",
                "buy_guard", "leave_shop", "rest_route", "fight_aggressive", "fight_defensive",
                "fight_balanced", "boss_encounter", "boss_aggressive", "boss_defensive",
                "run_victory", "run_defeat")) {
            assertNotNull(ast.labels().get(label), label);
        }
    }

    @Test
    void templateBotRunnerSpieltKompletteRunSchleifeBisSiegOderNiederlageOhneFehler(@TempDir Path dir)
            throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("deckbuilder"), "Deckbuilder", "2D",
                ProjectTemplateGenerator.TemplateType.CARD_DECKBUILDER);

        // 1. Direkter Durchlauf über Pfad-Auswahlkarte und Kartenshop bis zum Laufende
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(root));
        runtime.start();
        int steps = 0;
        while (runtime.getStatus() != ScriptRuntime.Status.ENDED && steps < 200) {
            steps++;
            if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
                runtime.advance();
            } else if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                runtime.choose(0);
            } else {
                runtime.update(1.0 / 60.0);
            }
        }
        assertEquals(ScriptRuntime.Status.ENDED, runtime.getStatus());
        String directOutcome = String.valueOf(runtime.getStateStore().get("run_outcome"));
        assertTrue("WON".equals(directOutcome) || "LOST".equals(directOutcome),
                "Unerwarteter Ausgang: " + directOutcome);
        assertTrue(runtime.getStateStore().getBoolean("conservation_ok", false),
                "Kartenerhaltungssatz muss im gesamten Lauf gelten");
        int directTurns = number(runtime.getStateStore().get("total_turns"));
        assertTrue(directTurns > 0 && directTurns <= 4 * CardDeckbuilderStarter.MAX_TURNS_PER_COMBAT,
                "Zugzahl außerhalb der Grenzen: " + directTurns);
        if (runtime.getStateStore().getBoolean("shop_visited", false)) {
            assertEquals(19, number(runtime.getStateStore().get("deck_size")),
                    "Nach Shop-Kauf muss das Deck 19 Karten haben");
        }

        // 2. TemplateBotRunner über die Vorlage (deterministisch, ohne NPE oder hängenden Zug)
        TemplateManifest manifest = OfficialTemplateCatalog.manifestFor(
                ProjectTemplateGenerator.TemplateType.CARD_DECKBUILDER);
        TemplateBotRunner runner = new TemplateBotRunner();
        TemplateBotRunner.BotRun run = runner.run(root, manifest, 3023L, 1200);
        TemplateBotRunner.BotRun replay = runner.run(root, manifest, 3023L, 1200);

        assertTrue(run.errors().isEmpty(), () -> run.errors().toString());
        assertEquals(run.finalChecksum(), replay.finalChecksum(), "Bot-Lauf muss deterministisch sein");
        assertTrue(run.actionCounts().getOrDefault("CARDS", 0) > 0, "Kartenmodul muss aktiv sein");
        assertTrue(number(run.variables().get("runs_completed")) >= 1,
                "TemplateBotRunner muss mindestens eine komplette Run-Schleife abschließen");
        Object lastOutcome = run.variables().get("last_run_outcome");
        assertTrue("WON".equals(lastOutcome) || "LOST".equals(lastOutcome),
                "Letzter Lauf muss mit WON oder LOST enden, war: " + lastOutcome);
        int lastTurns = number(run.variables().get("last_run_turns"));
        assertTrue(lastTurns > 0 && lastTurns <= 4 * CardDeckbuilderStarter.MAX_TURNS_PER_COMBAT,
                "Zuganzahl außerhalb der Grenzen: " + lastTurns);
        assertTrue(number(run.variables().get("last_deck_size")) >= 18);
        assertEquals(Boolean.TRUE, run.variables().get("last_conservation_ok"));
    }

    private static int number(Object value) {
        return ((Number) Objects.requireNonNull(value)).intValue();
    }
}
