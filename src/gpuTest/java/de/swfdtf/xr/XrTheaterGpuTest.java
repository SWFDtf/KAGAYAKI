package de.swfdtf.xr;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.gpu.GlTestContext;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.ui.AdvDialogueScreen;
import de.swfdtf.ui.ScreenManager;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ein unverändertes 2D-Projekt im Kinomodus, gerendert für die Augen des Simulators ({@code #6029}). */
class XrTheaterGpuTest {

    private static final int EYE_WIDTH = 1832;
    private static final int EYE_HEIGHT = 1920;
    private static final float DIALOGUE_FONT = 28;

    private static ScriptSession session(Path dir, String line) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"" + line + "\"\n    return\n");
        ProjectDescriptor desc = new ProjectDescriptor(
                "Kino", "1.0.0", "SWFDTF", "2D", 1920, 1080, "start", "deutsch", "ADV", "Kagayaki", "");
        ProjectDescriptor.save(dir, desc);
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        api.setProjectDescriptor(desc);
        return new ScriptSession(project, api);
    }

    /** Rendert das Spielbild wie gewohnt in den Standard-Framebuffer. */
    private static void render2d(RenderPipeline2D pipeline, FontManager fonts, AdvDialogueScreen screen) {
        pipeline.beginFrame(1920, 1080);
        screen.render(pipeline, fonts, null, 10.0);
        pipeline.endFrame();
    }

    /** Pixelposition eines Leinwandpunkts im Augenbild. */
    private static float[] project(XrView eye, Vector3f point) {
        Matrix4f m = new Matrix4f().set(StereoRenderer.multiply(
                StereoRenderer.projectionFromFov(eye.fov(), 0.05f, 100f), StereoRenderer.viewFromPose(eye.pose())));
        Vector4f c = m.transform(new Vector4f(point, 1));
        return new float[] {(c.x / c.w + 1) / 2 * EYE_WIDTH, (c.y / c.w + 1) / 2 * EYE_HEIGHT};
    }

    private static int bright(int x, int y, int w, int h) {
        ByteBuffer pixels = BufferUtils.createByteBuffer(w * h * 4);
        GL11.glReadPixels(x, y, w, h, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        int count = 0;
        for (int i = 0; i < w * h; i++) {
            if ((pixels.get(i * 4) & 0xFF) > 160 && (pixels.get(i * 4 + 1) & 0xFF) > 160) {
                count++;
            }
        }
        return count;
    }

    @Test
    @Timeout(value = 90, unit = TimeUnit.SECONDS)
    void unchangedDialogueIsReadableOnTheCurvedScreen(@TempDir Path dir) throws Exception {
        XrTheaterMode mode = new XrTheaterMode(1920, 1080, 2.5f, 80);
        ScriptSession script = session(dir, "Im Kino bleibt jede Zeile gut lesbar, auch ganz am Rand.");
        try (GlTestContext gl = GlTestContext.create(1920, 1080); FontManager fonts = new FontManager();
                XrTheaterPass pass = new XrTheaterPass(mode)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(1920, 1080);
            try {
                AdvDialogueScreen screen = new AdvDialogueScreen(script, new ScreenManager());
                script.start("start");
                screen.setVisible(true);
                screen.onShow();
                for (int i = 0; i < 200; i++) {
                    screen.update(0.05);
                }
                screen.layout(1920, 1080);

                SimulatedXrRuntime runtime = new SimulatedXrRuntime();
                XrSpaces spaces = new XrSpaces(2, 1.6f);
                long instance = runtime.createInstance("kino", List.of());
                long xr = runtime.createSession(instance, runtime.getSystem(instance).systemId());
                runtime.pollEvent(xr);
                runtime.pollEvent(xr);
                runtime.beginSession(xr);
                XrPose head = XrPose.at(0, 1.6f, 0);
                runtime.setHeadPose(head);
                spaces.recenter(head);
                List<XrView> views = runtime.locateViews(xr, 0).stream()
                        .map(v -> new XrView(spaces.locate(v.pose(), head, XrReferenceSpace.LOCAL), v.fov()))
                        .toList();

                int texture = GL11.glGenTextures();
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, EYE_WIDTH, EYE_HEIGHT, 0, GL11.GL_RGBA,
                        GL11.GL_UNSIGNED_BYTE, 0L);
                int fbo = GL30.glGenFramebuffers();
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                        texture, 0);

                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
                render2d(pipeline, fonts, screen);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
                // Textzeile des ADV-Dialogs im Quellbild: x 250..1100, y 780..960 (von oben).
                int sourceBright = bright(250, 1080 - 960, 850, 180);
                assertTrue(sourceBright > 500, "Quellbild ohne Text: " + sourceBright);
                pass.capture(1920, 1080);
                for (XrView eye : views) {
                    GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                    GL11.glViewport(0, 0, EYE_WIDTH, EYE_HEIGHT);
                    pass.render(eye);
                    float[] topLeft = project(eye, mode.pointAt(250, 780));
                    float[] bottomRight = project(eye, mode.pointAt(1100, 960));
                    int w = Math.round(bottomRight[0] - topLeft[0]);
                    int h = Math.round(topLeft[1] - bottomRight[1]);
                    int bright = bright(Math.round(topLeft[0]), Math.round(bottomRight[1]), w, h);
                    double expected = sourceBright * (double) (w * h) / (850 * 180);
                    double capPixels = project(eye, mode.pointAt(960, 900 - 0.7f * DIALOGUE_FONT))[1]
                            - project(eye, mode.pointAt(960, 900))[1];
                    System.out.printf("XR Kino: %d helle Textpixel (Soll %.0f), Versalhöhe %.1f px, %.2f Grad%n",
                            bright, expected,
                            capPixels, mode.capAngleDegrees(DIALOGUE_FONT));
                    assertTrue(bright > expected * 0.5,
                            "Text nicht sichtbar: " + bright + " statt " + expected);
                    assertTrue(capPixels >= 9, "Versalhöhe im Augenbild: " + capPixels);
                }
                assertTrue(mode.capAngleDegrees(DIALOGUE_FONT) >= 0.7);
                gl.assertNoGlError();
                assertEquals(0, runtime.errorCount());
            } finally {
                pipeline.dispose();
            }
        }
    }
}
