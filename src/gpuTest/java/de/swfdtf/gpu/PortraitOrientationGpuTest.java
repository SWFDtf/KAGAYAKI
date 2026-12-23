package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.ScreenOrientation;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.opengl.GL11;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** #5592: echtes OpenGL, Demo-Projekt: Canvas wechselt ins Hochformat und wieder zurück. */
class PortraitOrientationGpuTest {

    @Test
    void rendersDemoInPortraitWithoutGlErrors(@TempDir Path temp) throws Exception {
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(GameplayDriver.copyDemo(temp.resolve("demo")))
                .headless(false)
                .smokeTest(false)
                .build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.initialize();
            ScriptSession session = GameplayDriver.start(app);
            session.getPreferencesState().setMasterVolume(0.0f);
            for (int frame = 0; frame < 20; frame++) {
                app.stepOnce(1.0 / 60.0);
            }
            app.setOrientation(ScreenOrientation.PORTRAIT);
            for (int frame = 0; frame < 20; frame++) {
                app.stepOnce(1.0 / 60.0);
            }
            RenderPipeline2D pipeline = (RenderPipeline2D) app.getActivePipeline();
            assertEquals(1080, pipeline.getLogicalWidth());
            assertEquals(1920, pipeline.getLogicalHeight());
            assertTrue(pipeline.getLastLetterboxViewport().height() > pipeline.getLastLetterboxViewport().width());
            assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
            app.setOrientation(ScreenOrientation.LANDSCAPE);
            app.stepOnce(1.0 / 60.0);
            assertEquals(1920, pipeline.getLogicalWidth());
            assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
        }
    }
}
