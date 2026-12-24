package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.graphics.stage3d.Stage3DInput.Phase;
import de.swfdtf.graphics.stage3d.Stage3DMeshes;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import de.swfdtf.graphics.stage3d.Stage3DSnapshot;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Stage3DWalkTest {

    private static final float FRAME = Stage3DSimulation.STEP;

    private static final String OBJECTS = """
            object3d wand:
                box 6 3 0.4

            object3d stufe:
                box 4 0.3 4

            object3d hoch:
                box 4 0.8 4

            object3d saeule:
                cylinder 1 3

            object3d kiste:
                box 0.6 0.6 0.6
                dynamic true
                mass 20

            object3d ball:
                sphere 0.5
                dynamic true
                mass 2

            object3d tuer:
                box 1 2 0.2
                on_click jump tuer_auf
            """;

    private static final String LABELS = """
            label tuer_auf:
                "Die Tuer."
                explore3d
                "nach der Tuer"

            label zone_da:
                "Zone."
                explore3d
            """;

    @TempDir
    Path dir;

    private VJavaAst.ProjectAst project(String config, String body) {
        String source = config + OBJECTS + "label start:\n    scene3d empty\n"
                + body.indent(4) + "\n" + LABELS;
        try {
            Files.writeString(dir.resolve("start.vjava"), source);
            return ProjectScanner.scan(dir);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static final String GROUND = """
            object3d boden:
                plane 40 40
            """;

    private ScriptSession start(String config, String body) throws IOException {
        VJavaAst.ProjectAst ast = project(config + GROUND, "spawn3d boden boden at 0 0 0\n" + body);
        EngineAPI api = api();
        ScriptSession session = new ScriptSession(ast, api,
                new SceneController(new SceneGraph(), null, api.getLogger(), dir, false), dir.resolve("saves"));
        session.start("start");
        return session;
    }

    private EngineAPI api() {
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).build());
        api.registerService(Stage3DMeshes.class, new Stage3DMeshLoader(api));
        return api;
    }

    private static Stage3D stage(ScriptSession s) {
        return s.getRuntime().getStage3d();
    }

    private static Stage3D.Instance node(ScriptSession s, String id) {
        return stage(s).instance(id);
    }

    private static void frames(ScriptSession s, int count, Stage3DInput input) {
        for (int i = 0; i < count; i++) {
            s.getRuntime().setStage3dInput(input, false);
            s.update(FRAME);
        }
    }

    private static final Stage3DInput AHEAD = Stage3DInput.move(1, 0);

    @Test
    void exclusiveExploreHoldsScriptAndAdvanceDoesNothing() throws IOException {
        ScriptSession s = start("", "explore3d\n\"weiter\"");
        assertEquals(ScriptRuntime.Status.EXPLORING, s.getRuntime().getStatus());
        s.advance();
        assertEquals(ScriptRuntime.Status.EXPLORING, s.getRuntime().getStatus());
        assertEquals("@figure", node(s, "player").object());
        assertFalse(node(s, "player").visible(), "Ich-Perspektive blendet die Figur aus");
        frames(s, 60, AHEAD);
        assertEquals(2f, node(s, "player").position().z, 0.01f);
        assertEquals(1.65f, stage(s).cameraPosition().y, 0.001f);
        assertEquals("walk", node(s, "player").animation());
    }

    @Test
    void wallsAndCylindersBlockAndStepsAreClimbed() throws IOException {
        ScriptSession s = start("", "spawn3d w wand at 0 0 1\nexplore3d");
        frames(s, 180, AHEAD);
        assertEquals(1.5f, node(s, "player").position().z, 0.01f);

        s = start("", "spawn3d c saeule at 0 0 2\nexplore3d");
        frames(s, 180, AHEAD);
        assertEquals(2.8f, node(s, "player").position().z, 0.01f);

        s = start("", "spawn3d t stufe at 0 0 0\nexplore3d");
        frames(s, 100, AHEAD);
        assertEquals(0.3f, node(s, "player").position().y, 0.001f, "niedrige Stufe bestiegen");
        frames(s, 150, AHEAD);
        assertEquals(0f, node(s, "player").position().y, 0.001f, "und wieder hinunter");

        s = start("", "spawn3d h hoch at 0 0 0\nexplore3d");
        frames(s, 180, AHEAD);
        assertEquals(2.3f, node(s, "player").position().z, 0.01f);
        assertEquals(0f, node(s, "player").position().y, 0.001f);
    }

    @Test
    void thirdPersonCameraStaysInFrontOfWalls() throws IOException {
        ScriptSession s = start("config:\n    world3d.camera = third\n\n", "explore3d");
        assertTrue(node(s, "player").visible());
        assertEquals(8.5f, stage(s).cameraPosition().z, 0.01f);
        s = start("config:\n    world3d.camera = third\n\n", "spawn3d w wand at 0 0 6\nexplore3d");
        assertEquals(5.6f, stage(s).cameraPosition().z, 0.01f);
        s = start("", "explore3d third");
        assertTrue(node(s, "player").visible());
    }

    @Test
    void physicsFallsStacksAndGetsPushed() throws IOException {
        String body = "spawn3d a kiste at 0 0.5 2\nspawn3d b kiste at 0.05 2 2\nspawn3d k ball at 3 2 0\n";
        ScriptSession s = start("config:\n    world3d.physics = on\n\n", body + "explore3d");
        frames(s, 240, Stage3DInput.NONE);
        assertEquals(0f, node(s, "a").position().y, 0.001f);
        assertEquals(0.6f, node(s, "b").position().y, 0.001f, "gestapelt");
        assertEquals(0f, node(s, "k").position().y, 0.001f);
        frames(s, 90, AHEAD);
        assertTrue(node(s, "a").position().z < 1.5f, "untere Kiste geschoben: " + node(s, "a").position().z);

        s = start("", body + "explore3d");
        frames(s, 60, Stage3DInput.NONE);
        assertEquals(0.5f, node(s, "a").position().y, 0.001f, "ohne Physik bleibt alles liegen");
    }

    @Test
    void physicsIsDeterministicAcrossSaveAndLoad() throws IOException {
        String config = "config:\n    world3d.physics = on\n\n";
        String body = "spawn3d a kiste at 0 1 2\nspawn3d b kiste at 0.2 2.5 2.1\nspawn3d k ball at 0.1 4 2\n"
                + "explore3d";
        ScriptSession whole = start(config, body);
        frames(whole, 120, AHEAD);

        ScriptSession first = start(config, body);
        frames(first, 25, AHEAD);
        first.saveToSlot("s", "t", 0, 0, null);
        ScriptSession second = start(config, body);
        second.loadFromSlot("s");
        frames(second, 95, AHEAD);

        for (String id : List.of("player", "a", "b", "k")) {
            assertEquals(node(whole, id).position(), node(second, id).position(), id);
        }
        assertEquals(whole.getRuntime().snapshotExecution().stage3d(),
                second.getRuntime().snapshotExecution().stage3d());
    }

    @Test
    void frameRateDoesNotChangeTheResult() throws IOException {
        ScriptSession a = start("", "explore3d");
        ScriptSession b = start("", "explore3d");
        frames(a, 60, AHEAD);
        for (int i = 0; i < 120; i++) {
            b.getRuntime().setStage3dInput(AHEAD, false);
            b.update(FRAME / 2.0);
        }
        assertEquals(node(a, "player").position(), node(b, "player").position());
    }

    @Test
    void clickJumpsIntoStoryAndRollbackReturnsToTheSpot() throws IOException {
        ScriptSession s = start("", "spawn3d t tuer at 0 0 3\nexplore3d");
        frames(s, 10, AHEAD);
        float z = node(s, "player").position().z;
        click(s, 640, 360);
        assertEquals("tuer_auf", s.getRuntime().getCurrentLabel());
        assertEquals("Die Tuer.", s.getRuntime().getActiveDialogue().interpolatedText());
        frames(s, 30, AHEAD);
        assertEquals(z, node(s, "player").position().z, "im Dialog wird nicht gelaufen");
        assertTrue(s.rollback());
        assertEquals(ScriptRuntime.Status.EXPLORING, s.getRuntime().getStatus());
        assertEquals(z, node(s, "player").position().z, 0.001f);
        frames(s, 10, AHEAD);
        assertTrue(node(s, "player").position().z < z);
    }

    @Test
    void interactKeyNeedsReach() throws IOException {
        ScriptSession s = start("", "spawn3d t tuer at 0 0 1\nexplore3d");
        press(s);
        assertEquals(ScriptRuntime.Status.EXPLORING, s.getRuntime().getStatus(), "zu weit weg");
        frames(s, 60, AHEAD);
        press(s);
        assertEquals("tuer_auf", s.getRuntime().getCurrentLabel());
    }

    @Test
    void zoneFiresOnceOnEnteringAlsoAfterLoading() throws IOException {
        String body = "zone3d z1 at 0 0 3 size 2 2 1 jump zone_da\nexplore3d";
        ScriptSession s = start("", body);
        frames(s, 40, AHEAD);
        assertEquals("zone_da", s.getRuntime().getCurrentLabel());
        s.advance();
        assertEquals(ScriptRuntime.Status.EXPLORING, s.getRuntime().getStatus());
        s.saveToSlot("s", "t", 0, 0, null);
        ScriptSession loaded = start("", body);
        loaded.loadFromSlot("s");
        frames(loaded, 2, Stage3DInput.NONE);
        assertEquals(ScriptRuntime.Status.EXPLORING, loaded.getRuntime().getStatus(), "kein zweites Ausloesen");
    }

    @Test
    void togetherRunsScriptWhileWalkingAndMenusStopEverything() throws IOException {
        ScriptSession s = start("config:\n    world3d.flow = together\n\n", "explore3d\n\"redet\"");
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, s.getRuntime().getStatus());
        frames(s, 30, AHEAD);
        float z = node(s, "player").position().z;
        assertTrue(z < 5);
        s.getRuntime().setStage3dInput(AHEAD, true);
        s.update(1);
        assertEquals(z, node(s, "player").position().z, "Menue offen");
    }

    @Test
    void tapWalksAroundTheWall() throws IOException {
        ScriptSession s = start("", "spawn3d w wand at 0 0 2\nexplore3d");
        s.getRuntime().getStage3dSimulation().walkTo(0, -1);
        frames(s, 600, Stage3DInput.NONE);
        assertEquals(0f, node(s, "player").position().x, 0.15f);
        assertEquals(-1f, node(s, "player").position().z, 0.15f);
    }

    @Test
    void touchStickWalksAndSwipeLooks() throws IOException {
        ScriptSession s = start("", "explore3d");
        pointer(s, Phase.DOWN, 200, 600);
        pointer(s, Phase.MOVE, 200, 500);
        frames(s, 30, Stage3DInput.NONE);
        assertTrue(node(s, "player").position().z < 4, "Stick nach oben laeuft vorwaerts");
        pointer(s, Phase.UP, 200, 500);
        pointer(s, Phase.DOWN, 900, 300);
        pointer(s, Phase.MOVE, 1020, 300);
        pointer(s, Phase.UP, 1020, 300);
        assertEquals(-20f, stage(s).cameraYaw(), 0.01f);
    }

    @Test
    void debugCameraIsNeverSaved() throws IOException {
        ScriptSession s = start("", "spawn3d w wand at 0 0 1\nexplore3d");
        Stage3DSimulation sim = s.getRuntime().getStage3dSimulation();
        sim.setDebug(true);
        frames(s, 30, AHEAD);
        assertNotEquals(5f, stage(s).cameraPosition().z);
        assertEquals(5f, node(s, "player").position().z, "Figur steht, die Kamera fliegt");
        assertFalse(stage(s).debugBoxes().isEmpty());
        assertEquals(5f, s.getRuntime().snapshotExecution().stage3d().camera().z(), 0.001f);
        assertTrue(sim.vjavaLine().startsWith("camera3d move "));
        sim.setDebug(false);
        assertTrue(stage(s).debugBoxes().isEmpty());
        assertEquals(5f, stage(s).cameraPosition().z, 0.001f);
        assertTrue(sim.vjavaLine().startsWith("spawn3d punkt cube at 0.00 0.00 5.00"));
    }

    @Test
    void aModelUsedAsRoomIsNotOneSolidBox() throws IOException {
        // Zwei Waende links und rechts: als Kasten um das ganze Modell saesse die Figur fest.
        Files.writeString(dir.resolve("flur.obj"), """
                v -2 0 0
                v -2 0 8
                v -2 3 8
                v -2 3 0
                v 2 0 0
                v 2 0 8
                v 2 3 8
                v 2 3 0
                f 1 2 3
                f 1 3 4
                f 5 6 7
                f 5 7 8
                f 1 5 6
                f 1 6 2
                """);
        Files.writeString(dir.resolve("start.vjava"), """
                object3d haus:
                    mesh "flur.obj"

                label start:
                    scene3d haus
                    explore3d
                """);
        VJavaAst.ProjectAst ast = ProjectScanner.scan(dir);
        EngineAPI api = api();
        ScriptSession s = new ScriptSession(ast, api,
                new SceneController(new SceneGraph(), null, api.getLogger(), dir, false), dir.resolve("saves"));
        s.start("start");
        frames(s, 60, AHEAD);
        assertEquals(2f, node(s, "player").position().z, 0.01f);
        frames(s, 120, Stage3DInput.move(0, 1));
        assertEquals(1.7f, node(s, "player").position().x, 0.01f, "die Wand haelt");
        assertEquals(0f, node(s, "player").position().y, 0.001f, "auf dem Boden des Modells");
    }

    @Test
    void meshCollisionFollowsTriangles() throws IOException {
        // Ein Torbogen: zwei Pfosten aus Dreiecken, in der Mitte frei. Als Kasten waere er zu.
        Files.writeString(dir.resolve("bogen.obj"), """
                v -2 0 0
                v -0.6 0 0
                v -0.6 2 0
                v -2 2 0
                v 0.6 0 0
                v 2 0 0
                v 2 2 0
                v 0.6 2 0
                f 1 2 3
                f 1 3 4
                f 5 6 7
                f 5 7 8
                """);
        String body = "spawn3d g \"bogen.obj\" at 0 0 3\nexplore3d";
        ScriptSession boxes = start("", body);
        frames(boxes, 90, AHEAD);
        assertTrue(node(boxes, "player").position().z > 3, "Kasten sperrt den Durchgang");
        ScriptSession exact = start("config:\n    world3d.collision = mesh\n\n", body);
        frames(exact, 90, AHEAD);
        assertTrue(node(exact, "player").position().z < 1, "durch die Mitte");
        ScriptSession side = start("config:\n    world3d.collision = mesh\n\n", body);
        frames(side, 30, Stage3DInput.move(0, 1));
        frames(side, 90, AHEAD);
        assertEquals(3.3f, node(side, "player").position().z, 0.01f, "der Pfosten haelt");
    }

    @Test
    void oldSaveWithoutWorldLoads() throws IOException {
        ScriptSession s = start("", "explore3d");
        Stage3DSnapshot now = s.getRuntime().snapshotExecution().stage3d();
        s.getRuntime().getStage3dSimulation().restore(null);
        assertFalse(s.getRuntime().getStage3dSimulation().exploring());
        assertNull(now.with(now.camera(), null).world());
    }

    @Test
    void settingsAreChecked() {
        assertThrows(RuntimeException.class, () -> start("config:\n    world3d.camera = fisch\n\n", "explore3d"));
        assertThrows(RuntimeException.class, () -> project("", "explore3d sideways"));
        assertThrows(RuntimeException.class, () -> project("", "zone3d z at 0 0 0 jump x"));
    }

    @Test
    void linterAcceptsAWalkableProjectAndReportsBadTargets() {
        var good = VJavaLinter.lint(project("config:\n    world3d.physics = on\n\n", """
                spawn3d t tuer at 0 0 1
                zone3d z at 0 0 3 size 1 1 1 jump zone_da
                zone3d z off
                explore3d third"""));
        assertEquals(List.of(), good.issues(), good.issues().toString());
        var bad = VJavaLinter.lint(project("config:\n    world3d.camera = fisch\n\n",
                "zone3d z at 0 0 3 size 1 1 1 jump nirgends\nexplore3d"));
        assertTrue(bad.issues().stream().anyMatch(i -> i.code().equals("INVALID_WORLD3D_SETTING")));
        assertTrue(bad.issues().stream().anyMatch(i -> i.code().equals("MISSING_TRIGGER_TARGET")));
    }

    private static void pointer(ScriptSession s, Phase phase, float x, float y) {
        frames(s, 1, new Stage3DInput(0, 0, 0, 0, 0, false, List.of(new Stage3DInput.Pointer(0, phase, x, y)),
                1280, 720));
    }

    private static void click(ScriptSession s, float x, float y) {
        pointer(s, Phase.DOWN, x, y);
        pointer(s, Phase.UP, x, y);
    }

    private static void press(ScriptSession s) {
        frames(s, 1, new Stage3DInput(0, 0, 0, 0, 0, true, List.of(), 1280, 720));
    }
}
