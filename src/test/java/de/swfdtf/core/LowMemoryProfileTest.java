package de.swfdtf.core;

import de.swfdtf.audio.AudioEngine;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** #5581: das Profil wirkt auf Textur-Loader und Audio-Engine der echten Engine. */
class LowMemoryProfileTest {

    @Test
    void registeredProfileLimitsTextureAndAudioCaches(@TempDir Path project) {
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(project)
                .headless(true)
                .smokeTest(false)
                .build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.getApi().registerService(LowMemoryProfile.class, LowMemoryProfile.MB_512);
            app.initialize();
            GameRuntimeCoordinator host = (GameRuntimeCoordinator) app.getGameHost();
            assertEquals(LowMemoryProfile.MB_512.textureCacheBytes(),
                    host.getTextureManager().getMaxMemoryBudgetBytes());
            AudioEngine audio = host.getAudioEngine();
            audio.setDecodedCacheBudgetBytes(1);
            assertEquals(0L, audio.getDecodedCacheBytes());
        }
        assertThrows(IllegalArgumentException.class, () -> new LowMemoryProfile(0, 1, 1));
    }
}
