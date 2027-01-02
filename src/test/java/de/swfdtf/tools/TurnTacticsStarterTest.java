package de.swfdtf.tools;

import de.swfdtf.gameplay.TacticalGridSolver;
import de.swfdtf.gameplay.TacticalLineOfSight;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.BitSet;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code TURN_TACTICS} ({@code #3030}): vollständige Starter-Vorlage auf einem 12×12-Schlachtfeld
 * mit 3 Heldenklassen, Terrain-Höhenstufen, Aktionspunkten und gegnerischer KI-Runde; ein automatisierter Bot
 * gewinnt die Tutorial-Schlacht in unter 12 Runden ohne Deadlock in der Zugreihenfolge.
 */
@Timeout(120)
class TurnTacticsStarterTest {

    @Test
    void spielfeldUndHeldenklassenSindWieSpezifiziert() {
        assertEquals(12, TurnTacticsStarter.SIZE);
        assertEquals(3, TurnTacticsStarter.HeroClass.values().length);
        assertEquals(0, TurnTacticsStarter.height(0));
        assertEquals(1, TurnTacticsStarter.height(4));
        assertEquals(2, TurnTacticsStarter.height(TurnTacticsStarter.SIZE - 1));

        TacticalGridSolver solver = TurnTacticsStarter.createGridSolver();
        TacticalGridSolver.Path path = solver.findPath(
                new TacticalGridSolver.Cell(0, 2), new TacticalGridSolver.Cell(11, 2));
        assertNotNull(path, "Pfad über das 12x12-Schlachtfeld muss existieren");
        assertTrue(path.cost() > 0);
    }

    @Test
    void botGewinntTutorialSchlachtInUnter12RundenOhneDeadlock() {
        TurnTacticsStarter.Battle battle = new TurnTacticsStarter().playTutorial();

        assertFalse(battle.deadlock(), "Runde ohne verbrauchte Aktionspunkte (Verklemmung)");
        assertEquals(TurnTacticsStarter.Side.HERO, battle.winner(), "Helden müssen gewinnen");
        assertTrue(battle.rounds() < 12, "Sieg erst nach " + battle.rounds() + " Runden");
        assertTrue(battle.heroesAlive() > 0, "kein Held überlebt");
        assertEquals(0, battle.enemiesAlive(), "Gegner überleben");
    }

    @Test
    void sitzungIntegriertMoveUndoDeckungUndUtilityAi() {
        TurnTacticsStarter.Session session = new TurnTacticsStarter.Session();
        BitSet zocBefore = session.solver().zoneOfControlMask();
        assertEquals(0, session.unitX("KNIGHT"));
        assertEquals(2, session.unitY("KNIGHT"));
        assertEquals(TurnTacticsStarter.AP_PER_TURN, session.activeHeroAp());

        // Reine Bewegung und Undo stellen Position, AP und Kontrollzonen bitgenau wieder her (#3055)
        assertTrue(session.moveHero("KNIGHT", 2, 2));
        assertEquals(2, session.unitX("KNIGHT"));
        assertEquals(1, session.activeHeroAp());
        assertTrue(session.undoLastHeroMove());
        assertEquals(0, session.unitX("KNIGHT"));
        assertEquals(2, session.unitY("KNIGHT"));
        assertEquals(TurnTacticsStarter.AP_PER_TURN, session.activeHeroAp());
        assertEquals(zocBefore, session.solver().zoneOfControlMask());

        // Deckung und Sichtlinie der Vorlage sind initialisiert (#3056)
        assertEquals(TacticalLineOfSight.CoverType.HALF, session.lineOfSight().coverAt(5, 3));
        assertEquals(TacticalLineOfSight.CoverType.HALF, session.lineOfSight().coverAt(6, 7));
        assertNotNull(session.utilityAi());
    }

    @Test
    void generierteVorlageBestehtValidationGateOhneFehlerOderWarnungen(@TempDir Path dir) throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("turn_tactics"), "Taktik", "2D", ProjectTemplateGenerator.TemplateType.TURN_TACTICS);

        TemplateValidationGate.GateResult result = new TemplateValidationGate().validate(root);
        assertTrue(result.passed(), () -> result.outcomes().toString());
        assertEquals(TemplateValidationGate.Stage.values().length, result.outcomes().size());

        VJavaLinter.LintReport lint = VJavaLinter.lint(root);
        assertEquals(0, lint.errorCount(), () -> lint.issues().toString());
        assertEquals(0, lint.warningCount(), () -> lint.issues().toString());

        VJavaAst.ProjectAst ast = ProjectScanner.scan(root);
        assertNotNull(ast.screens().get("tactics_hud"));
        for (String label : List.of("start", "battle_turn", "round_balanced", "round_knight",
                "round_ranged", "battle_victory", "battle_defeat")) {
            assertNotNull(ast.labels().get(label), label);
        }
    }

    @Test
    void automatisierterBotGewinntGenerierteTutorialSchlachtInUnter12RundenOhneDeadlock(@TempDir Path dir)
            throws IOException {
        Path root = ProjectTemplateGenerator.generate(
                dir.resolve("turn_tactics"), "Taktik", "2D", ProjectTemplateGenerator.TemplateType.TURN_TACTICS);

        // 1. Direkter Bot-Durchlauf auf dem generierten .vjava-Skript
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(root));
        runtime.start();
        int steps = 0;
        while (runtime.getStatus() != ScriptRuntime.Status.ENDED && steps < 200) {
            steps++;
            if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
                runtime.advance();
            } else if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                runtime.choose(steps % 3);
            } else {
                runtime.update(1.0 / 60.0);
            }
        }
        assertEquals(ScriptRuntime.Status.ENDED, runtime.getStatus());
        assertEquals("HERO", runtime.getStateStore().get("battle_winner"));
        assertFalse(runtime.getStateStore().getBoolean("battle_deadlock", true));
        int rounds = number(runtime.getStateStore().get("tactics_round"));
        assertTrue(rounds >= 1 && rounds < 12, "Sieg muss in unter 12 Runden erfolgen, war: " + rounds);
        assertEquals(0, number(runtime.getStateStore().get("enemies_alive")));
        assertTrue(number(runtime.getStateStore().get("heroes_alive")) > 0);

        // 2. TemplateBotRunner über die Vorlage
        TemplateManifest manifest = OfficialTemplateCatalog.manifestFor(
                ProjectTemplateGenerator.TemplateType.TURN_TACTICS);
        TemplateBotRunner.BotRun botRun = new TemplateBotRunner().run(root, manifest, 3023L, 1200);
        assertTrue(botRun.errors().isEmpty(), () -> botRun.errors().toString());
        assertTrue(number(botRun.variables().get("battles_won")) >= 1, "Bot muss mindestens eine Schlacht gewinnen");
        int lastRounds = number(botRun.variables().get("last_victory_rounds"));
        assertTrue(lastRounds >= 1 && lastRounds < 12, "Bot-Sieg dauerte " + lastRounds + " Runden");
    }

    private static int number(Object value) {
        return ((Number) Objects.requireNonNull(value)).intValue();
    }
}
