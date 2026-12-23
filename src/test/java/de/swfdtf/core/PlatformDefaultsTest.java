package de.swfdtf.core;

import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** #5593: Erststart der echten Engine mit Mobil-Geräteprofil. */
class PlatformDefaultsTest {

    @TempDir
    private Path project;

    private PreferencesState start(SafeAreaProvider.DeviceProfile device) {
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(project)
                .headless(true)
                .smokeTest(false)
                .build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.getApi().registerService(SafeAreaProvider.class, new SafeAreaProvider(device));
            app.initialize();
            ScriptSession session = ((GameRuntimeCoordinator) app.getGameHost()).getSession();
            return session.getPreferencesState();
        }
    }

    @Test
    void firstStartOnMobileProfileUsesLargerDefaultFont() {
        PreferencesState mobile = start(SafeAreaProvider.IPHONE_15_PRO);
        assertTrue(mobile.getUiTextScale() > new PreferencesState().getUiTextScale());
        assertEquals(PlatformDefaults.MOBILE.textSpeedCps(), mobile.getTextSpeedCps());
        assertEquals(PlatformDefaults.MOBILE.musicVolume(), mobile.getMusicVolume());
    }

    @Test
    void desktopKeepsPreviousDefaultsAndSavedSettingsWin() throws IOException {
        assertEquals(1.0f, start(SafeAreaProvider.DESKTOP_1080P).getUiTextScale());
        Files.createDirectories(project.resolve("saves"));
        Files.writeString(project.resolve("saves").resolve(PreferencesState.FILE_NAME), "{\"uiTextScale\":0.9}");
        assertEquals(0.9f, start(SafeAreaProvider.PIXEL_8).getUiTextScale());
    }
}
