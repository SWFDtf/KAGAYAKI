package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IosProjectGeneratorTest {

    @TempDir
    Path dir;

    private Path web() throws IOException {
        Path web = Files.createDirectories(dir.resolve("web-build/game"));
        Files.writeString(web.resolve("files.txt"), "main.vjava");
        Files.writeString(web.getParent().resolve("index.html"), "<html></html>");
        return web.getParent();
    }

    private String read(String file) throws IOException {
        return Files.readString(dir.resolve("out").resolve(file));
    }

    @Test
    void defaultsAreLandscapeAndIdFromTitle() throws IOException {
        Path project = Files.createDirectories(dir.resolve("project"));
        Files.writeString(project.resolve("project.vjava.json"),
                "{\"title\": \"Grün & <7>\", \"version\": \"2.1\"}");

        IosProjectGenerator.generate(web(), project, dir.resolve("out"));

        assertTrue(read("Info.plist").contains("<string>Grün &amp; &lt;7&gt;</string>"));
        assertTrue(read("Info.plist").contains("<string>2.1</string>"));
        assertTrue(read("Info.plist").contains("UIInterfaceOrientationLandscapeLeft"));
        assertTrue(read("KagayakiGame.xcodeproj/project.pbxproj").contains("\"io.github.swfdtf.project\""));
        assertEquals("main.vjava", read("web/game/files.txt"));
        assertTrue(read("KagayakiApp.swift").contains("WKURLSchemeHandler"));
        assertTrue(read("KagayakiApp.swift").contains("setCategory(.playback)"));
        assertTrue(read("Info.plist").contains("CADisableMinimumFrameDurationOnPhone"));
    }

    @Test
    void tomlOverridesIdAndOrientation() throws IOException {
        Path project = Files.createDirectories(dir.resolve("project"));
        Files.writeString(project.resolve("kagayaki.toml"), """
                orientation = "landscape"
                [ios]
                application_id = "de.beispiel.spiel" # Kommentar
                orientation = "portrait"
                [android]
                application_id = "de.beispiel.anders"
                """);

        IosProjectGenerator.generate(web(), project, dir.resolve("out"));

        assertTrue(read("KagayakiGame.xcodeproj/project.pbxproj").contains("\"de.beispiel.spiel\""));
        assertTrue(read("Info.plist").contains("UIInterfaceOrientationPortrait"));
    }

    @Test
    void audioSessionComesFromIosSection() throws IOException {
        Path project = Files.createDirectories(dir.resolve("project"));
        Files.writeString(project.resolve("kagayaki.toml"), "[ios]\naudio_session = \"ambient\"\n");

        IosProjectGenerator.generate(web(), project, dir.resolve("out"));

        assertTrue(read("KagayakiApp.swift").contains("setCategory(.ambient)"));
        assertTrue(read("KagayakiApp.swift").contains("audioSession.type = 'ambient'"));

        Files.writeString(project.resolve("kagayaki.toml"), "audio_session = \"laut\"");
        Path web = dir.resolve("web-build");
        assertThrows(IOException.class, () -> IosProjectGenerator.generate(web, project, dir.resolve("out")));
    }

    @Test
    void rejectsBadConfigurationAndMissingWebBuild() throws IOException {
        Path project = Files.createDirectories(dir.resolve("project"));
        Path web = web();
        Files.writeString(project.resolve("kagayaki.toml"), "orientation = \"schief\"");

        assertThrows(IOException.class, () -> IosProjectGenerator.generate(web, project, dir.resolve("out")));
        assertThrows(IOException.class,
                () -> IosProjectGenerator.generate(dir.resolve("nichts"), project, dir.resolve("out")));
    }
}
