package de.swfdtf.ui;

import de.swfdtf.state.CodexGlossaryManager;
import de.swfdtf.state.PersistentState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2797}: Aussprache im Codex. */
class Chapter9PronunciationChipTest {

    @Test
    void theChipFollowsTheLanguageAndHidesWithoutAClip() {
        CodexGlossaryManager codex = new CodexGlossaryManager(new PersistentState());
        codex.register(new CodexGlossaryManager.CodexEntry("lyra", "Lyra", "Personen", "s", "t"));
        codex.unlock("lyra");
        CodexScreen screen = new CodexScreen(codex, new ScreenManager());
        AtomicReference<String> language = new AtomicReference<>("de");
        List<String> played = new ArrayList<>();
        screen.setPronunciation(id -> language.get().equals("pl") ? null : language.get() + "/" + id + ".ogg",
                played::add);

        screen.openEntry("lyra");
        screen.pronunciationChip().click();
        language.set("ja");
        screen.refreshEntries();
        screen.pronunciationChip().click();

        assertEquals(List.of("de/lyra.ogg", "ja/lyra.ogg"), played);
        assertTrue(screen.pronunciationChip().isVisible());
        language.set("pl");
        screen.refreshEntries();
        assertFalse(screen.pronunciationChip().isVisible());
    }
}
