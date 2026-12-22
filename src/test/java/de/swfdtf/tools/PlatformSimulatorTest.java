package de.swfdtf.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.SafeAreaProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plattform-Simulator ({@code #5485}) und Geräteprofil-Bibliothek ({@code #5486}). */
class PlatformSimulatorTest {

    private static StudioWindowController studio(EngineAPI api) {
        StudioWindowController controller = new StudioWindowController();
        controller.init(api, 0L, 0L);
        return controller;
    }

    private static EngineAPI api(Path project) {
        return new EngineAPI(EngineConfig.builder().projectDir(project).headless(true).build());
    }

    private static Path project(Path dir) throws IOException {
        Path project = ProjectTemplateGenerator.generate(dir.resolve("p"), "Sim", null, "2D",
                ProjectTemplateGenerator.TemplateType.MINIMAL);
        Files.writeString(project.resolve("threads.vjava"), """
                label worker_probe:
                    @->{
                        // new Thread() im Kommentar zählt nicht
                        String hint = "synchronized";
                        new Thread(() -> { }).start();
                    }<<
                    return
                """, StandardCharsets.UTF_8);
        return project;
    }

    @Test
    void webProfileShowsSingleThreadWarningsInStudioPreview(@TempDir Path dir) throws IOException {
        EngineAPI api = api(project(dir));
        StudioWindowController controller = studio(api);
        try {
            assertTrue(controller.getPlatformWarnings().isEmpty());
            controller.selectTargetProfile("web");
            assertEquals(1, controller.getPlatformWarnings().size(), controller.getPlatformWarnings().toString());
            assertTrue(controller.getPlatformWarnings().get(0).contains("Single-Thread"));
            assertTrue(controller.getPlatformStatusText().contains("new Thread"));
            controller.selectTargetProfile("desktop-1080p");
            assertTrue(controller.getPlatformWarnings().isEmpty());
        } finally {
            controller.dispose();
        }
    }

    @Test
    void profileSelectionChangesPreviewImmediately(@TempDir Path dir) throws IOException {
        EngineAPI api = api(project(dir));
        StudioWindowController controller = studio(api);
        try {
            controller.selectTargetProfile("iphone-15-pro");
            assertEquals("iphone-15-pro", api.getService(SafeAreaProvider.class).profile().id());
            assertTrue(controller.getPlatformStatusText().startsWith("2556×1179, 461 dpi"));
            controller.selectTargetProfile(null);
            assertEquals("desktop-1080p", api.getService(SafeAreaProvider.class).profile().id());
            assertEquals("", controller.getPlatformStatusText());
        } finally {
            controller.dispose();
        }
    }

    @Test
    void allProfilesPassSchemaValidationAndInvalidOnesFail() {
        DeviceProfileLibrary library = DeviceProfileLibrary.builtin();
        assertTrue(library.profiles().size() >= 10);
        for (String id : new String[] {"web", "steam-deck", "pixel-8", "ipad-air-11", "rog-ally"}) {
            assertTrue(library.find(id).isPresent(), id);
        }
        JsonObject broken = JsonParser.parseString(
                "{\"version\":1,\"profiles\":[{\"id\":\"X y\",\"width\":1.5,\"extra\":0}]}").getAsJsonObject();
        String errors = JsonSchemaValidator.validate(broken, DeviceProfileLibrary.schema()).toString();
        for (String expected : new String[] {"$.profiles[0].id", "$.profiles[0].width", "extra", "safeArea"}) {
            assertTrue(errors.contains(expected), expected + " in " + errors);
        }
        assertThrows(IllegalStateException.class, () -> DeviceProfileLibrary.parse(broken));
    }

    @Test
    void windowKeepsAspectAndOversizedTexturesAreReported(@TempDir Path dir) throws IOException {
        TargetProfile deck = DeviceProfileLibrary.builtin().find("steam-deck").orElseThrow();
        int[] size = PlatformSimulator.windowSize(deck, 1280, 800);
        assertEquals(1280, size[0]);
        assertEquals(800, size[1]);
        Files.createDirectories(dir.resolve("assets"));
        Files.write(dir.resolve("assets/wide.png"),
                PngImageCodec.encode(new PngImageCodec.Image(5000, 1, new byte[5000 * 4])));
        TargetProfile web = DeviceProfileLibrary.builtin().find("web").orElseThrow();
        assertTrue(PlatformSimulator.analyze(web, null, dir).get(0).contains("wide.png"));
        assertTrue(PlatformSimulator.analyze(deck, null, dir).isEmpty());
    }
}
