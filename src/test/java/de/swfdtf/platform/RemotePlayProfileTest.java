package de.swfdtf.platform;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Profil {@code remote} bei Streaming-Sitzungen ({@code #5553}). */
class RemotePlayProfileTest {

    private static final Map<String, String> REMOTE = Map.of("SteamStreaming", "1");

    @Test
    void mockRemoteSessionLoadsRemoteProfileWithLargerFont() {
        DeviceProfileLoader.Loaded loaded = DeviceProfileLoader.load(REMOTE, DeviceProfileSelector.Dmi.none(),
                Map.of(), Map.of());

        assertEquals("remote", loaded.profile().name());
        assertTrue(loaded.profile().fontScale() > DeviceProfile.DESKTOP.fontScale());
        assertEquals("1.35", loaded.effective().get("ui.font_scale"));
    }

    @Test
    void recognisesStreamingVariablesOnly() {
        assertTrue(RemotePlayDetector.isRemoteSession(Map.of("SUNSHINE_CLIENT_WIDTH", "1280")));
        assertTrue(RemotePlayDetector.isRemoteSession(Map.of("SESSIONNAME", "RDP-Tcp#3")));
        assertFalse(RemotePlayDetector.isRemoteSession(Map.of("SESSIONNAME", "Console")));
        assertFalse(RemotePlayDetector.isRemoteSession(Map.of()));
    }

    @Test
    void engineRendersLargerTextInRemoteSession(@TempDir Path dir) {
        EngineConfig config = EngineConfig.builder().projectDir(dir).headless(true).build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            assertTrue(RemotePlayDetector.apply(app.getApi(), REMOTE));
            app.initialize();

            GameRuntimeCoordinator game = (GameRuntimeCoordinator) app.getGameHost();
            assertEquals(32.4f, game.getFontManager().scaleFontSize(24.0f), 0.001f);
        }
    }
}
