package de.swfdtf.tools;

import de.swfdtf.assets.TiledMap;
import de.swfdtf.assets.TiledMapReader;
import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.gameplay.RpgTurnBattleSystem;
import de.swfdtf.gameplay.WorldInteractableMap;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaTilemapDslParser;
import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;
import de.swfdtf.state.SimpleStateStore;
import de.swfdtf.state.StateStore;
import de.swfdtf.ui.GameRuntimeCoordinator;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt das Starter-Template {@code TOP_DOWN_RPG} ({@code #3028}). */
@Timeout(120)
class TopDownRpgStarterTest {

    private static Path generate(Path dir) throws IOException {
        return ProjectTemplateGenerator.generate(dir, "RPG", "2D", ProjectTemplateGenerator.TemplateType.TOP_DOWN_RPG);
    }

    @Test
    void generatedTemplatePassesValidationGateWithoutErrorsOrWarnings(@TempDir Path dir) throws IOException {
        Path root = generate(dir.resolve("rpg"));

        TemplateValidationGate.GateResult result = new TemplateValidationGate().validate(root);

        assertTrue(result.passed(), () -> result.outcomes().toString());
        assertEquals(TemplateValidationGate.Stage.values().length, result.outcomes().size());
        VJavaLinter.LintReport lint = VJavaLinter.lint(root);
        assertEquals(0, lint.errorCount(), () -> lint.issues().toString());
        assertEquals(0, lint.warningCount(), () -> lint.issues().toString());
    }

    @Test
    void mapsHaveSeveralLayersAndScriptDeclaresThem(@TempDir Path dir) throws IOException {
        Path root = generate(dir.resolve("rpg"));
        for (String map : List.of("village", "dungeon")) {
            TiledMap tiled = TiledMapReader.read(Files.readAllBytes(root.resolve("assets/maps/" + map + ".tmj")),
                    ref -> null);
            assertEquals(3, tiled.layers().size());
        }
        var decls = VJavaTilemapDslParser.parse("main.vjava", Files.readString(root.resolve("main.vjava")));
        assertEquals(2, decls.size());
        assertTrue(decls.stream().allMatch(d -> d.layers().size() >= 3));
        VJavaAst.ProjectAst ast = ProjectScanner.scan(root);
        for (String label : List.of("talk_elder", "talk_smith", "talk_healer", "enter_dungeon", "take_relic",
                "open_dungeon_chest", "dungeon_battle", "dungeon_battle_menu", "battle_victory")) {
            assertNotNull(ast.labels().get(label), label);
        }
    }

    @Test
    void dungeonChestPersistenceAndTurnBattleWorkInTemplate(@TempDir Path dir) throws Exception {
        Path root = generate(dir.resolve("rpg_battle"));
        EngineConfig cfg = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(root)
                .headless(true).build();
        try (EngineApplication app = new EngineApplication(cfg, null, new GameRuntimeCoordinator(true))) {
            app.initialize();
            GameRuntimeCoordinator game = (GameRuntimeCoordinator) app.getGameHost();
            game.dispatchScreenAction("Start()");
            ScriptRuntime runtime = game.getSession().getRuntime();
            advance(runtime);

            // Ins Gewölbe wechseln, Truhe öffnen, Karte wechseln, speichern und neu laden
            walkInto(game, "portal");
            advance(runtime);
            assertEquals("Gewölbe", runtime.getStateStore().get("area_name"));
            assertFalse(runtime.getStateStore().getBoolean("chest_opened", false));

            walkInto(game, "chest_dungeon");
            advance(runtime);
            assertTrue(runtime.getStateStore().getBoolean("chest_opened", false));
            assertEquals(1, number(runtime, "potions"));

            // Zurück ins Dorf und wieder ins Gewölbe: Truhe bleibt geleert und unsichtbar
            walkInto(game, "portal_exit");
            advance(runtime);
            assertEquals("Dorf Aue", runtime.getStateStore().get("area_name"));

            SaveManager saves = new SaveManager(dir.resolve("saves"));
            SaveSlotData.SaveMetadata meta = new SaveSlotData.SaveMetadata(
                    "slot_1", "RPG", Instant.EPOCH, "village_idle", "", 5.0, "1.0.0", 0, 0, new byte[0]);
            saves.saveSlot("slot_1", new SaveSlotData(meta, runtime.getStateStore().snapshotMap(),
                    runtime.toSavedPosition(), List.of()));
            SaveSlotData loaded = saves.loadSlot("slot_1");
            StateStore restored = new SimpleStateStore();
            restored.restoreMap(loaded.variables());
            WorldInteractableMap restoredMap = TopDownRpgStarter.createWorldMap(restored);
            assertTrue(restoredMap.isChestOpened(TopDownRpgStarter.MAP_DUNGEON,
                    TopDownRpgStarter.DUNGEON_CHEST_X, TopDownRpgStarter.DUNGEON_CHEST_Y));

            walkInto(game, "portal");
            advance(runtime);
            assertTrue(runtime.getStateStore().getBoolean("chest_opened", false));

            // Rundenkampf gegen den Frostwächter mit Feuer-Schwäche (1.5x) bis zum Sieg
            walkInto(game, "dungeon_guardian");
            advanceToMenuOrPause(runtime);
            assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
            int guard = 0;
            while (runtime.getStatus() != ScriptRuntime.Status.PAUSING && guard < 20) {
                guard++;
                if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                    // Option 1 = Feuerfunke (Feuer-Schwäche 1.5x)
                    runtime.choose(1);
                } else if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
                    runtime.advance();
                } else {
                    runtime.update(1.0 / 60.0);
                }
            }
            assertTrue(runtime.getStateStore().getBoolean("boss_defeated", false));
            assertEquals(RpgTurnBattleSystem.BattleOutcome.VICTORY.name(),
                    runtime.getStateStore().getString("battle_outcome", ""));
        }
    }

    private static void advanceToMenuOrPause(ScriptRuntime runtime) {
        for (int i = 0; i < 50; i++) {
            ScriptRuntime.Status status = runtime.getStatus();
            if (status == ScriptRuntime.Status.ENDED || status == ScriptRuntime.Status.PAUSING
                    || status == ScriptRuntime.Status.WAITING_MENU) {
                return;
            }
            if (status == ScriptRuntime.Status.WAITING_DIALOGUE) {
                runtime.advance();
            }
            runtime.update(1.0);
        }
    }

    @Test
    void questInventoryAndPortalWorkInTheRunningGame(@TempDir Path dir) throws Exception {
        Path root = generate(dir.resolve("rpg"));
        EngineConfig cfg = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(root)
                .headless(true).build();
        try (EngineApplication app = new EngineApplication(cfg, null, new GameRuntimeCoordinator(true))) {
            app.initialize();
            GameRuntimeCoordinator game = (GameRuntimeCoordinator) app.getGameHost();
            game.dispatchScreenAction("Start()");
            ScreenManager screens = game.getScreenManager();
            ScriptRuntime runtime = game.getSession().getRuntime();
            advance(runtime);
            assertEquals("Dorf Aue", runtime.getStateStore().get("area_name"));
            Screen hud = screens.getScreen("persistent_hud");
            assertTrue(hud.isVisible(), "HUD mit Inventaranzeige ist im Spiel sichtbar");

            // Inventar (Menü) und Quest-Log per Taste.
            assertTrue(screens.dispatchKeyPressed(GLFW.GLFW_KEY_I, 0));
            assertTrue(screens.getScreen("rpg_inventory").isVisible());
            game.dispatchScreenAction("Hide(\"rpg_inventory\")");
            assertTrue(screens.dispatchKeyPressed(GLFW.GLFW_KEY_J, 0));
            assertTrue(screens.getScreen("rpg_questlog").isVisible());
            game.dispatchScreenAction("Hide(\"rpg_questlog\")");

            var player = runtime.getSceneController().getActiveSprite("player");
            assertEquals(60.0f, player.getTransform().resolveBounds(player.getWidth(), player.getHeight(), 1920, 1080)
                    .width(), 0.5f);
            walkInto(game, "npc_elder");
            advance(runtime);
            assertEquals(1, number(runtime, "quest_stage"));
            walkInto(game, "portal");
            advance(runtime);
            assertEquals("Gewölbe", runtime.getStateStore().get("area_name"));
            walkInto(game, "relic");
            advance(runtime);
            assertEquals(2, number(runtime, "quest_stage"));
            assertEquals(1, number(runtime, "relics"));
            walkInto(game, "portal_exit");
            advance(runtime);
            assertEquals("Dorf Aue", runtime.getStateStore().get("area_name"));
            assertFalse(screens.getScreen("rpg_inventory").isVisible());
        }
    }

    private static int number(ScriptRuntime runtime, String name) {
        return ((Number) Objects.requireNonNull(runtime.getStateStore().get(name))).intValue();
    }

    /** Setzt die Spielfigur auf das Ziel und simuliert wenige Ticks, damit die Kollisionszone auslöst. */
    private static void walkInto(GameRuntimeCoordinator game, String tag) {
        ScriptRuntime runtime = game.getSession().getRuntime();
        SpriteNode player = runtime.getSceneController().getActiveSprite("player");
        SpriteNode target = runtime.getSceneController().getActiveSprite(tag);
        assertNotNull(target, tag);
        player.getTransform().setXpos(target.getTransform().getXpos()).setYpos(target.getTransform().getYpos());
        for (int i = 0; i < 5; i++) {
            game.update(1.0 / 60.0, null);
        }
    }

    private static void advance(ScriptRuntime runtime) {
        for (int i = 0; i < 50; i++) {
            ScriptRuntime.Status status = runtime.getStatus();
            if (status == ScriptRuntime.Status.ENDED || status == ScriptRuntime.Status.PAUSING) {
                return;
            }
            if (status == ScriptRuntime.Status.WAITING_DIALOGUE) {
                runtime.advance();
            }
            runtime.update(1.0);
        }
    }
}
