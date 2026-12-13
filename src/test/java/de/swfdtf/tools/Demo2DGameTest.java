package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.ObjectMotionController;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaCstParser;
import de.swfdtf.parser.VJavaSyntaxTree;
import de.swfdtf.state.AchievementManager;
import de.swfdtf.state.StateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end verification of the native 2D vJava adventure game under {@code 2d-dem/}.
 */
class Demo2DGameTest {

    private static final Path PROJECT_DIR = Path.of("2d-dem");

    @Test
    void demoProjectLintsCleanlyAndUsesRepeatingTileAssets() throws Exception {
        assertTrue(Files.isDirectory(PROJECT_DIR), "2d-dem directory must exist");

        VJavaAst.ProjectAst project = ProjectScanner.scan(PROJECT_DIR);
        assertEquals(ListSizeCheck.ZERO, project.warnings().size(),
                () -> "Unexpected scan warnings: " + project.warnings());
        assertTrue(project.screens().containsKey("welt_hud"));
        assertTrue(project.screens().containsKey("welt_karte"));
        assertTrue(project.labels().containsKey("zone_dorfplatz"));
        assertTrue(project.labels().containsKey("zone_steintor"));

        VJavaLinter.LintReport lint = VJavaLinter.lint(PROJECT_DIR);
        assertTrue(lint.isClean(), () -> "2d-dem lint issues: " + lint.issues());

        for (Path scriptPath : project.scriptFiles()) {
            VJavaSyntaxTree cst = VJavaCstParser.parse(Files.readString(scriptPath));
            assertTrue(cst.errors().isEmpty(),
                    () -> "CST errors in " + scriptPath + ": " + cst.errors());
        }

        int[] tileDim = readPngDimensions(PROJECT_DIR.resolve("assets/images/tiles/boden_tile.png"));
        assertEquals(128, tileDim[0]);
        assertEquals(128, tileDim[1]);

        int[] bgDim = readPngDimensions(PROJECT_DIR.resolve("assets/images/bg/bg_map_tiled.png"));
        assertEquals(1920, bgDim[0]);
        assertEquals(1080, bgDim[1]);
    }

    @Test
    void fullPlaythroughUnlocksBothAchievementsAndOpensStoneGate(@TempDir Path tempSavesDir) throws Exception {
        VJavaAst.ProjectAst project = ProjectScanner.scan(PROJECT_DIR);
        EngineAPI api = new EngineAPI(EngineConfig.defaults().toBuilder()
                .projectDir(PROJECT_DIR)
                .headless(true)
                .build());
        ScriptSession session = new ScriptSession(project, api, new SceneGraph(), null, false, tempSavesDir);
        ScriptRuntime runtime = session.getRuntime();
        SceneController sc = runtime.getSceneController();
        StateStore state = session.getStateStore();
        AchievementManager am = session.getAchievementManager();

        runtime.start();
        syncHeadlessSpriteSizes(sc);
        assertEquals("dorfplatz", state.getString("zone_id", ""));
        // Dismiss initial greeting bubble from npc_aeltester
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        assertEquals("npc_aeltester", runtime.getActiveDialogue().speakerId());
        runtime.advance();
        assertEquals(ScriptRuntime.Status.PAUSING, runtime.getStatus());

        // 1. Talk to Aeltester Bram (2 questions -> exit)
        movePlayerToSprite(sc, "npc_aeltester", 0.0f, 30.0f);
        pressInteract(sc);
        answerNpcQuestions(runtime, 2, 3);
        assertTrue(state.getBoolean("befragt_aeltester", false));
        assertEquals(2, state.getInt("fragen_gestellt", 0));

        // 2. Walk East to Marktplatz & talk to Haendlerin Mira (2 questions -> exit)
        walkToZone(sc, state, "markt", 1, 0);
        movePlayerToSprite(sc, "npc_haendlerin", 0.0f, 30.0f);
        pressInteract(sc);
        answerNpcQuestions(runtime, 2, 3);
        assertTrue(state.getBoolean("befragt_haendlerin", false));
        assertEquals(4, state.getInt("fragen_gestellt", 0));

        // 3. Walk North to Steintor without key -> still locked
        walkToZone(sc, state, "steintor", 0, -1);
        movePlayerToSprite(sc, "steintor", 60.0f, 220.0f);
        pressInteract(sc);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertFalse(state.getBoolean("tor_offen", false));

        // 4. Walk West to Alte Ruine -> activate switch & collect golden key
        walkToZone(sc, state, "ruine", -1, 0);
        movePlayerToSprite(sc, "ruinen_schalter", 20.0f, 20.0f);
        pressInteract(sc);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertTrue(state.getBoolean("schalter_aktiv", false));

        syncHeadlessSpriteSizes(sc);
        movePlayerToSprite(sc, "gold_schluessel", 0.0f, 0.0f);
        sc.updateMotion(0.05, ObjectMotionController.MotionInput.NONE);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertTrue(state.getBoolean("hat_schluessel", false));

        // 5. Walk West to Waldpfad & talk to Waldlaeufer Kael (1 question -> exit)
        walkToZone(sc, state, "waldpfad", -1, 0);
        movePlayerToSprite(sc, "npc_waldlaeufer", 0.0f, 30.0f);
        pressInteract(sc);
        answerNpcQuestions(runtime, 1, 3);
        assertTrue(state.getBoolean("befragt_waldlaeufer", false));
        assertEquals(5, state.getInt("fragen_gestellt", 0));

        // 6. Walk South to Flussufer & talk to Angler Taro (1 question -> unlocks Explorer achievement!)
        walkToZone(sc, state, "flussufer", 0, 1);
        movePlayerToSprite(sc, "npc_angler", 0.0f, 30.0f);
        pressInteract(sc);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance(); // greeting
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
        runtime.choose(0); // ask question 1 -> 6 total questions across 4 NPCs
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance(); // NPC answer
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance(); // Achievement unlocked bubble from player!
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
        runtime.choose(3); // goodbye
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertEquals(ScriptRuntime.Status.PAUSING, runtime.getStatus());

        assertTrue(state.getBoolean("ach_entdecker_frei", false));
        assertTrue(am.isUnlocked("ach_neugieriger_entdecker"));

        // 7. Return via Dorfplatz -> Ruine -> Steintor and open the Stone Gate
        walkToZone(sc, state, "dorfplatz", 1, 0);
        walkToZone(sc, state, "ruine", 0, -1);
        walkToZone(sc, state, "steintor", 1, 0);

        movePlayerToSprite(sc, "steintor", 60.0f, 220.0f);
        pressInteract(sc);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
        runtime.choose(0); // continue exploring
        assertEquals(ScriptRuntime.Status.PAUSING, runtime.getStatus());

        assertTrue(state.getBoolean("tor_offen", false));
        assertTrue(state.getBoolean("ach_schluessel_frei", false));
        assertTrue(am.isUnlocked("ach_schluesselmeister"));
    }

