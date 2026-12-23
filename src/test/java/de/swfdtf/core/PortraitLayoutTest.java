package de.swfdtf.core;

import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.AdvDialogueScreen;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** #5592: Wechsel ins Hochformat mitten in einer Dialogzeile. */
class PortraitLayoutTest {

    @Test
    void switchingToPortraitMovesTextboxAndKeepsDialogueState(@TempDir Path project) throws IOException {
        Files.writeString(project.resolve("main.vjava"), """
                label start:
                    "Erste Zeile mit genügend Text für die Schreibmaschine."
                    "Zweite Zeile."
                """);
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(project)
                .headless(true)
                .smokeTest(false)
                .build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.initialize();
            GameRuntimeCoordinator host = (GameRuntimeCoordinator) app.getGameHost();
            ScriptSession session = host.getSession();
            session.start("start");
            AdvDialogueScreen screen = host.getAdvScreen();
            screen.syncFromRuntime(true);
            screen.update(0.25);
            ScriptRuntime.DialoguePrompt prompt = session.getRuntime().getActiveDialogue();
            int visible = screen.getVisibleCharCount();
            Rect2f landscape = screen.getDialogueBoxBounds();

            app.setOrientation(ScreenOrientation.PORTRAIT);

            PortraitLayout layout = PortraitLayout.of(1920, 1080);
            assertEquals(layout.textbox(), screen.getDialogueBoxBounds());
            assertTrue(layout.stage().bottom() < layout.textbox().y());
            assertTrue(layout.textbox().right() <= 1080.0f && layout.textbox().bottom() <= 1920.0f);
            assertEquals(prompt, session.getRuntime().getActiveDialogue());
            assertEquals(visible, screen.getVisibleCharCount());
            screen.handlePrimaryAdvance();
            screen.handlePrimaryAdvance();
            assertEquals("Zweite Zeile.", session.getRuntime().getActiveDialogue().interpolatedText());

            app.setOrientation(ScreenOrientation.LANDSCAPE);
            assertEquals(landscape, screen.getDialogueBoxBounds());
        }
    }
}
