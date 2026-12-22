package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Steam-Deck-Erkennung und das automatische Laden des Profils {@code steamdeck} ({@code #5452}).
 */
class DeviceProfileTest {

    private static DeviceProfileSelector.Dmi dmi(String vendor, String product) {
        return field -> {
            if ("board_vendor".equals(field)) {
                return vendor;
            }
            return "product_name".equals(field) ? product : null;
        };
    }

    @Test
    void steamDeckEnvironmentLoadsSteamDeckProfileAutomatically() {
        DeviceProfileLoader.Loaded loaded = DeviceProfileLoader.load(Map.of("SteamDeck", "1"),
                DeviceProfileSelector.Dmi.none(), Map.of(), Map.of());
        assertEquals("steamdeck", loaded.profile().name());
        assertEquals("1280", loaded.effective().get("window.width"));
        assertEquals("800", loaded.effective().get("window.height"));
        assertEquals("1.25", loaded.effective().get("ui.font_scale"));
        assertEquals("40,60", loaded.effective().get("display.refresh_options_hz"));
        assertTrue(loaded.profile().supports40Hz());
    }

    @Test
    void realProcessWithSteamDeckVariableLoadsProfileSteamdeck() throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        ProcessBuilder pb = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                "de.swfdtf.platform.DeviceProfileLoader");
        pb.environment().put("SteamDeck", "1");
        pb.redirectErrorStream(true);
        Process p = pb.start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        assertTrue(p.waitFor(30, TimeUnit.SECONDS));
        assertEquals("steamdeck", out);
    }

    @Test
    void withoutSignalsTheDesktopProfileLoads() {
        DeviceProfile profile = DeviceProfileSelector.select(Map.of(), DeviceProfileSelector.Dmi.none());
        assertEquals("desktop", profile.name());
        assertFalse(profile.supports40Hz());
        assertFalse(DeviceProfileSelector.isSteamDeck(Map.of("SteamDeck", "0"), DeviceProfileSelector.Dmi.none()));
    }

    @Test
    void dmiValveJupiterAndGalileoAreDetected() {
        assertTrue(DeviceProfileSelector.isSteamDeck(Map.of(), dmi("Valve", "Jupiter")));
        assertTrue(DeviceProfileSelector.isSteamDeck(Map.of(), dmi("Valve", "Galileo")));
        assertFalse(DeviceProfileSelector.isSteamDeck(Map.of(), dmi("Valve", "Index")));
        assertFalse(DeviceProfileSelector.isSteamDeck(Map.of(), dmi("Dell", "Jupiter")));
    }

    @Test
    void gamescopeNeedsASteamSignalToCountAsDeck() {
        assertFalse(DeviceProfileSelector.isSteamDeck(Map.of("GAMESCOPE_WAYLAND_DISPLAY", "gamescope-0"),
                DeviceProfileSelector.Dmi.none()));
        assertTrue(DeviceProfileSelector.isSteamDeck(
                Map.of("GAMESCOPE_WAYLAND_DISPLAY", "gamescope-0", "SteamOS", "1"),
                DeviceProfileSelector.Dmi.none()));
        assertTrue(DeviceProfileSelector.isSteamDeck(
                Map.of("XDG_CURRENT_DESKTOP", "gamescope", "SteamGameId", "12345"),
                DeviceProfileSelector.Dmi.none()));
    }

    @Test
    void projectSectionOverridesProfileDefaults() {
        DeviceProfileLoader.Loaded loaded = DeviceProfileLoader.load(Map.of("SteamDeck", "1"),
                DeviceProfileSelector.Dmi.none(), Map.of("title", "Spiel"),
                Map.of("steamdeck", Map.of("ui.font_scale", "1.5")));
        assertEquals("1.5", loaded.effective().get("ui.font_scale"));
        assertEquals("1280", loaded.effective().get("window.width"));
        assertEquals("Spiel", loaded.effective().get("title"));
    }
}
