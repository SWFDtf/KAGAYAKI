package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.LqaInspectorOverlay;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.TextButton;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2698}: Überfahren und Klicken führt vom Button zur Übersetzungszeile im Studio. */
class Chapter9LqaInspectorTest {

    @Test
    void aClickOnAButtonOpensItsTranslationLineInTheStudio(@TempDir Path dir) throws Exception {
        Path root = ProjectTemplateGenerator.generate(dir.resolve("p"), "S", "2D",
                ProjectTemplateGenerator.TemplateType.STARTER);
        Files.createDirectories(root.resolve("tl/de"));
        Files.writeString(root.resolve("tl/de/ui.vjava"),
                "translate de strings:\n    old \"Continue\"\n    new \"Weiter\"\n");

        TextButton button = new TextButton("Weiter", () -> { });
        Fixed canvas = new Fixed();
        canvas.addChildAt(button, 100, 200, 240, 48);
        Screen menu = new Screen("menu");
        menu.setRoot(canvas);
        menu.layout(1920, 1080);
        LqaInspectorOverlay overlay = new LqaInspectorOverlay(root);
        overlay.inspect(List.of(menu), "de", "en", null);

        LqaInspectorOverlay.Hit hit = overlay.hits().get(0);
        assertEquals("tl/de/ui.vjava", hit.file());
        assertEquals(3, hit.line());
        assertEquals("übersetzt", hit.status());
        assertTrue(hit.fill() > 0 && hit.fill() < 100, hit.label());
        assertTrue(overlay.jumpAt(hit.x() + 4, hit.y() + 4));

        StudioWindowController studio = new StudioWindowController();
        studio.init(new EngineAPI(EngineConfig.builder().projectDir(root).headless(true).build()), 0L, 0L);
        try {
            studio.pollStudioGoto();
            assertEquals(root.resolve("tl/de/ui.vjava").toRealPath(), ((Path) field(studio, "activeEditorFile"))
                    .toRealPath());
            assertEquals(3, field(studio, "activeEditorLine"));
        } finally {
            studio.dispose();
        }
    }

    private static Object field(Object target, String name) throws ReflectiveOperationException {
        Field field = StudioWindowController.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }
}
