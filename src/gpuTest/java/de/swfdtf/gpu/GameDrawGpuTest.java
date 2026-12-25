package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Echtes OpenGL: {@code @Draw} ueber dem Spiel und in einem Screen; Bild nach {@code build/gamedraw/}. */
class GameDrawGpuTest {

    private static final String SCRIPT = """
            @Java import {Hud}

            image wappen = "assets/images/wappen.png"

            screen persistent_hud():
                draw "brett" xpos=1200 ypos=150 xsize=500 ysize=400

            label start:
                "Unten steht der Dialog, oben das HUD."
            """;

    private static final String HUD = """
            import de.swfdtf.game.*;

            public class Hud {
                @Draw public void hud(GameCanvas c) {
                    c.rect(40, 40, 500, 60, "#222c");
                    c.rect(50, 50, 320, 40, "#e33");
                    c.line(40, 130, 540, 130, 4, "#fff");
                    c.line(40, 140, 540, 320, 6, "#0cf");
                    c.text("Leben 64 % [hp] {b}", 40, 130, "#ff0");
                    c.image("wappen", 600, 40, 120, 120);
                }

                @Draw("brett") public void brett(GameCanvas c) {
                    c.rect(0, 0, c.width(), c.height(), "#063");
                    for (int i = 1; i < 5; i++) {
                        c.line(i * 100, 0, i * 100, c.height(), 2, "#fff");
                    }
                    c.rect(450, 350, 200, 200, "#f0f");
                    c.text("Brett " + (int) c.width() + "x" + (int) c.height(), 10, 40, "#fff");
                }
            }
            """;

    @Test
    void drawsOverlayAndEmbeddedCanvas(@TempDir Path temp) throws IOException {
        Path project = temp.resolve("spiel");
        Files.createDirectories(project.resolve("assets/images"));
        Files.writeString(project.resolve("script.vjava"), SCRIPT);
        Files.writeString(project.resolve("Hud.java"), HUD);
        byte[] rgba = new byte[64 * 64 * 4];
        for (int i = 0; i < 64 * 64; i++) {
            rgba[i * 4] = (byte) (i % 64 < 32 ? 255 : 0);
            rgba[i * 4 + 2] = (byte) (i / 64 < 32 ? 255 : 0);
            rgba[i * 4 + 3] = (byte) 255;
        }
        TextureManager.writePng(project.resolve("assets/images/wappen.png"), 64, 64, rgba);
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(project)
                .headless(false).smokeTest(false).build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.initialize();
            ScriptSession session = GameplayDriver.start(app);
            session.getPreferencesState().setMasterVolume(0.0f);
            for (int frame = 0; frame < 120; frame++) {
                app.stepOnce(1.0 / 60.0);
            }
            byte[] image = ((RenderPipeline2D) app.getActivePipeline()).getOffscreenFramebuffer().readPixelsRgba();
            Path out = Path.of("build", "gamedraw", "desktop.png");
            Files.createDirectories(out.getParent());
            TextureManager.writePng(out, 1920, 1080, image);
            assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
        }
    }
}
