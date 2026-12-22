package de.swfdtf.core;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft die Anbindung des Startbildschirms an {@link EngineApplication} ({@code #5621d}). */
class EngineApplicationStartupTest {

    /** Aufzeichnender Startbildschirm. */
    private static final class Recorder implements StartupOverlay {
        final List<String> log = new ArrayList<>();
        double elapsed;
        boolean loaded;
        double minDuration = 0.5;
        float progress;

        @Override
        public void update(double dtSeconds, InputManager input) {
            elapsed += dtSeconds;
        }

        @Override
        public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textures) {
            log.add("render");
        }

        @Override
        public boolean isActive() {
            return !(loaded && elapsed >= minDuration);
        }

        @Override
        public void reportProgress(float fraction) {
            progress = fraction;
        }

        @Override
        public void markLoadingComplete() {
            loaded = true;
        }
    }

    @Test
    void headlessApplicationDrivesTheOverlayWithoutRenderingIt() {
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).renderModeName("2D")
                .headless(true).build();
        Recorder overlay = new Recorder();
        try (EngineApplication app = new EngineApplication(config)) {
            app.setStartupOverlay(overlay);
            app.initialize();
            assertTrue(overlay.loaded, "Laden abgeschlossen gemeldet");
            assertTrue(overlay.isActive(), "Mindestdauer noch nicht erreicht");

            int frames = 0;
            while (overlay.isActive() && frames < 1000) {
                app.stepOnce(1.0 / 60.0);
                frames++;
            }
            assertFalse(overlay.isActive());
            assertEquals(30, frames, 2, "0,5 s bei 60 Hz");
            assertTrue(overlay.log.isEmpty(), "Headless wird nicht gezeichnet");
        }
    }

    @Test
    void realScreenStopsBeingUpdatedAfterItFinished() {
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).renderModeName("2D")
                .headless(true).build();
        Recorder overlay = new Recorder();
        overlay.minDuration = 0.0;
        try (EngineApplication app = new EngineApplication(config)) {
            app.setStartupOverlay(overlay);
            app.initialize();
            assertFalse(overlay.isActive());
            double before = overlay.elapsed;
            app.stepOnce(1.0);
            assertEquals(before, overlay.elapsed, 0.0);
        }
    }
}
