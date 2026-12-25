package de.swfdtf.web;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Spielstand und Rollback der 3D-Buehne im Web, ohne Browser. */
class WebStage3DSaveTest {

    private static final String SCRIPT = """
            config:
                world3d.physics = on

            object3d kiste:
                box 1 1 1
                dynamic true
                mass 2

            default zaehler = 0

            label start:
                scene3d empty
                sun3d direction 0 -1 0 color "#ff8800" strength 2 shadows off ambient "#101010"
                sky3d "#102030"
                fog3d "#405060" density 0.02
                light3d l at 1 2 3 color "#00ff00" strength 2 range 5
                spawn3d k kiste at 2 3 -4
                zone3d tor at 9 0 9 size 1 1 1 jump ende
                set3d k rotation 0 90 0 duration 5
                camera3d move 1 2 3 duration 4
                explore3d third

            label ende:
                "Ende"
            """;

    @TempDir
    Path project;

    private WebRollback create() throws IOException {
        Files.writeString(project.resolve("main.vjava"), SCRIPT);
        return new WebRollback(ProjectScanner.scan(project), new EngineAPI(EngineConfig.defaults()));
    }

    @Test
    void stageSurvivesTheSaveRoundTrip() throws IOException {
        ScriptRuntime runtime = create().runtime();
        runtime.start();
        runtime.setStage3dInput(Stage3DInput.move(1, 0), false);
        runtime.update(0.25);
        var before = runtime.toSavedPosition().stage3d();
        assertTrue(before.world().exploring());
        assertFalse(before.transitions().isEmpty());
        assertFalse(before.world().bodies().isEmpty());

        ScriptRuntime loaded = create().runtime();
        loaded.start();
        WebSaveCodec.decode(WebSaveCodec.encode(runtime), loaded);

        assertEquals(before, loaded.toSavedPosition().stage3d());
        assertEquals(ScriptRuntime.Status.EXPLORING, loaded.getStatus());
    }

    @Test
    void savesWithoutStageStillLoad() throws IOException {
        ScriptRuntime runtime = create().runtime();
        runtime.start();
        String old = WebSaveCodec.encode(runtime).lines().filter(line -> !line.startsWith("3d"))
                .reduce("", (all, line) -> all + line + "\n");

        WebSaveCodec.decode(old, runtime);

        assertFalse(runtime.getStage3d().active());
    }

    @Test
    void rollbackReturnsToTheLoadedLine() throws IOException {
        Files.writeString(project.resolve("main.vjava"), "label start:\n    \"eins\"\n    \"zwei\"\n");
        WebRollback rollback = new WebRollback(ProjectScanner.scan(project),
                new EngineAPI(EngineConfig.defaults()));
        ScriptRuntime runtime = rollback.runtime();
        runtime.start();
        String saved = WebSaveCodec.encode(runtime);
        WebSaveCodec.decode(saved, runtime);
        rollback.restart();
        runtime.advance();

        assertTrue(rollback.back());

        assertEquals("eins", runtime.getActiveDialogue().interpolatedText());
    }

    @Test
    void rollbackRestoresVariablesAndStage() throws IOException {
        Files.writeString(project.resolve("main.vjava"), """
                label start:
                    scene3d empty
                    spawn3d k cube at 0 0 -3
                    "eins"
                    $ zaehler = 5
                    set3d k position 2 0 -3
                    "zwei"
                """);
        WebRollback rollback = new WebRollback(ProjectScanner.scan(project),
                new EngineAPI(EngineConfig.defaults()));
        ScriptRuntime runtime = rollback.runtime();
        runtime.start();
        runtime.advance();
        assertEquals(2f, runtime.getStage3d().instance("k").position().x);

        assertTrue(rollback.back());

        assertEquals("eins", runtime.getActiveDialogue().interpolatedText());
        assertEquals(0f, runtime.getStage3d().instance("k").position().x);
        assertFalse(runtime.getStateStore().has("zaehler"));
        assertFalse(rollback.back());
    }
}
