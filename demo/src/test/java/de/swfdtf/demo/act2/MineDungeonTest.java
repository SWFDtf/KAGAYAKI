package de.swfdtf.demo.act2;

import de.swfdtf.demo.act2.MineDungeonLevel.Ability;
import de.swfdtf.demo.features.SnowWhiteActTwoBootstrap;
import de.swfdtf.demo.qa.SnowWhitePlaythroughSuite;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.tools.AutomatedPlaythroughRunner.ChoiceStrategy;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #3042}: Alle 3 Ebenen des Zwergenmine-Dungeons bestehen {@code lintDemo} (Linter ohne Fehler
 * und Warnungen) und sind per {@link SnowWhitePlaythroughSuite} komplett durchspielbar; das Gittermodell beweist
 * zusätzlich die Begehbarkeit samt Lore-Schienen, Kristalllicht-Rätseln und kooperativen Zwergen-Fähigkeiten.
 */
class MineDungeonTest {

    private static Path actTwoDir() {
        return SnowWhiteActTwoBootstrap.locateActTwoProject(Path.of(""));
    }

    @Test
    void dungeonHasThreeLevelsWithRailsPuzzlesAndDwarves() {
        List<MineDungeonLevel> levels = MineDungeon.levels();
        assertEquals(3, levels.size());
        for (int i = 0; i < 3; i++) {
            MineDungeonLevel level = levels.get(i);
            assertEquals(i + 1, level.number());
            assertEquals(1, level.count('S'), "Start in " + level.id());
            assertEquals(1, level.count('E'), "Ausgang in " + level.id());
            assertTrue(level.count('=') > 0, "Lore-Schienen in " + level.id());
            assertEquals(1, level.count('K'), "Kristallaltar in " + level.id());
            assertTrue(level.puzzle().rotatableMirrorCount() >= 2, "Rätselspiegel in " + level.id());
            assertTrue(level.puzzle().solutionCount() >= 1, "Rätsel lösbar in " + level.id());
        }
    }

    @Test
    void everyLevelIsWalkableFromStartToExit() {
        for (MineDungeonLevel level : MineDungeon.levels()) {
            Optional<MineDungeon.Walkthrough> walk = MineDungeon.solve(level);
            assertTrue(walk.isPresent(), "Ebene nicht begehbar: " + level.id());
            assertTrue(walk.get().steps() > 0);
            List<String> events = walk.get().events();
            assertTrue(events.contains("CRYSTAL"), level.id() + " " + events);
            assertEquals("EXIT", events.get(events.size() - 1));
        }
        List<String> level2 = MineDungeon.solve(MineDungeon.levels().get(1)).orElseThrow().events();
        assertTrue(level2.containsAll(List.of("RECRUIT:PICKAXE", "RECRUIT:WINCH", "GATE", "BRIDGE")),
                level2.toString());
        List<String> level3 = MineDungeon.solve(MineDungeon.levels().get(2)).orElseThrow().events();
        assertTrue(level3.containsAll(List.of("RECRUIT:PICKAXE", "RECRUIT:LANTERN", "RECRUIT:WINCH", "GATE",
                "BRIDGE", "CRYSTAL")), level3.toString());
    }

