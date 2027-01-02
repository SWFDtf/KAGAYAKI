package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2700}, {@code #2750}: Tategaki in Dialog und Verlauf. */
class Chapter9TategakiTest {

    private static ScriptSession session(Path dir) throws IOException {
        StringBuilder script = new StringBuilder("label start:\n");
        for (int i = 0; i < 80; i++) {
            script.append("    \"これは長い履歴の行です。\"\n");
        }
        Files.writeString(dir.resolve("main.vjava"), script + "    return\n");
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        session.start("start");
        return session;
    }

    @Test
    void thePreferenceChangesTheDialogueBoxWithTheNextSentence(@TempDir Path dir) throws IOException {
        ScriptSession session = session(dir);
        AdvDialogueScreen adv = new AdvDialogueScreen(session, new ScreenManager());
        session.getPreferencesState().setLanguage("ja");
        adv.syncFromRuntime(true);
        assertFalse(adv.getDialogueTextWidget().isVertical());

        session.getPreferencesState().setVerticalReading(true);
        session.advance();
        adv.syncFromRuntime(true);
        assertTrue(adv.getDialogueTextWidget().isVertical());

        session.getPreferencesState().setLanguage("de");
        session.advance();
        adv.syncFromRuntime(true);
        assertFalse(adv.getDialogueTextWidget().isVertical());
    }

    @Test
    void historyScrollsByWholeColumnsTowardsThePast(@TempDir Path dir) throws IOException {
        ScriptSession session = session(dir);
        for (int i = 0; i < 60; i++) {
            session.advance();
        }
        session.getPreferencesState().setLanguage("ja");
        session.getPreferencesState().setVerticalReading(true);
        HistoryLogScreen history = new HistoryLogScreen(session, new ScreenManager());
        history.refreshEntries();
        history.layout(1920, 1080);
        VerticalHistoryView view = history.verticalView();
        assertNotNull(view);
        view.visibleLayout(null, false);
        int newest = view.firstColumn();
        assertTrue(newest > 0, view.columnCount() + " Spalten");

        view.onMouseScroll(0, 0, 1.0);
        assertEquals(newest - 1, view.firstColumn());
        history.triggerKeyBindings(GLFW.GLFW_KEY_PAGE_DOWN, 0);
        assertEquals(newest, view.firstColumn());
    }
}
