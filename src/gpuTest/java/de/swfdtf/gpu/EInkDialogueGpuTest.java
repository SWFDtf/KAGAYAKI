package de.swfdtf.gpu;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.platform.EInkImage;
import de.swfdtf.platform.EInkPanelSimulator;
import de.swfdtf.platform.EInkRefreshController;
import de.swfdtf.platform.EInkRenderProfile;
import de.swfdtf.ui.AdvDialogueScreen;
import de.swfdtf.ui.ScreenManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echte-GPU-Beleg für {@code #5604}: Die Dialogszene der Engine ({@code AdvDialogueScreen}) wird gerendert,
 * zurückgelesen und über Renderprofil und Teil-Refresh auf den E-Ink-Simulator gebracht.
 */
class EInkDialogueGpuTest {

    private static final int W = 960;
    private static final int H = 540;

    @Test
    void engineDialogueSceneAppearsOnSimulatorWithoutGhosting(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), """
                define m = Character("Mina")

                label start:
                    m "Die erste Zeile steht auf dem Papierdisplay."
                    m "Nun folgt eine ganz andere, zweite Zeile."
                """, StandardCharsets.UTF_8);
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        ScreenManager screens = new ScreenManager();
        AdvDialogueScreen adv = new AdvDialogueScreen(session, screens);
        screens.showScreen(adv);
        session.start("start");

        try (GlTestContext gl = GlTestContext.create(W, H)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(1920, 1080);
            FontManager fonts = new FontManager(Path.of("build/none"), true);
            TextureManager textures = new TextureManager();
            EInkRenderProfile profile = new EInkRenderProfile(16);
            EInkPanelSimulator panel = new EInkPanelSimulator(W, H, 0.2);
            EInkRefreshController controller = new EInkRefreshController(panel, 50);
            List<EInkImage> frames = new ArrayList<>();
            List<Long> driven = new ArrayList<>();
            for (int line = 0; line < 2; line++) {
                screens.update(0.0, null);
                adv.handlePrimaryAdvance();
                screens.update(0.5, null);
                ByteBuffer rgba = ByteBuffer.allocateDirect(W * H * 4);
                pipeline.beginFrame(W, H);
                screens.render(pipeline, fonts, textures, 1.0);
                pipeline.endFrame();
                GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, rgba);
                EInkImage image = profile.convert(rgba, W, H, true);
                driven.add(controller.show(image));
                frames.add(image);
                assertEquals(0.0, panel.maxGhost(image), "Ghosting in Zeile " + line);
                adv.handlePrimaryAdvance();
            }
            gl.assertNoGlError();
            int brightInPanel = 0;
            int differing = 0;
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    if (y > H * 3 / 4 && frames.get(0).at(x, y) > 170) {
                        brightInPanel++;
                    }
                    if (frames.get(0).at(x, y) != frames.get(1).at(x, y)) {
                        differing++;
                    }
                }
            }
            assertTrue(brightInPanel > 200, "Dialogtext sichtbar: " + brightInPanel);
            assertTrue(differing > 200, "Zeilenwechsel sichtbar: " + differing);
            assertTrue(driven.get(1) > 0 && driven.get(1) < driven.get(0) / 2, "Teil-Refresh: " + driven);
            System.out.println("#5604 angesteuerte Pixel: voll=" + driven.get(0) + " teil=" + driven.get(1));
        }
    }
}
