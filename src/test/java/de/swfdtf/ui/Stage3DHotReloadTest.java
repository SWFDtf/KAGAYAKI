package de.swfdtf.ui;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineLogger;
import de.swfdtf.core.EngineMode;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Stage3DHotReloadTest {

    private static final String ROOM = """
            object3d kiste:
                box 1 1 1

            room3d huette:
                floor 4 4
                spawn3d k1 kiste at 1 0 0
            """;

    @Test
    @DisplayName("Studio: Fehler meldet Datei:Zeile und das Spiel laeuft weiter; repariert erscheint die Aenderung")
    void reloadsSavedDefinitions(@TempDir Path project) throws IOException {
        Files.writeString(project.resolve("project.vjava.json"), "{\"name\": \"hot\"}");
        Files.writeString(project.resolve("main.vjava"), "label start:\n    scene3d huette\n    \"eins\"\n");
        Path room = Files.writeString(project.resolve("raum.vjava"), ROOM);
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STUDIO_DUAL_WINDOW)
                .projectDir(project)
                .headless(true)
                .smokeTest(true)
                .build();
        try (EngineApplication app = new EngineApplication(config)) {
            app.initialize();
            GameRuntimeCoordinator game = (GameRuntimeCoordinator) app.getGameHost();
            ScriptSession session = game.getSession();
            session.start("start");

            Files.writeString(room, ROOM.replace("box 1 1 1", "box 1 1"));
            step(app);
            assertSame(session, game.getSession());
            assertTrue(app.getApi().getLogger().getRecentEntries(200).stream()
                    .filter(e -> e.level() == EngineLogger.Level.ERROR)
                    .anyMatch(e -> e.message().contains("raum.vjava") && e.message().contains("2")),
                    () -> app.getApi().getLogger().getRecentEntries(20).toString());
            assertEquals(1f, game.getSession().getRuntime().getStage3d().instance("k1").position().x);

            Files.writeString(room, ROOM.replace("at 1 0 0", "at 2.5 0 0"));
            step(app);
            assertEquals(2.5f, game.getSession().getRuntime().getStage3d().instance("k1").position().x);
        }
    }

    /** Gut eine halbe Sekunde Spielzeit plus ein Bild fuer die angeforderte Neuladung. */
    private static void step(EngineApplication app) {
        for (int frame = 0; frame < 40; frame++) {
            app.stepOnce(1.0 / 60.0);
        }
    }
}
