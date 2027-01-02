package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2748}: Namens-Tab wechselt unter Arabisch die Seite. */
class Chapter9MirroredTextboxTest {

    @TempDir
    Path dir;

    @Test
    void theNameTabMovesRightUnderArabicWithoutCoveringTheText() throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "define l = Character(\"Lena\")\n\nlabel start:\n"
                + "    l \"Hallo.\"\n    return\n");
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        ScreenManager screens = new ScreenManager();
        AdvDialogueScreen adv = new AdvDialogueScreen(session, screens);
        screens.registerScreen(adv);
        session.start("start");
        adv.syncFromRuntime(true);
        adv.layout(1920, 1080);
        float left = adv.getSpeakerNameWidget().getBounds().x();

        adv.setLayoutDirection(UiLayoutDirection.forLanguage("ar"));
        adv.layout(1920, 1080);

        Rect2f name = adv.getSpeakerNameWidget().getBounds();
        Rect2f text = adv.getDialogueTextWidget().getBounds();
        assertTrue(name.x() > left && name.centerX() > 960, name + " statt links bei " + left);
        assertTrue(name.bottom() <= text.y() + 1 || text.bottom() <= name.y() + 1, name + " / " + text);
    }
}
