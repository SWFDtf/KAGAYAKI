package de.swfdtf.ui;

import de.swfdtf.audio.AudioRuntimeServices.LocalizedVoiceResolver;
import de.swfdtf.audio.AudioRuntimeServices.LocalizedVoiceResolver.Dub;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2691}: Vertonung je Sprache mit Rückfall auf das Original und Untertiteln. */
class Chapter9VoiceDubTest {

    @Test
    void aMissingDubPlaysTheOriginalAndShowsTheTextForThatLine(@TempDir Path dir) throws IOException {
        Files.createDirectories(dir.resolve("assets/audio/vo/ja"));
        Files.createDirectories(dir.resolve("assets/audio/vo/de"));
        Files.write(dir.resolve("assets/audio/vo/ja/ch1_04.ogg"), new byte[1]);
        Files.write(dir.resolve("assets/audio/vo/ja/ch1_05.ogg"), new byte[1]);
        Files.write(dir.resolve("assets/audio/vo/de/ch1_05.ogg"), new byte[1]);
        Files.writeString(dir.resolve("main.vjava"), "config:\n    voiceLanguage = \"ja\"\n"
                + "label start:\n    voice \"vo/de/ch1_04.ogg\"\n    \"Eins\"\n"
                + "    voice \"ch1_05.ogg\"\n    \"Zwei\"\n    return\n");

        assertEquals(new Dub("assets/audio/vo/ja/ch1_04.ogg", true),
                LocalizedVoiceResolver.resolveDub(dir, "ch1_04.ogg", "de", "ja"));
        assertEquals(new Dub("assets/audio/vo/de/ch1_05.ogg", false),
                LocalizedVoiceResolver.resolveDub(dir, "ch1_05.ogg", "de", "ja"));

        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        session.getLocalizationManager().setLanguage("de");
        session.getPreferencesState().setVoiceSubtitles(false);
        session.start("start");
        AdvDialogueScreen adv = new AdvDialogueScreen(session, new ScreenManager());
        adv.syncFromRuntime(true);
        assertTrue(adv.getDialogueTextWidget().isVisible(), "ch1_04 hat keinen deutschen Dub");

        session.advance();
        adv.syncFromRuntime(true);
        assertFalse(adv.getDialogueTextWidget().isVisible(), "ch1_05 ist vertont");
    }
}
