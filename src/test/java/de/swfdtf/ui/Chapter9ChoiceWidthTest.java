package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2799}: Breite der Auswahlknöpfe je Sprache. */
class Chapter9ChoiceWidthTest {

    @TempDir
    Path dir;

    private float width(String language) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), """
                config:
                    choiceWidthScale.ru = 1.18

                label start:
                    menu:
                        "A":
                            return
                        "B":
                            return
                """);
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        session.getPreferencesState().setLanguage(language);
        session.start("start");
        ChoiceMenuScreen screen = new ChoiceMenuScreen(session);
        screen.syncFromRuntime(true);
        screen.layout(1920, 1080);
        return screen.getOptionButtons().get(0).getBounds().width();
    }

    @Test
    void russianGetsWiderButtons() throws IOException {
        assertEquals(850.0f, width("english"), 1.0f);
        assertEquals(1003.0f, width("ru"), 1.0f);
    }
}
