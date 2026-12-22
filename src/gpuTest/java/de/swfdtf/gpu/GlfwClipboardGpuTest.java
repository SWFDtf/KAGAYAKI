package de.swfdtf.gpu;

import de.swfdtf.platform.ClipboardService;
import de.swfdtf.platform.GlfwPlatformClipboard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code #5504} (Desktop-Teil): Sonderzeichen über die echte System-Zwischenablage. Nur auf ausdrücklichen Wunsch,
 * weil der Test die Zwischenablage überschreibt (Text wird zurückgeschrieben, andere Formate gehen verloren).
 */
@EnabledIfEnvironmentVariable(named = "KAGAYAKI_CLIPBOARD_TEST", matches = "true")
class GlfwClipboardGpuTest {

    @Test
    void specialCharactersSurviveTheSystemClipboard() {
        try (GlTestContext gl = GlTestContext.create(16, 16)) {
            GlfwPlatformClipboard clipboard = new GlfwPlatformClipboard(0L);
            Optional<String> previous = clipboard.getText();
            try {
                ClipboardService service = new ClipboardService(clipboard, Runnable::run);
                String text = "e \"Grüße – 漢字 🎮\" \\ \t";
                service.copy(text).join();
                assertEquals(Optional.of(text), service.paste().join());
            } finally {
                previous.ifPresent(clipboard::setText);
            }
        }
    }
}
