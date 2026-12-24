package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.stage3d.Object3D;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Stage3DScriptTest {

    private static final String OBJECTS = """
            object3d sarg:
                mesh "modelle/sarg.glb"
                texture "holz.png"
                color "#ffffff"   # Kommentar
                repeat 2
                scale 1.2
                solid true
                dynamic false
                mass 3
                animation "idle"
                on_click jump ansehen

            object3d kiste:
                box 1 2 3

            object3d saeule:
                cylinder 1 4
            """;

    private static final String ROOM = """
            room3d huette:
                floor 10 8 texture "dielen.png"
                light3d lampe at 0 2.5 0 color "#ffcc88" strength 2 range 6
                sun3d direction 0 -1 0 strength 0.5 shadows off ambient "#101010"
                sky3d "#000022"
                spawn3d s1 sarg at 0 0 -2
                set3d s1 rotation 0 90 0
            """;

    private static final String MAIN = """
            default hoehe = 1.5

            label start:
                scene3d huette
                spawn3d k1 kiste at hoehe (hoehe * 2) -1
                spawn3d deko "modelle/deko.glb" at 0 0 0
                "eins"
                set3d k1 position 4 0 0 duration 1
                set3d k1 color "#000000" duration 1
                camera3d move 0 2 8 duration 0.6
                camera3d look_at 0 2 0 duration 0.6
                fog3d "#1a2840" density 0.03
                bloom3d on
                "zwei"
                $ s1.y = 1.0
                $ s1.scale += 0.5
                $ s1.visible = false
                if s1.position.y == 1.0 && !s1.visible:
                    "Sarg oben [s1.y]"
                "drei"
                despawn3d s1
                light3d lampe off
                hide3d
                "ende"

            label ansehen:
                "nah"
            """;

    @TempDir
    Path dir;

    private VJavaAst.ProjectAst project(String main) throws IOException {
        Files.createDirectories(dir.resolve("obj"));
        Files.createDirectories(dir.resolve("assets/modelle"));
        Files.writeString(dir.resolve("obj/objekte.vjava"), OBJECTS);
        Files.writeString(dir.resolve("raum.vjava"), ROOM);
        Files.writeString(dir.resolve("main.vjava"), main);
        return ProjectScanner.scan(dir);
    }

    private ScriptSession session(VJavaAst.ProjectAst project) throws IOException {
        ScriptSession session = new ScriptSession(project, new EngineAPI(EngineConfig.defaults()),
                new de.swfdtf.graphics.SceneController(new de.swfdtf.graphics.SceneGraph(), null,
                        new EngineAPI(EngineConfig.defaults()).getLogger(), dir, false),
                dir.resolve("saves"));
        return session;
    }

    @Test
    @DisplayName("Definitionen aus beliebigen Dateien, Raum, Variablen als Werte, Aendern und Lesen")
    void runsStatements() throws IOException {
        ScriptRuntime runtime = new ScriptRuntime(project(MAIN));
        runtime.start();
        Stage3D stage = runtime.getStage3d();

        Object3D sarg = stage.object("sarg");
        assertEquals(Object3D.Shape.MESH, sarg.shape());
        assertEquals("#ffffff", sarg.colorHex());
        assertEquals("ansehen", sarg.onClickLabel());
        assertEquals(3, sarg.mass());
        assertEquals(4, stage.object("saeule").sizeY());
        assertTrue(stage.active());
        assertEquals("huette#floor", stage.instance("huette").object());
        assertEquals("idle", stage.instance("s1").animation());
        assertEquals(90, stage.instance("s1").rotation().y);
        assertEquals(1.5f, stage.instance("k1").position().x);
        assertEquals(3f, stage.instance("k1").position().y);
        assertNotNull(stage.object("modelle/deko.glb"));
        assertEquals("#ffcc88", stage.lights().get(0).colorHex());
        assertFalse(stage.sun().shadows());
        assertEquals("#101010", stage.ambientHex());
        assertEquals("#000022", stage.skyHex());

        runtime.advance();
        runtime.update(0.5);
        assertEquals(2.75f, stage.instance("k1").position().x, 1e-4);
        assertEquals("#808080", stage.instance("k1").colorHex());
        runtime.update(1.0);
        assertEquals(4f, stage.instance("k1").position().x);
        assertEquals("#000000", stage.instance("k1").colorHex());
        assertEquals(8f, stage.cameraPosition().z);
        assertEquals(0f, stage.cameraYaw(), 1e-3);
        assertEquals(0f, stage.cameraPitch(), 1e-3);
        assertEquals(0.03f, stage.fogDensity());
        assertTrue(stage.bloom());

        runtime.advance();
        assertEquals("Sarg oben 1.0", runtime.getActiveDialogue().interpolatedText());
        assertEquals(1.5f, stage.instance("s1").scale(), 1e-4);
        runtime.advance();
        runtime.advance();
        assertNull(stage.instance("s1"));
        assertTrue(stage.lights().isEmpty());
        assertFalse(stage.active());
    }

    @Test
    @DisplayName("Eingebaute Raeume wie im Demo-Kapitel 4, Modellpfad als Raum, neues Spiel leert")
    void builtinRoomsAndReset() throws IOException {
        ScriptRuntime runtime = new ScriptRuntime(project("""
                label start:
                    scene3d courtyard
                    fog3d "#1a2840" density 0.03 falloff 0.12
                    camera3d move 0 2 8 duration 0.6
                    camera3d look_at 0 1 0 duration 0.6
                    material3d courtyard tint "#dceeff" roughness 0.25 metallic 0.15
                    "eins"
                    scene3d "modelle/halle.glb"
                    spawn3d w "cube" at 3 0 0
                    "zwei"
                """));
        runtime.start();
        Stage3D stage = runtime.getStage3d();
        assertEquals("#dceeff", stage.instance("courtyard").colorHex());
        runtime.update(1);
        assertEquals(-7.125f, stage.cameraPitch(), 0.01);

        runtime.advance();
        assertNull(stage.instance("courtyard"));
        assertEquals(0f, stage.fogDensity());
        assertEquals(5f, stage.cameraPosition().z);
        assertNotNull(stage.instance("modelle/halle.glb"));
        assertNotNull(stage.instance("w"));

        runtime.start("start");
        assertNull(stage.instance("w"));
    }

    @Test
    @DisplayName("Neuladen baut den gezeigten Raum mit geaenderter Definition neu auf")
    void reloadRebuildsChangedRoom() throws IOException {
        String main = """
                label start:
                    scene3d huette
                    spawn3d k1 kiste at 1 0 0
                    "eins"
                """;
        ScriptRuntime before = new ScriptRuntime(project(main));
        before.start();
        Files.writeString(dir.resolve("raum.vjava"), ROOM.replace("at 0 0 -2", "at 3 0 -2")
                .replace("    light3d lampe at 0 2.5 0 color \"#ffcc88\" strength 2 range 6\n", ""));
        ScriptRuntime after = new ScriptRuntime(ProjectScanner.scan(dir));
        after.restoreExecution(before.snapshotExecution());
        Stage3D stage = after.getStage3d();
        stage.cameraPosition().set(9, 9, 9);
        assertEquals(0f, stage.instance("s1").position().x);

        after.reapplyRooms3d(before);
        assertEquals(3f, stage.instance("s1").position().x);
        assertEquals(1f, stage.instance("k1").position().x);
        assertTrue(stage.lights().isEmpty());
        assertEquals(9f, stage.cameraPosition().x);

        ScriptRuntime same = new ScriptRuntime(ProjectScanner.scan(dir));
        same.restoreExecution(after.snapshotExecution());
        same.getStage3d().instance("s1").position().x = 7;
        same.reapplyRooms3d(after);
        assertEquals(7f, same.getStage3d().instance("s1").position().x, "unveraenderter Raum bleibt");
    }

    @Test
    @DisplayName("Zwei Raeume mit gleicher id: nur der gezeigte wird neu aufgebaut, entfallener Nebel verschwindet")
    void reloadRebuildsOnlyTheShownRoom() throws IOException {
        String rooms = """
                room3d a:
                    floor 4 4
                    fog3d "#ff0000" density 0.5
                    spawn3d s1 cube at 1 0 0

                room3d b:
                    floor 9 9
                    spawn3d s1 sphere at 2 0 0
                """;
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    scene3d a\n    \"eins\"\n");
        Files.writeString(dir.resolve("raeume.vjava"), rooms);
        ScriptRuntime before = new ScriptRuntime(ProjectScanner.scan(dir));
        before.start();
        String edited = "# neu\n" + rooms.replace("    fog3d \"#ff0000\" density 0.5\n", "");
        Files.writeString(dir.resolve("raeume.vjava"), edited);
        ScriptRuntime after = new ScriptRuntime(ProjectScanner.scan(dir));
        after.restoreExecution(before.snapshotExecution());
        after.reapplyRooms3d(before);

        Stage3D stage = after.getStage3d();
        assertNull(stage.instance("b"));
        assertEquals("a#floor", stage.instance("a").object());
        assertEquals("cube", stage.instance("s1").object());
        assertEquals(1f, stage.instance("s1").position().x);
        assertEquals(0f, stage.fogDensity());
    }

    @Test
    @DisplayName("Die eingebaute Figur laesst sich im Skript platzieren, ohne Linter-Meldung")
    void placesBuiltinFigureFromScript() throws IOException {
        Files.writeString(dir.resolve("main.vjava"), """
                label start:
                    spawn3d held @figure at 1 0 0
                    set3d held animation "walk"
                    "eins"
                """);
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);
        assertTrue(VJavaLinter.lint(project).isClean(), () -> VJavaLinter.lint(project).toString());
        ScriptRuntime runtime = new ScriptRuntime(project);
        runtime.start();
        assertEquals("@figure", runtime.getStage3d().instance("held").object());
        assertEquals("walk", runtime.getStage3d().instance("held").animation());
    }

    @Test
    @DisplayName("Speichern mitten im Uebergang, Laden in neuer Sitzung; alter Stand ohne 3D laedt leer")
    void savesAndLoads() throws IOException {
        VJavaAst.ProjectAst project = project(MAIN);
        ScriptSession first = session(project);
        first.getRuntime().start();
        first.getRuntime().advance();
        first.getRuntime().update(0.5);
        first.saveToSlot("s", "t", 0, 0, null);

        ScriptSession second = session(project);
        second.loadFromSlot("s");
        Stage3D stage = second.getRuntime().getStage3d();
        assertEquals(2.75f, stage.instance("k1").position().x, 1e-4);
        assertNotNull(stage.object("modelle/deko.glb"));
        assertEquals("modelle/deko.glb", stage.instance("deko").object());
        assertEquals(1, stage.lights().size());
        second.getRuntime().update(1);
        assertEquals(4f, stage.instance("k1").position().x);
        assertEquals(8f, stage.cameraPosition().z);

        Path file;
        try (var files = Files.walk(dir.resolve("saves"))) {
            file = files.filter(p -> p.getFileName().toString().startsWith("s.")).findFirst().orElseThrow();
        }
        var old = new de.swfdtf.state.SaveSlotData.SavedScriptPosition("start", 3, List.of(), "WAITING_DIALOGUE",
                null, null, "eins", false, List.of(), null, null);
        assertNull(old.stage3d());
        assertTrue(Files.isRegularFile(file));
        second.getRuntime().restoreSavedPosition(old);
        assertTrue(stage.instances().isEmpty());
        assertFalse(stage.active());
    }

    @Test
    @DisplayName("Rollback setzt Buehne und s1.y zurueck")
    void rollsBack() throws IOException {
        ScriptSession session = session(project(MAIN));
        session.start();
        session.advance();
        session.getRuntime().update(2);
        session.advance();
        Stage3D stage = session.getRuntime().getStage3d();
        assertFalse(stage.instance("s1").visible());
        assertTrue(session.rollback());
        assertTrue(stage.instance("s1").visible());
        assertEquals(0f, stage.instance("s1").position().y);
        assertTrue(session.rollback());
        assertEquals(1.5f, stage.instance("k1").position().x);
        assertEquals("", stage.instance("k1").colorHex());
    }

    @Test
    @DisplayName("Fehler nennen Datei und Zeile")
    void errors() throws IOException {
        for (String bad : List.of("spawn3d x drache at 0 0 0", "scene3d nirgends", "set3d weg scale 2",
                "despawn3d weg", "material3d weg tint \"#ffffff\"", "light3d weg off",
                "spawn3d x kiste at unbekannt 0 0")) {
            ScriptRuntime runtime = new ScriptRuntime(project("label start:\n    " + bad + "\n"));
            var error = assertThrows(ScriptExecutionException.class, runtime::start, bad);
            assertTrue(error.getMessage().contains("main.vjava:2"), error.getMessage());
        }
        ScriptRuntime runtime = new ScriptRuntime(
                project("label start:\n    spawn3d x kiste at 0 0 0\n    $ x.weite = 1\n"));
        assertTrue(assertThrows(ScriptExecutionException.class, runtime::start).getMessage()
                .contains("main.vjava:3"));
        for (String bad : List.of("object3d a:\n    farbe \"#ffffff\"\n", "object3d a:\n    color \"rot\"\n",
                "room3d a:\n    jump b\n", "label a:\n    set3d x visible true duration 1\n",
                "label a:\n    spawn3d x at 0 0\n")) {
            var error = assertThrows(VJavaParseException.class,
                    () -> VJavaParser.parse(Path.of("kaputt.vjava"), bad), bad);
            assertTrue(error.getMessage().contains("kaputt.vjava:2"), error.getMessage());
        }
    }

    @Test
    @DisplayName("Linter meldet die 3D-Konstrukte nicht, echte Luecken schon")
    void lints() throws IOException {
        VJavaAst.ProjectAst project = project(MAIN);
        for (String asset : List.of("modelle/sarg.glb", "modelle/deko.glb", "holz.png", "dielen.png")) {
            Files.writeString(dir.resolve("assets").resolve(asset), "");
        }
        var report = VJavaLinter.lint(ProjectScanner.scan(dir));
        assertEquals(List.of(), report.issues(), report.issues().toString());
        assertNotNull(project);
    }

    @Test
    @DisplayName("$ id.y und Lesen ohne platziertes Objekt sind Fehler, keine stille Variable")
    void unplacedIds() throws IOException {
        for (String script : List.of("label start:\n    $ s9.y = 1\n    spawn3d s9 kiste at 0 0 0\n",
                "label start:\n    spawn3d s9 kiste at 0 0 0\n    despawn3d s9\n    $ s9.y = 1\n",
                "label start:\n    spawn3d s9 kiste at 0 0 0\n    despawn3d s9\n    if s9.visible:\n"
                        + "        \"x\"\n")) {
            ScriptRuntime runtime = new ScriptRuntime(project(script));
            var error = assertThrows(ScriptExecutionException.class, runtime::start, script);
            assertTrue(error.getMessage().contains("Unknown 3D id 's9'"), error.getMessage());
            assertTrue(error.getMessage().contains("main.vjava:"), error.getMessage());
            assertFalse(runtime.getStateStore().has("s9.y"));
        }
    }

    @Test
    @DisplayName("look_at dreht wie der Renderer: Ziel rechts (+X) ergibt Gierwinkel -90")
    void lookDirection() throws IOException {
        ScriptRuntime runtime = new ScriptRuntime(project(
                "label start:\n    camera3d move 0 0 0\n    camera3d look_at 1 0 0\n    \"a\"\n"));
        runtime.start();
        assertEquals(-90f, runtime.getStage3d().cameraYaw(), 1e-3);
    }

    @Test
    @DisplayName("Spielstand-JSON ohne stage3d laedt")
    void oldJson() {
        var gson = new com.google.gson.Gson();
        var old = gson.fromJson("{\"currentLabel\":\"start\",\"statementIndex\":0}",
                de.swfdtf.state.SaveSlotData.SavedScriptPosition.class);
        assertNull(old.stage3d());
    }
}
