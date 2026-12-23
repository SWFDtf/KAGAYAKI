package de.swfdtf.platform;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link ReadOnlyMediaRedirect} gegen echte Verzeichnisse mit Schreibschutz ({@code #5597}).
 */
class ReadOnlyMediaRedirectTest {

    @TempDir
    Path tmp;

    @Test
    void keepsWritableAppDirectory() throws IOException {
        Path app = Files.createDirectories(tmp.resolve("game"));
        Path user = tmp.resolve("user");

        assertEquals(app, ReadOnlyMediaRedirect.resolve(app, user));
        assertTrue(Files.notExists(user), "Ausweichverzeichnis wird nur bei Bedarf angelegt");
    }

    @Test
    void savesSurviveWhenStartedFromReadOnlyMedia() throws IOException {
        Path media = Files.createDirectories(tmp.resolve("media"));
        Path user = tmp.resolve("user");
        Assumptions.assumeTrue(media.toFile().setWritable(false), "Schreibschutz nicht setzbar");
        try {
            Assumptions.assumeFalse(Files.isWritable(media), "Prozess darf trotz Schreibschutz schreiben (root)");

            Path filesDir = ReadOnlyMediaRedirect.resolve(media, user);
            ScopedSaveStore saves = new ScopedSaveStore(filesDir);
            byte[] data = "stand-1".getBytes(StandardCharsets.UTF_8);
            saves.save("slot1", data);

            assertArrayEquals(data, new ScopedSaveStore(user).load("slot1"));
            assertEquals(1, saves.slots().size());
        } finally {
            media.toFile().setWritable(true);
        }
    }
}
