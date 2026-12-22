package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #5504}: asynchrone Sicht auf die Zwischenablage (Sonderzeichen bleiben erhalten). */
class ClipboardServiceTest {

    @Test
    void copyThenPasteKeepsSpecialCharacters() {
        ClipboardService service = new ClipboardService(new InMemoryPlatformClipboard(), Runnable::run);
        String text = "e \"Grüße – 漢字 🎮\" \\ \t\r\n";
        service.copy(text).join();
        assertEquals(Optional.of(text), service.paste().join());
    }
}
