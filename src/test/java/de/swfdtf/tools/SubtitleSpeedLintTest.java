package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SubtitleSpeedLintTest {

    @Test
    void warnsOnlyWhenTheVoiceClipIsTooShortForTheText(@TempDir Path dir) throws IOException {
        Files.write(dir.resolve("short.wav"), AudioDecoder.encodeWav(new short[8000], 1, 8000));
        Files.write(dir.resolve("long.wav"), AudioDecoder.encodeWav(new short[80_000], 1, 8000));
        Files.writeString(dir.resolve("main.vjava"), """
                label start:
                    voice "short.wav"
                    "Diese Zeile ist viel zu lang, um sie in einer Sekunde zu lesen."
                    voice "long.wav"
                    "Diese Zeile ist viel zu lang, um sie in einer Sekunde zu lesen."
                    "Ohne Sprachaufnahme wird die Lesegeschwindigkeit nicht geprüft."
                    return
                """);
        long warnings = VJavaLinter.lint(dir).issues().stream()
                .filter(i -> i.code().equals("SUBTITLE_CPS_EXCEEDED")).count();
        assertEquals(1, warnings);
    }
}
