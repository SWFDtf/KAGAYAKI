package de.swfdtf.ui;

import de.swfdtf.audio.TextToSpeechService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2703}: Klartextstrom für Dialog- und Fokuswechsel. */
class Chapter9AccessibilitySinkTest {

    @Test
    void linesAndFocusChangesReachTheSinkWithoutControlTags() {
        TextToSpeechService tts = new TextToSpeechService();
        tts.setOsCommandExecutionEnabled(false);
        List<String> events = new ArrayList<>();
        tts.setAccessibilitySink(events::add);

        tts.publish("{color=#fff}Grüße{/color}{w} 世界");
        ScreenManager screens = new ScreenManager();
        screens.setFocusNarrator(new FocusSpeechNarrator(screens, tts::speak));
        TextButton start = new TextButton("Start", () -> { });
        Screen screen = new Screen("menu");
        screen.setRoot(start);
        screens.showScreen(screen);
        screens.requestFocus(start);
        tts.dispose();

        assertEquals("Grüße 世界", events.get(0));
        assertEquals("Schaltfläche: Start", events.get(events.size() - 1));
    }
}
