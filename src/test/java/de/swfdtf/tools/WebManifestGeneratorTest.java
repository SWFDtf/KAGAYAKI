package de.swfdtf.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.core.ProjectDescriptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Web-App-Manifest ({@code #5467}); der Lighthouse-Nachweis ist hier nicht möglich. */
class WebManifestGeneratorTest {

    @Test
    void manifestCarriesInstallabilityFieldsAndSizedIcons(@TempDir Path dir) throws IOException {
        Path file = WebManifestGenerator.generate(new ProjectDescriptor(), dir, dir.resolve("web"));
        JsonObject manifest = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        assertEquals("standalone", manifest.get("display").getAsString());
        assertEquals("landscape", manifest.get("orientation").getAsString());
        assertEquals("./index.html", manifest.get("start_url").getAsString());
        assertEquals("#0d0e15", manifest.get("theme_color").getAsString());
        assertEquals(2, manifest.getAsJsonArray("icons").size());
        for (int size : new int[] {192, 512}) {
            PngImageCodec.Image icon = PngImageCodec.decode(
                    Files.readAllBytes(dir.resolve("web/icon-" + size + ".png")));
            assertEquals(size, icon.width());
            assertEquals(size, icon.height());
            assertEquals(0x15, icon.channel(size / 2, size / 2, 2));
        }
    }
}
