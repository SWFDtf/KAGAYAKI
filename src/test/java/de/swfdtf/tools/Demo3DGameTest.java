package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.CustomDisplayable;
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
import org.lwjgl.glfw.GLFW;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end verification of the 3D vJava adventure game under {@code 3d-dem/}.
 */
class Demo3DGameTest {

    private static final Path PROJECT_DIR = Path.of("3d-dem");

    @Test
    void demo3dProjectLintsCleanlyParsesWithZeroCstErrorsAndHasLowResTextures() throws Exception {
        assertTrue(Files.isDirectory(PROJECT_DIR), "3d-dem directory must exist");

        VJavaAst.ProjectAst project = ProjectScanner.scan(PROJECT_DIR);
        assertEquals(0, project.warnings().size(), () -> "Unexpected scan warnings: " + project.warnings());
        assertTrue(project.screens().containsKey("welt_hud"));
        assertTrue(project.screens().containsKey("welt_karte"));
        assertTrue(project.labels().containsKey("start"));
        assertTrue(project.labels().containsKey("erkundungs_schleife"));

        VJavaLinter.LintReport lint = VJavaLinter.lint(PROJECT_DIR);
        assertTrue(lint.isClean(), () -> "3d-dem lint issues: " + lint.issues());

        for (Path scriptPath : project.scriptFiles()) {
            VJavaSyntaxTree cst = VJavaCstParser.parse(Files.readString(scriptPath));
            assertTrue(cst.errors().isEmpty(), () -> "CST errors in " + scriptPath + ": " + cst.errors());
        }

        int[] tileDim = readPngDimensions(PROJECT_DIR.resolve("assets/images/tiles/boden_tile.png"));
        assertEquals(64, tileDim[0]);
        assertEquals(64, tileDim[1]);

        int[] steinDim = readPngDimensions(PROJECT_DIR.resolve("assets/images/tex/stein.png"));
        assertEquals(64, steinDim[0]);
        assertEquals(64, steinDim[1]);
    }

    @Test
    void full3dPlaythroughUnlocksBothAchievementsAndOpensStoneGate(@TempDir Path tempSavesDir) throws Exception {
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
        assertEquals("dorfplatz", state.getString("zone_id", ""));
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        assertEquals("npc_aeltester", runtime.getActiveDialogue().speakerId());
        runtime.advance();
        assertEquals(ScriptRuntime.Status.PAUSING, runtime.getStatus());

        SpriteNode canvas = sc.getActiveSprite("world3d_canvas");
        assertNotNull(canvas, "world3d_canvas sprite must be active");
        CustomDisplayable world3d = canvas.getCustomDisplayable();
        assertNotNull(world3d, "World3DDisplayable must be attached");

        // 1. Walk forward with W toward npc_aeltester (~5.5m to z=13.5) and talk (2 questions -> exit)
        api.getInput().onKey(GLFW.GLFW_KEY_W, 0, GLFW.GLFW_PRESS, 0);
        for (int i = 0; i < 20; i++) {
            sc.updateMotion(0.05, null);
        }
        api.getInput().onKey(GLFW.GLFW_KEY_W, 0, GLFW.GLFW_RELEASE, 0);
        assertFalse(state.getString("interaktion_hinweis", "").isBlank());

        triggerInteract(world3d);
        answerNpcQuestions(runtime, 2, 3);
        assertTrue(state.getBoolean("befragt_aeltester", false));
        assertEquals(2, state.getInt("fragen_gestellt", 0));

        // 2. Visit Marktplatz & talk to Haendlerin Mira (2 questions)
        teleport(world3d, 30.0f, 16.5f, -90.0f);
        assertEquals("markt", state.getString("zone_id", ""));
        triggerInteract(world3d);
        answerNpcQuestions(runtime, 2, 3);
        assertTrue(state.getBoolean("befragt_haendlerin", false));
        assertEquals(4, state.getInt("fragen_gestellt", 0));

        // 3. Visit Steintor without key -> stays locked
        teleport(world3d, 32.0f, -15.0f, -90.0f);
        assertEquals("steintor", state.getString("zone_id", ""));
        triggerInteract(world3d);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertFalse(state.getBoolean("tor_offen", false));

        // 4. Visit Alte Ruine -> activate switch & auto-collect golden key
        teleport(world3d, -6.0f, -13.5f, -90.0f);
        assertEquals("ruine", state.getString("zone_id", ""));
        triggerInteract(world3d);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertTrue(state.getBoolean("schalter_aktiv", false));

        teleport(world3d, 6.0f, -15.5f, 0.0f);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertTrue(state.getBoolean("hat_schluessel", false));

        // 5. Visit Waldpfad & talk to Waldlaeufer Kael (1 question)
        teleport(world3d, -30.0f, -11.5f, -90.0f);
        assertEquals("waldpfad", state.getString("zone_id", ""));
        triggerInteract(world3d);
        answerNpcQuestions(runtime, 1, 3);
        assertTrue(state.getBoolean("befragt_waldlaeufer", false));
        assertEquals(5, state.getInt("fragen_gestellt", 0));

        // 6. Visit Flussufer & talk to Angler Taro (1 question -> Explorer achievement!)
        teleport(world3d, -25.0f, 18.5f, -90.0f);
        assertEquals("flussufer", state.getString("zone_id", ""));
        triggerInteract(world3d);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
        runtime.choose(0);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance(); // Explorer achievement bubble
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
        runtime.choose(3);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertEquals(ScriptRuntime.Status.PAUSING, runtime.getStatus());

        assertTrue(state.getBoolean("ach_entdecker_frei", false));
        assertTrue(am.isUnlocked("ach_neugieriger_entdecker"));

        // 7. Return to Steintor with key -> open gate & unlock Keymaster achievement
        teleport(world3d, 32.0f, -15.0f, -90.0f);
        triggerInteract(world3d);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
        runtime.choose(0);
        assertEquals(ScriptRuntime.Status.PAUSING, runtime.getStatus());

        assertTrue(state.getBoolean("tor_offen", false));
        assertTrue(state.getBoolean("ach_schluessel_frei", false));
        assertTrue(am.isUnlocked("ach_schluesselmeister"));
    }

    private static void teleport(CustomDisplayable world3d, float x, float z, float yaw) throws Exception {
        world3d.getClass()
                .getMethod("teleportForTest", float.class, float.class, float.class)
                .invoke(world3d, x, z, yaw);
    }

    private static void triggerInteract(CustomDisplayable world3d) throws Exception {
        world3d.getClass().getMethod("triggerInteractForTest").invoke(world3d);
    }

    private static void answerNpcQuestions(ScriptRuntime runtime, int questionCount, int exitOptionIndex) {
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        for (int q = 0; q < questionCount; q++) {
            assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
            runtime.choose(q);
            assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
            runtime.advance();
        }
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
        runtime.choose(exitOptionIndex);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        runtime.advance();
        assertEquals(ScriptRuntime.Status.PAUSING, runtime.getStatus());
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
}
