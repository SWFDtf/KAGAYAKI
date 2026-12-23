package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft {@link PlayerProfileStore}: zwei Profile sehen jeweils nur ihre eigenen Spielstände ({@code #5598}).
 */
class PlayerProfileStoreTest {

    @TempDir
    Path tmp;

    @Test
    void twoProfilesSeeOnlyTheirOwnSaves() throws IOException {
        PlayerProfileStore profiles = new PlayerProfileStore(tmp.resolve("profiles"));
        profiles.createProfile("anna");
        profiles.createProfile("ben");

        ScopedSaveStore anna = profiles.savesOf("anna");
        ScopedSaveStore ben = profiles.savesOf("ben");
        anna.save("kapitel1", "anna".getBytes(StandardCharsets.UTF_8));
        ben.save("kapitel2", "ben".getBytes(StandardCharsets.UTF_8));

        assertEquals(List.of("kapitel1"), anna.slots());
        assertEquals(List.of("kapitel2"), ben.slots());
        assertNull(anna.load("kapitel2"), "Profil anna kennt den Stand von ben nicht");
        assertNull(ben.load("kapitel1"), "Profil ben kennt den Stand von anna nicht");
        assertArrayEquals("anna".getBytes(StandardCharsets.UTF_8), anna.load("kapitel1"));
    }

    @Test
    void listsProfilesSortedAndKeepsThemAfterReopening() throws IOException {
        Path root = tmp.resolve("profiles");
        PlayerProfileStore first = new PlayerProfileStore(root);
        first.createProfile("ben");
        first.createProfile("anna");
        first.createProfile("anna");

        PlayerProfileStore reopened = new PlayerProfileStore(root);
        assertEquals(List.of("anna", "ben"), reopened.profiles());
    }

    @Test
    void rejectsUnknownOrUnsafeProfileIds() throws IOException {
        PlayerProfileStore profiles = new PlayerProfileStore(tmp.resolve("profiles"));
        profiles.createProfile("anna");

        assertThrows(IllegalArgumentException.class, () -> profiles.savesOf("nobody"));
        assertThrows(IllegalArgumentException.class, () -> profiles.createProfile("../escape"));
        assertThrows(IllegalArgumentException.class, () -> profiles.createProfile(null));
    }
}
