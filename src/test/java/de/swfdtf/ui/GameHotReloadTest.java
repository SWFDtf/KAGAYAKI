package de.swfdtf.ui;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Studio: eine gespeicherte {@code .java}-Datei laedt neu; ein Fehler laesst die alte Fassung laufen. */
class GameHotReloadTest {

    private static final String JAVA = """
            import de.swfdtf.game.*;

            public class Zaehler {
                @Save int stand;
                @VJava public void plus() { stand++; }
                @VJava public int stand() { return stand; }
                @VJava public String version() { return "alt"; }
                @Draw public void hud(GameCanvas c) { c.rect(0, 0, 10, 10, "#f00"); }
            }
            """;

    @TempDir
    Path root;

    private EngineApplication app;
    private GameRuntimeCoordinator game;
    private int writes;

    private void write(String source) throws IOException {
        Path file = root.resolve("Zaehler.java");
        Files.writeString(file, source);
        // Sicher ein neuer Zeitstempel, auch bei grober Aufloesung.
        Files.setLastModifiedTime(file, FileTime.fromMillis(System.currentTimeMillis() + 2000L * ++writes));
    }

    private void seconds(double seconds) {
        for (int i = 0; i < seconds * 60; i++) {
            app.stepOnce(1.0 / 60);
        }
    }

    private Object value(String expression) {
        return game.getSession().getRuntime().textValue(expression);
    }

    @Test
    void savingAJavaFileSwapsTheCode() throws IOException {
        write(JAVA);
        Files.writeString(root.resolve("script.vjava"),
                "@Java import {Zaehler}\nlabel start:\n    \"eins\"\n    \"zwei\"\n");
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STUDIO_DUAL_WINDOW).projectDir(root)
                .headless(true).build();
        app = new EngineApplication(config, null, new GameRuntimeCoordinator(true));
        try {
            app.initialize();
            game = (GameRuntimeCoordinator) app.getGameHost();
            seconds(0.1);
            game.getSession().start("start");
            game.getScreenManager().hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
            game.getSession().getRuntime().runExpression("Zaehler.plus()");
            seconds(3);
            assertEquals("alt", value("Zaehler.version()"));

            write(JAVA.replace("\"alt\"", "\"neu\"").replace("10, 10", "20, 20"));
            seconds(1.5);
            assertEquals("neu", value("Zaehler.version()"));
            assertEquals(1, value("Zaehler.stand()"), "@Save ueberlebt das Neuladen");
            GameDrawWidget surface = (GameDrawWidget) game.getScreenManager().getScreen("_game_draw").getRoot();
            assertEquals("Rect[x=0.0, y=0.0, w=20.0, h=20.0, color=#f00]",
                    surface.frame().commands().get(0).toString());

            write("kaputt {");
            seconds(1.5);
            assertEquals("neu", value("Zaehler.version()"), "Fehler: alte Fassung laeuft weiter");

            // Die Oberflaeche gehoert nach dem Neuladen zur neuen Sitzung.
            for (int action : new int[] {GLFW.GLFW_PRESS, GLFW.GLFW_RELEASE}) {
                app.getApi().getInput().onKey(GLFW.GLFW_KEY_SPACE, 0, action, 0);
                seconds(0.1);
            }
            assertEquals("zwei", game.getSession().getRuntime().getActiveDialogue().interpolatedText());
        } finally {
            app.close();
        }
    }
}
