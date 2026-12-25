package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code @OnZone}, {@code @OnClick}, {@code @OnSave}, die 3D-Schnittstelle und der Linter. */
class GameCodeStageTest {

    @TempDir
    Path dir;

    private void write(String path, String content) throws IOException {
        Files.writeString(dir.resolve(path), content, StandardCharsets.UTF_8);
    }

    @Test
    void zonesClicksSavingAndStage() throws IOException {
        write("s.vjava", """
                @Java import {Welt}

                object3d boden:
                    plane 40 40

                object3d kiste:
                    box 1 1 1

                label start:
                    scene3d empty
                    spawn3d boden boden at 0 0 0
                    Welt.bauen()
                    $ ergebnis = await Welt.warten()
                    explore3d

                label flur:
                    "Flur"
                """);
        write("Welt.java", """
                import de.swfdtf.game.*;

                public class Welt {
                    Game game;
                    @Save int zonen;
                    @Save int klicks;
                    @Save int gespeichert;
                    @VJava public void bauen() {
                        game.stage3d().spawn("kiste", "truhe", 0, 0, 0);
                        game.stage3d().move("truhe", 1, 0, 2);
                    }
                    @VJava public int warten() { return 3; }
                    @VJava public double truheX() { return game.stage3d().position("truhe")[0]; }
                    @VJava public String stand() { return zonen + " " + klicks + " " + gespeichert; }
                    @OnZone("mitte") void rein() { zonen++; }
                    @OnClick("truhe") void auf() { klicks++; }
                    @OnSave void vorher() { gespeichert++; }
                }
                """);
        EngineAPI api = new EngineAPI(EngineConfig.builder().headless(true).build());
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir), api);
        session.start();
        session.update(Stage3DSimulation.STEP);
        assertEquals(3, session.getStateStore().get("ergebnis"));
        assertEquals(1.0, ConditionEvaluator.evaluate("Welt.truheX()", session.getStateStore(), null));

        Stage3DSimulation simulation = session.getRuntime().getStage3dSimulation();
        simulation.zone(new de.swfdtf.graphics.stage3d.Stage3DSnapshot.Zone("mitte", 0, 0, 0, 100, 10, 100, "flur"));
        session.update(Stage3DSimulation.STEP);
        assertEquals("Flur", session.getRuntime().getActiveDialogue().interpolatedText());
        session.getRuntime().clickObject("truhe");
        session.saveToSlot("a", "a", 0, 0, null);
        assertEquals("1 1 1", ConditionEvaluator.evaluate("Welt.stand()", session.getStateStore(), null));

        assertEquals(0, VJavaLinter.lint(dir).errorCount());
    }
}
