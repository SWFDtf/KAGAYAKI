package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.math.Vec2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** {@code #2784}: Textschatten folgt der Lichtrichtung. */
class Chapter9LightShadowTest {

    @Test
    void turningTheLightByHalfACircleInvertsTheOffset(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    return\n");
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        BubbleDialogueScreen screen = new BubbleDialogueScreen(session);
        assertNull(screen.lightShadow());

        session.getStateStore().set("scene_light_angle", 120);
        Vec2f before = screen.lightShadow();
        session.getStateStore().set("scene_light_angle", 300);
        Vec2f after = screen.lightShadow();

        assertEquals(-before.x(), after.x(), 1e-4f);
        assertEquals(-before.y(), after.y(), 1e-4f);
    }
}
