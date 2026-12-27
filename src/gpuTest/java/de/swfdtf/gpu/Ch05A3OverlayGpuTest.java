package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.ui.GameRuntimeCoordinator;
import de.swfdtf.ui.PhotosensitiveSafetyPass;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenMagnifierOverlay;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GPU-Belege zu Lupe ({@code #1880}) und Blitzschutz ({@code #1882}). */
class Ch05A3OverlayGpuTest {

    private static final int W = 320;
    private static final int H = 180;

    private static void clear(float grey) {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glClearColor(grey, grey, grey, 1.0f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
    }

    private static ByteBuffer pixels() {
        ByteBuffer out = BufferUtils.createByteBuffer(W * H * 4);
        GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, out);
        return out;
    }

    private static int red(int x, int y) {
        ByteBuffer p = BufferUtils.createByteBuffer(4);
        GL11.glReadPixels(x, y, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, p);
        return p.get(0) & 255;
    }

    @Test
    void lensMagnifiesWithoutRecursion() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            GL11.glViewport(0, 0, W, H);
            ScreenMagnifierOverlay lens = new ScreenMagnifierOverlay();
            lens.toggle();
            lens.moveTo(100.0f, 40.0f);
            byte[] firstFrame = null;
            for (int frame = 0; frame < 5; frame++) {
                clear(0.0f);
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
                GL11.glScissor(W / 2 - 100, H / 2 - 40, 20 + 100, 80);
                GL11.glClearColor(1.0f, 0.0f, 0.0f, 1.0f);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
                lens.magnify(W, H);
                byte[] now = new byte[W * H * 4];
                pixels().get(now);
                if (firstFrame == null) {
                    firstFrame = now;
                } else {
                    assertArrayEquals(firstFrame, now, "Linse darf sich nicht selbst vergrößern");
                }
            }
            gl.assertNoGlError();
            // Zoomprüfung: logische Fläche 6-fach, damit die Linse vollständig ins Testbild passt.
            clear(0.0f);
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(W / 2 - 5, 0, 10, H);
            GL11.glClearColor(1.0f, 1.0f, 1.0f, 1.0f);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            ScreenMagnifierOverlay small = new ScreenMagnifierOverlay();
            small.toggle();
            small.moveTo(W * 6 / 2.0f - 200.0f, H * 6 / 2.0f - 150.0f);
            small.magnify(W * 6, H * 6);
            assertEquals(255, red(W / 2 + 8, H / 2), "10 px breiter Streifen ist in der Linse 20 px breit");
            assertEquals(0, red(W / 2 + 13, H / 2));
            assertEquals(0, red(W / 2 + 8, H / 2 + 60), "außerhalb der Linse unverändert");
            lens.dispose();
            small.dispose();
        }
    }

    @Test
    void tenHertzStrobeIsDampedBelowTenPercent() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            GL11.glViewport(0, 0, W, H);
            PhotosensitiveSafetyPass pass = new PhotosensitiveSafetyPass();
            int min = 255;
            int max = 0;
            // 3 s bei 60 fps; gemessen wird nach 1 s Vorlauf (Erkennung und Einschwingen des Mittels).
            for (int frame = 0; frame < 180; frame++) {
                clear(frame / 3 % 2);
                pass.apply(W, H, 1.0 / 60.0);
                if (frame >= 120) {
                    min = Math.min(min, red(10, 10));
                    max = Math.max(max, red(10, 10));
                }
            }
            assertTrue(max - min < 26, "Modulation " + (max - min) + "/255");
            gl.assertNoGlError();
            pass.dispose();
        }
    }

    /** 10-Hz-Strobe im laufenden Spiel: mit Blitzschutz (Voreinstellung) gedämpft, ohne unverändert. */
    @Test
    void runningGameDampsStrobeUnlessSwitchedOff(@TempDir Path project) throws Exception {
        Files.writeString(project.resolve("main.vjava"), "label start:\n    return\n");
        EngineConfig config = EngineConfig.builder().projectDir(project).headless(false).smokeTest(false).build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.initialize();
            int[] frame = {0};
            UiNode strobe = new UiNode() {
                @Override
                protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                          double time) {
                    float grey = frame[0] / 3 % 2;
                    pipeline.drawRect(0, 0, 1920, 1080, grey, grey, grey, 1);
                }
            };
            ((GameRuntimeCoordinator) app.getGameHost()).getScreenManager()
                    .showScreen(new Screen("strobe_test", 500, false).setRoot(strobe));
            PreferencesState prefs = app.getApi().requireService(ScriptSession.class).getPreferencesState();
            assertTrue(prefs.isFlashProtection(), "Voreinstellung");

            int worst = worstCycleModulation(app, frame);
            assertTrue(worst < 26, "Modulation " + worst + "/255");
            prefs.setFlashProtection(false);
            assertEquals(255, worstCycleModulation(app, frame));
            assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
        }
    }

    /** 3 s bei 60 fps; größte Modulation eines Blitzes (6 Frames) nach 0,3 s Erkennungsvorlauf. */
    private static int worstCycleModulation(EngineApplication app, int[] frame) {
        RenderPipeline2D pipeline = (RenderPipeline2D) app.getActivePipeline();
        int worst = 0;
        int min = 255;
        int max = 0;
        for (frame[0] = 0; frame[0] < 180; frame[0]++) {
            app.stepOnce(1.0 / 60.0);
            byte[] rgba = pipeline.getOffscreenFramebuffer().readPixelsRgba();
            int grey = rgba[rgba.length / 2 + pipeline.getOffscreenFramebuffer().getWidth() * 2] & 255;
            min = Math.min(min, grey);
            max = Math.max(max, grey);
            if (frame[0] % 6 == 5) {
                if (frame[0] >= 18) {
                    worst = Math.max(worst, max - min);
                }
                min = 255;
                max = 0;
            }
        }
        return worst;
    }

    @Test
    void cutsAndSlowFadesPassUnchanged() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            GL11.glViewport(0, 0, W, H);
            PhotosensitiveSafetyPass pass = new PhotosensitiveSafetyPass();
            for (int frame = 0; frame < 120; frame++) {
                float grey = frame < 30 ? 0.0f : frame < 60 ? 1.0f : 1.0f - (frame - 60) / 60.0f;
                clear(grey);
                pass.apply(W, H, 1.0 / 60.0);
                assertEquals(Math.round(grey * 255.0f), red(5, 5), 1.0, "Frame " + frame);
            }
            gl.assertNoGlError();
            pass.dispose();
        }
    }
}
