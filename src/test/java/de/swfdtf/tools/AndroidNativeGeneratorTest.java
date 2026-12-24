package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AndroidNativeGeneratorTest {

    @Test
    void writesManifestSettingsAndIconsFromTheProject(@TempDir Path temp) throws IOException {
        Path project = Files.createDirectories(temp.resolve("Mein Spiel"));
        Files.writeString(project.resolve("project.vjava.json"), "{\"title\":\"Mein Spiel\",\"version\":\"1.0.0\"}");
        Files.writeString(project.resolve("kagayaki.toml"),
                "[android]\nversion = \"2.3.4\"\norientation = \"portrait\"\n");
        Path out = temp.resolve("out");
        Files.createDirectories(out.resolve("res"));
        Files.writeString(out.resolve("res/alt.xml"), "alt");

        String id = AndroidNativeGenerator.generate(project, out);

        assertEquals("io.github.swfdtf.meinspiel", id);
        String properties = Files.readString(out.resolve("app.properties"));
        assertTrue(properties.contains("versionCode=20304"), properties);
        assertTrue(Files.readString(out.resolve("AndroidManifest.xml")).contains("sensorLandscape"));
        assertTrue(Files.readString(out.resolve("res/values/strings.xml")).contains("Mein Spiel"));
        assertTrue(Files.isRegularFile(out.resolve("res/mipmap-xxxhdpi/ic_launcher.png")));
        assertFalse(Files.exists(out.resolve("res/alt.xml")));
    }

    @Test
    void rejectsAFolderThatIsNoProject(@TempDir Path temp) {
        assertThrows(IOException.class, () -> AndroidNativeGenerator.generate(temp, temp.resolve("out")));
    }
}
