package de.swfdtf.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5380}: Jede Engine-Dateiendung hat ein eigenes Icon mit eindeutiger ID, das im
 * VSCode-Icon-Theme auf dieses Icon zeigt. Die Anzeige in einem echten Editor ist hier nicht geprüft.
 */
class FileIconThemeTest {

    @TempDir
    Path dir;

    @Test
    void everyEngineExtensionHasAUniqueIcon() {
        Set<String> extensions = new HashSet<>();
        Set<String> ids = new HashSet<>();
        for (FileIconTheme.Icon icon : FileIconTheme.ENGINE_ICONS) {
            extensions.add(icon.extension());
            ids.add(icon.id());
        }

        assertEquals(Set.of("vjava", "kagshader", "kagvfx", "kagrec", "vpak", "ksav"), extensions);
        assertEquals(FileIconTheme.ENGINE_ICONS.size(), ids.size());
    }

    @Test
    void whiteLabelOnEachIconColorMeetsWcagAa() {
        for (FileIconTheme.Icon icon : FileIconTheme.ENGINE_ICONS) {
            double ratio = VJavaColorThemes.contrastRatio("#ffffff", icon.color());
            assertTrue(ratio >= VJavaColorThemes.WCAG_AA_NORMAL_TEXT, icon.extension() + " " + ratio);
        }
    }

    @Test
    void vsCodeIconThemeMapsEveryExtensionToItsDefinition() {
        JsonObject theme = JsonParser.parseString(FileIconTheme.toVsCodeIconTheme()).getAsJsonObject();
        JsonObject definitions = theme.getAsJsonObject("iconDefinitions");
        JsonObject extensions = theme.getAsJsonObject("fileExtensions");

        assertEquals(FileIconTheme.ENGINE_ICONS.size(), extensions.size());
        for (FileIconTheme.Icon icon : FileIconTheme.ENGINE_ICONS) {
            String id = extensions.get(icon.extension()).getAsString();
            assertEquals(icon.id(), id);
            assertTrue(definitions.has(id), id);
        }
    }

    @Test
    void writeCreatesThemeFileAndOneSvgPerIcon() throws IOException {
        Map<String, Path> written = FileIconTheme.write(dir);

        assertEquals(1 + FileIconTheme.ENGINE_ICONS.size(), written.size());
        for (Path file : written.values()) {
            assertTrue(Files.isRegularFile(file), file.toString());
        }
        String svg = Files.readString(dir.resolve("icons/kag-vjava.svg"));
        assertTrue(svg.startsWith("<svg") && svg.contains(">VJ</text>"));
    }
}
