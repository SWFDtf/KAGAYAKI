package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.stage3d.Object3D;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Billboard, Springen, Sprinten, Kamerawechsel, Ziel-Variable und Bildpunkt eines Objekts. */
class Stage3DDemoFeaturesTest {

    private static final String SCRIPT = """
            object3d boden:
                plane 40 40

            object3d schild:
                billboard 1.6 2.2
                on_click jump gelesen

            label start:
                scene3d empty
                spawn3d b boden at 0 0 0
                spawn3d s schild at 0 0 2
                explore3d

            label gelesen:
                "gelesen"
                explore3d
            """;

    @TempDir
    Path dir;

    private ScriptSession start() throws IOException {
        Files.writeString(dir.resolve("start.vjava"), SCRIPT);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).build());
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir), api,
                new SceneController(new SceneGraph(), null, api.getLogger(), dir, false), dir.resolve("saves"));
        session.start("start");
        return session;
    }

    private static void frames(ScriptSession s, int count, Stage3DInput input) {
        for (int i = 0; i < count; i++) {
            s.getRuntime().setStage3dInput(input, false);
            s.update(Stage3DSimulation.STEP);
        }
    }

    private static Stage3DInput walk(boolean sprint, boolean jump) {
        return new Stage3DInput(sprint ? 1 : 0, 0, 0, 0, 0, false, List.of(), 1, 1, sprint, jump);
    }

    @Test
    void billboardIsParsedTargetedAndProjected() throws IOException {
        ScriptSession s = start();
        Stage3D stage = s.getRuntime().getStage3d();
        assertEquals(Object3D.Shape.BILLBOARD, stage.object("schild").shape());
        assertEquals("", s.getStateStore().getString("world3d_target", ""), "noch ausser Reichweite");
        frames(s, 30, Stage3DInput.move(1, 0));
        assertEquals("s", s.getStateStore().getString("world3d_target", ""));
        float[] top = stage.screenTop("s", 1920, 1080);
        assertEquals(960, top[0], 1);
        assertTrue(top[1] < 540, "Oberkante ueber der Bildmitte: " + top[1]);
        assertEquals(0, stage.screenTop("fehlt", 1920, 1080).length);
        assertEquals(0, stage.screenTop("player", 1920, 1080).length, "Ich-Perspektive: unsichtbar");
        frames(s, 1, new Stage3DInput(0, 0, 0, 0, 0, true, List.of(), 1, 1));
        assertEquals("gelesen", s.getRuntime().getCurrentLabel());
        frames(s, 1, Stage3DInput.NONE);
        assertEquals("", s.getStateStore().getString("world3d_target", ""), "im Dialog kein Hinweis");
    }

    @Test
    void sprintIsFasterAndJumpReturnsToTheGround() throws IOException {
        ScriptSession s = start();
        Stage3D.Instance player = s.getRuntime().getStage3d().instance(Stage3DSimulation.PLAYER);
        float z = player.position().z;
        frames(s, 10, walk(true, false));
        assertEquals(10 * Stage3DSimulation.STEP * 3 * 1.7f, z - player.position().z, 0.01f);
        frames(s, 1, walk(false, true));
        float highest = 0;
        for (int i = 0; i < 120; i++) {
            frames(s, 1, Stage3DInput.NONE);
            highest = Math.max(highest, player.position().y);
        }
        assertEquals(1f, highest, 0.1f);
        assertEquals(0f, player.position().y, 0.001f);
    }

    @Test
    void toggledCameraSurvivesPlainExplore() throws IOException {
        ScriptSession s = start();
        Stage3DSimulation sim = s.getRuntime().getStage3dSimulation();
        sim.toggleCamera();
        assertEquals("third", sim.cameraMode());
        sim.stop();
        sim.explore("");
        assertEquals("third", sim.cameraMode());
    }
}