    @Test
    void cooperativeGateAndBridgeAreReallyRequired() {
        MineDungeonLevel level2 = MineDungeon.levels().get(1);
        assertEquals(Set.of(Ability.PICKAXE, Ability.WINCH), level2.gateAbilities());
        // Ohne Winden-Zwerg ist weder das Tor noch die Lore-Brücke nutzbar.
        assertTrue(MineDungeon.solve(withRows(level2, replace(level2, 'c', '.'))).isEmpty());
        // Ohne Spitzhacken-Zwerg bleibt das Geröll-Tor zu.
        assertTrue(MineDungeon.solve(withRows(level2, replace(level2, 'a', '.'))).isEmpty());
        // Ohne Laternen-Zwerg lässt sich der Kristallaltar nicht entzünden, der Ausgang bleibt zu.
        assertTrue(MineDungeon.solve(withRows(level2, replace(level2, 'b', '.'))).isEmpty());
        // Ohne Lore-Station bleibt der Abgrund vor dem Altar unüberwindbar.
        assertTrue(MineDungeon.solve(withRows(level2, replace(level2, 'L', '.'))).isEmpty());
        MineDungeonLevel level3 = MineDungeon.levels().get(2);
        assertEquals(Set.of(Ability.values()), level3.gateAbilities());
        assertTrue(MineDungeon.solve(withRows(level3, replace(level3, 'b', '.'))).isEmpty());
    }

    @Test
    void crystalPuzzlesAreSolvableOnlyByTheRightMirrorSettings() {
        for (MineDungeonLevel level : MineDungeon.levels()) {
            CrystalLightPuzzle puzzle = level.puzzle();
            boolean[] solution = puzzle.solve().orElseThrow();
            assertTrue(puzzle.isLit(solution));
            boolean[] wrong = solution.clone();
            wrong[0] = !wrong[0];
            // Eine falsch gedrehte Spiegelstellung darf den Empfänger nicht beleuchten, wenn die Lösung eindeutig ist.
            if (puzzle.solutionCount() == 1) {
                assertFalse(puzzle.isLit(wrong));
            }
        }
        CrystalLightPuzzle unsolvable = CrystalLightPuzzle.parse(List.of(">.#.R"));
        assertTrue(unsolvable.solve().isEmpty());
        assertEquals(0, unsolvable.solutionCount());
    }

    @Test
    void allThreeLevelsPassLintDemo() {
        VJavaLinter.LintReport report = VJavaLinter.lint(actTwoDir());
        assertFalse(report.hasErrors(), report.issues().toString());
        assertTrue(report.isClean(), "Akt 2 muss 0 Fehler und 0 Warnungen haben: " + report.issues());
        VJavaAst.ProjectAst project = ProjectScanner.scan(actTwoDir());
        for (MineDungeonLevel level : MineDungeon.levels()) {
            assertTrue(project.labels().containsKey(level.label()), "Label fehlt: " + level.label());
        }
    }

    @Test
    void allThreeLevelsAreCompletelyPlayableWithEveryStrategy() {
        SnowWhitePlaythroughSuite.CombinedPlaythroughReport report =
                new SnowWhitePlaythroughSuite().runAllStrategies(actTwoDir());
        assertTrue(report.allEndedCleanly(), report.reports().toString());
        for (ChoiceStrategy strategy : ChoiceStrategy.values()) {
            Set<String> visited = report.reportFor(strategy).orElseThrow().visitedLabels();
            for (MineDungeonLevel level : MineDungeon.levels()) {
                assertTrue(visited.contains(level.label()), strategy + " erreicht " + level.label() + ": " + visited);
            }
        }
        // Zustand am Ende: alle drei Ebenen wurden abgeschlossen, mit jeder Strategie.
        for (ChoiceStrategy strategy : ChoiceStrategy.values()) {
            Map<String, Object> end = ActTwoPlayer.play(actTwoDir(), strategy).variables();
            assertEquals(3, ((Number) end.get("ebenen_geschafft")).intValue(), strategy.name());
            assertEquals(3, ((Number) end.get("minen_tiefe")).intValue(), strategy.name());
        }
    }

    private static List<String> replace(MineDungeonLevel level, char from, char to) {
        List<String> rows = new ArrayList<>();
        for (String row : level.rows()) {
            rows.add(row.replace(from, to));
        }
        return rows;
    }

    private static MineDungeonLevel withRows(MineDungeonLevel level, List<String> rows) {
        return new MineDungeonLevel(level.number(), level.id(), level.label(), level.title(), rows,
                level.gateAbilities(), level.puzzle());
    }
}