    private static void answerNpcQuestions(ScriptRuntime runtime, int questionCount, int exitOptionIndex) {
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance(); // greeting bubble
        for (int q = 0; q < questionCount; q++) {
            assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
            runtime.choose(q);
            assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
            runtime.advance(); // NPC answer bubble
        }
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
        runtime.choose(exitOptionIndex);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance(); // goodbye bubble
        assertEquals(ScriptRuntime.Status.PAUSING, runtime.getStatus());
    }

    private static void movePlayerToSprite(SceneController sc, String targetTag, float dx, float dy) {
        SpriteNode player = sc.getActiveSprite("player");
        SpriteNode target = sc.getActiveSprite(targetTag);
        assertNotNull(player, "player sprite must be on stage");
        assertNotNull(target, "target sprite '" + targetTag + "' must be on stage");
        player.getTransform()
                .setXalign(Float.NaN)
                .setYalign(Float.NaN)
                .setXpos(target.getTransform().getXpos() + dx)
                .setYpos(target.getTransform().getYpos() + dy);
    }

    private static void pressInteract(SceneController sc) {
        sc.updateMotion(0.016, new ObjectMotionController.MotionInput(
                false, false, false, false, false, 0.0f, 0.0f, false, true));
    }

    private static void walkToZone(
            SceneController sc,
            StateStore state,
            String expectedZoneId,
            int dirX,
            int dirY
    ) throws Exception {
        SpriteNode player = sc.getActiveSprite("player");
        assertNotNull(player, "player sprite must exist");
        player.getTransform().setXalign(Float.NaN).setYalign(Float.NaN);
        if (dirX > 0) {
            player.getTransform().setXpos(1770.0f).setYpos(500.0f);
        } else if (dirX < 0) {
            player.getTransform().setXpos(80.0f).setYpos(500.0f);
        } else if (dirY < 0) {
            player.getTransform().setXpos(920.0f).setYpos(80.0f);
        } else if (dirY > 0) {
            player.getTransform().setXpos(920.0f).setYpos(930.0f);
        }

        ObjectMotionController.MotionInput input = new ObjectMotionController.MotionInput(
                dirY < 0, dirY > 0, dirX < 0, dirX > 0, false);
        for (int i = 0; i < 60 && !expectedZoneId.equals(state.getString("zone_id", "")); i++) {
            sc.updateMotion(0.05, input);
        }
        assertEquals(expectedZoneId, state.getString("zone_id", ""));
        syncHeadlessSpriteSizes(sc);
    }

    private static void syncHeadlessSpriteSizes(SceneController sc) throws Exception {
        for (SpriteNode sprite : sc.getActiveSprites().values()) {
            String asset = sprite.getAssetPath();
            if (asset != null && asset.endsWith(".png")) {
                Path p = PROJECT_DIR.resolve(asset);
                if (Files.isRegularFile(p)) {
                    int[] dim = readPngDimensions(p);
                    sprite.setSize(dim[0], dim[1]);
                }
            }
        }
    }

    private static int[] readPngDimensions(Path pngPath) throws Exception {
        byte[] bytes = Files.readAllBytes(pngPath);
        assertTrue(bytes.length >= 24, "PNG too small: " + pngPath);
        assertEquals((byte) 0x89, bytes[0]);
        assertEquals((byte) 'P', bytes[1]);
        assertEquals((byte) 'N', bytes[2]);
        assertEquals((byte) 'G', bytes[3]);
        int width = ByteBuffer.wrap(bytes, 16, 4).getInt();
        int height = ByteBuffer.wrap(bytes, 20, 4).getInt();
        return new int[]{width, height};
    }

    private static final class ListSizeCheck {
        private static final int ZERO = 0;
    }
}
