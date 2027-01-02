package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2701}: 140 % Schriftgröße wächst die Optionen sofort mit, nichts wird abgeschnitten. */
class Chapter9ChoiceReflowTest {

    private static void assertNothingClipped(ChoiceMenuScreen menu, FontManager fonts) {
        for (TextButton button : menu.getOptionButtons()) {
            float text = StyledTextLayout.layout(TextTagParser.parse(button.getText()), fonts,
                    button.getContentBounds().width(), button.getFontSize(), 1.1f, "#ffffff", false).getTotalHeight();
            assertTrue(text <= button.getContentBounds().height() + 0.5f,
                    button.getText() + ": " + text + " > " + button.getContentBounds().height());
        }
    }

    @Test
    void optionsGrowAndScrollWhenTheTextGetsBigger(@TempDir Path dir) throws IOException {
        StringBuilder script = new StringBuilder("label start:\n    menu:\n");
        for (int i = 0; i < 12; i++) {
            script.append("        \"Option ").append(i)
                    .append(": ein ziemlich langer Antworttext, der bei großer Schrift umbrechen muss\":\n")
                    .append("            return\n");
        }
        Files.writeString(dir.resolve("main.vjava"), script);
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        session.start("start");
        try (FontManager fonts = new FontManager()) {
            ChoiceMenuScreen menu = new ChoiceMenuScreen(session);
            menu.setVisible(true);
            menu.setFontManager(fonts);
            menu.layout(1920, 1080);
            float before = menu.getOptionButtons().get(0).getBounds().height();
            assertNothingClipped(menu, fonts);

            fonts.setGlobalTextScale(1.4f);
            menu.update(0.016);
            menu.layout(1920, 1080);

            assertTrue(menu.getOptionButtons().get(0).getBounds().height() > before);
            assertNothingClipped(menu, fonts);
            assertTrue(menu.optionsViewport().getMaxScrollY() > 0.0f);
        }
    }
}
