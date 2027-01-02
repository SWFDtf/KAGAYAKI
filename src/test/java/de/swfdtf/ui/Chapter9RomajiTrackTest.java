package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.Romanizer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2767}: Lesespur in Lateinschrift. */
class Chapter9RomajiTrackTest {

    @TempDir
    Path dir;

    @Test
    void kanaAndHangulBecomeSeparatedLatinWords() {
        assertEquals("kyou wa ii tenki desu ne.", Romanizer.romanize("きょう は いい てんき です ね。"));
        assertEquals("gakkou e matcha, koohii kon'ya",
                Romanizer.romanize("がっこう へ まっちゃ、 コーヒー こんや"));
        assertEquals("annyeonghaseyo", Romanizer.romanize("안녕하세요"));
        assertEquals("", Romanizer.romanize("Nothing to do."));
    }

    @Test
    void choosingTheTrackInPreferencesShowsItUnderTheJapaneseLine() throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Hallo.\"\n    return\n\n"
                + "translate ja strings:\n    old \"Hallo.\"\n    new \"こんにちは せかい。\"\n");
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        session.getPreferencesState().setLanguage("ja");
        session.getLocalizationManager().setLanguage("ja");
        ScreenManager screens = new ScreenManager();
        PreferencesScreen preferences = new PreferencesScreen(session, screens);
        while (!"romaji".equals(session.getPreferencesState().getSecondSubtitleLanguage())) {
            preferences.cycleSecondSubtitle();
        }
        AdvDialogueScreen adv = new AdvDialogueScreen(session, screens);

        session.start("start");
        adv.syncFromRuntime(true);

        assertEquals("konnichiha sekai.", adv.getSecondSubtitleText().getText());
    }
}
