package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Vererbbare Plattformprofile ({@code #5584}): {@code steamdeck} erbt von {@code linux}. */
class PlatformProfileResolverTest {

    private static void profile(Path root, String name, String text) throws IOException {
        Path dir = root.resolve(PlatformProfileResolver.PROFILE_DIR);
        Files.createDirectories(dir);
        Files.writeString(dir.resolve(name + ".toml"), text, StandardCharsets.UTF_8);
    }

    @Test
    void steamdeckInheritsFromLinuxAndOverridesOnlyResolutionAndFont(@TempDir Path root) throws IOException {
        profile(root, "linux", "# Basis\nresolution = \"1920x1080\"\nfont = \"Sans\"\nvsync = \"on\"\n");
        profile(root, "steamdeck", "extends = \"linux\"\nresolution = \"1280x800\"\nfont = \"Serif\"\n");
        PlatformProfileResolver resolver = new PlatformProfileResolver(root);

        Map<String, String> steamdeck = resolver.resolve("steamdeck");

        assertEquals(Map.of("resolution", "1280x800", "font", "Serif", "vsync", "on"), steamdeck);
        assertEquals(Map.of("resolution", "1920x1080", "font", "Sans", "vsync", "on"), resolver.resolve("linux"));
    }

    @Test
    void rejectsInheritanceCycles(@TempDir Path root) throws IOException {
        profile(root, "a", "extends = \"b\"\n");
        profile(root, "b", "extends = \"a\"\n");
        IOException ex = assertThrows(IOException.class, () -> new PlatformProfileResolver(root).resolve("a"));
        assertTrue(ex.getMessage().startsWith("Zyklus in extends"), ex.getMessage());
    }

    @Test
    void rejectsMissingBaseProfileAndInvalidLines(@TempDir Path root) throws IOException {
        profile(root, "orphan", "extends = \"gone\"\n");
        profile(root, "broken", "resolution 1280x800\n");
        PlatformProfileResolver resolver = new PlatformProfileResolver(root);
        assertThrows(IOException.class, () -> resolver.resolve("orphan"));
        assertThrows(IOException.class, () -> resolver.resolve("broken"));
        assertThrows(IOException.class, () -> resolver.resolve("../etc"));
    }
}
