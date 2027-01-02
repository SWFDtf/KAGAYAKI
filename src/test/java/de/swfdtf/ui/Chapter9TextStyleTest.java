package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.TextStylePreset;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2671}: Ein {@code textstyle}-Block in {@code styles.vjava} gestaltet die Dialogbox. */
class Chapter9TextStyleTest {

    private static TextStylePreset styleAfterLoading(Path dir) throws IOException {
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        session.start("start");
        AdvDialogueScreen adv = new AdvDialogueScreen(session, new ScreenManager());
        adv.syncFromRuntime(true);
        return adv.getDialogueTextWidget().getStylePreset();
    }

    @Test
    void changingTheStyleFileChangesTheDialogueBoxOnReload(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Hallo.\"\n    return\n");
        Path styles = Files.writeString(dir.resolve("styles.vjava"), "textstyle dialogue:\n"
                + "    shadow = \"2 2 #000000b0; 0 6 #00000060\"\n    outline = \"3 #101020\"\n"
                + "    glow = \"2 #ffd166\"\n    gradient = \"#ffffff #ff8800\"\n");

        TextStylePreset style = styleAfterLoading(dir);
        assertEquals(2, style.shadows().size());
        assertEquals(6.0f, style.shadows().get(1).dy());
        assertEquals(3.0f, style.outlineWidth());
        assertEquals(2, style.glowWidth());

        Files.writeString(styles, "textstyle dialogue:\n    outline = \"5 #ff0000\"\n");
        style = styleAfterLoading(dir);
        assertEquals(5.0f, style.outlineWidth());
        assertArrayEquals(new float[] {1.0f, 0.0f, 0.0f, 1.0f}, style.outlineColor());
        assertEquals(0, style.shadows().size());
    }
}
