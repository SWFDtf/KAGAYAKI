package de.swfdtf.parser;

import com.google.gson.JsonParser;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.state.LegacyV1SaveUpgrader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Fast-forward to new decisions ({@code #2264}), demo carry-over ({@code #2372}), legacy upgrade ({@code #2311}). */
class BranchSkipAndDemoCarryTest {

    private static ScriptSession session(Path dir, String script) throws Exception {
        Files.createDirectories(dir.resolve("scripts"));
        Files.writeString(dir.resolve("scripts/game.vjava"), script, StandardCharsets.UTF_8);
        return new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
    }

    @Test
    void aMenuIsPassedOnlyWhenEveryOptionWasChosenBefore(@TempDir Path dir) throws Exception {
        ScriptSession session = session(dir, """
                label start:
                    menu:
                        "Links":
                            "Links."
                        "Rechts":
                            "Rechts."
                    "Ende."
                    return
                """);
        session.start("start");
        assertFalse(session.passSeenMenu());
        session.choose(0);

        session.start("start");
        assertFalse(session.passSeenMenu(), "one option is still untried");
        assertEquals(ScriptRuntime.Status.WAITING_MENU, session.getRuntime().getStatus());
        session.choose(1);

        session.start("start");
        assertTrue(session.passSeenMenu());
        assertEquals("Rechts.", session.getRuntime().getActiveDialogue().interpolatedText());
    }

    @Test
    void theFullGameContinuesWhereTheDemoStopped(@TempDir Path root) throws Exception {
        String demoScript = """
                label start:
                    "Eins."
                    "Zwei."
                    return
                """;
        ScriptSession demo = session(root.resolve("spiel-demo"), demoScript);
        demo.start("start");
        demo.getPersistentState().unlockCg("cliffhanger");
        demo.getPersistentState().save(root.resolve("spiel-demo/saves"));
        demo.saveToSlot("quick", "Cliffhanger", 0, 0, null);

        String fullScript = demoScript.replace("    return", "    \"Drei.\"\n    return");
        ScriptSession full = session(root.resolve("spiel"), fullScript);

        assertTrue(full.getPersistentState().isCgUnlocked("cliffhanger"));
        full.loadFromSlot("quick");
        full.advance();
        assertEquals("Zwei.", full.getRuntime().getActiveDialogue().interpolatedText());
        assertTrue(Files.exists(root.resolve("spiel-demo/saves/quick.ksav")), "the demo keeps its files");
    }

    @Test
    void everyLegacyFixtureUpgradesWithoutLoss(@TempDir Path saves) throws Exception {
        List<Path> fixtures;
        try (var files = Files.list(Path.of("src/test/resources/saves"))) {
            fixtures = files.filter(file -> file.toString().endsWith(".json")).toList();
        }
        assertFalse(fixtures.isEmpty());
        for (Path fixture : fixtures) {
            Files.copy(fixture, saves.resolve(fixture.getFileName()));
        }

        List<Path> upgraded = LegacyV1SaveUpgrader.upgrade(saves);

        assertEquals(fixtures.size(), upgraded.size());
        for (Path fixture : fixtures) {
            String name = fixture.getFileName().toString();
            Path target = saves.resolve(name.replace(".json", ".kstate"));
            assertEquals(JsonParser.parseString(Files.readString(fixture)),
                    LegacyV1SaveUpgrader.restore(Files.readAllBytes(target)));
            assertEquals(Files.readString(fixture), Files.readString(saves.resolve(name + ".v1.bak")));
            assertFalse(Files.exists(saves.resolve(name)));
        }
        assertTrue(LegacyV1SaveUpgrader.upgrade(saves).isEmpty());
    }
}
