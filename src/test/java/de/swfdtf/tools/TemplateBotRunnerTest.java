package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #3023}: Ein 3.000-Tick-Lauf je Vorlage liefert bei gleichem Seed bitidentische
 * SHA-256-Zustandsprüfsummen.
 */
class TemplateBotRunnerTest {

    private static final int TICKS = 3_000;

    @ParameterizedTest
    @EnumSource(ProjectTemplateGenerator.TemplateType.class)
    void threeThousandTickRunIsBitIdenticalForSameSeed(ProjectTemplateGenerator.TemplateType type,
                                                       @TempDir Path dir) throws Exception {
        Path root = OfficialTemplateCatalog.materialize(type, dir.resolve("t"));
        TemplateManifest manifest = OfficialTemplateCatalog.manifestFor(type);
        TemplateBotRunner runner = new TemplateBotRunner();

        TemplateBotRunner.BotRun first = runner.run(root, manifest, 3023L, TICKS);
        TemplateBotRunner.BotRun second = runner.run(root, manifest, 3023L, TICKS);

        assertTrue(first.errors().isEmpty(), type + ": " + first.errors());
        assertEquals(TICKS, first.ticks());
        assertEquals(64, first.finalChecksum().length());
        assertEquals(first.finalChecksum(), second.finalChecksum(), type + ": Prüfsumme nicht bitidentisch");
        assertEquals(first.checkpoints(), second.checkpoints());
        assertEquals(TICKS / TemplateBotRunner.CHECKPOINT_INTERVAL, first.checkpoints().size());
        assertEquals(first.actionCounts(), second.actionCounts());
        assertTrue(first.dialogueSteps() > 0, type + ": Bot muss Dialog fortsetzen");
        assertTrue(first.actionCounts().getOrDefault("COMBAT", 0) > 0);
        if (!manifest.actionsWithPrefix("move_").isEmpty()) {
            assertTrue(first.actionCounts().getOrDefault("MOVE", 0) > 0);
        }

        TemplateBotRunner.BotRun other = runner.run(root, manifest, 4242L, TICKS);
        assertNotEquals(first.finalChecksum(), other.finalChecksum(), "anderer Seed muss abweichen");
    }

    @Test
    void cardChoiceMovementAndCombatAreSimulatedThroughGenreModules(@TempDir Path dir) throws Exception {
        Path root = OfficialTemplateCatalog.materialize(ProjectTemplateGenerator.TemplateType.MINIMAL,
                dir.resolve("cards"));
        TemplateManifest base = OfficialTemplateCatalog.manifestFor(ProjectTemplateGenerator.TemplateType.FULL_DEMO);
        TemplateManifest manifest = new TemplateManifest(base.schema(), "cards_test", "Karten", base.engineMinVersion(),
                "deckbuilder", List.of("dialogue", "cards", "grid", "physics"), base.inputMaps(), base.assetBudgets(),
                base.bot());
        TemplateBotRunner.BotRun a = new TemplateBotRunner().run(root, manifest, 1L, TICKS);
        TemplateBotRunner.BotRun b = new TemplateBotRunner().run(root, manifest, 1L, TICKS);
        assertEquals(a.finalChecksum(), b.finalChecksum());
        assertTrue(a.actionCounts().getOrDefault("CARDS", 0) > 0);
        assertTrue(a.actionCounts().getOrDefault("genre:deckbuilding:ok", 0) > 0);
        assertTrue(a.actionCounts().getOrDefault("genre:grid_tactics:ok", 0) > 0);
        assertTrue(a.finalState().containsKey("platformer.pos"));
        assertTrue(a.finalState().containsKey("deckbuilding.hand"));
        assertTrue(a.actionCounts().keySet().stream().anyMatch(k -> k.startsWith("key:")));
    }
}
