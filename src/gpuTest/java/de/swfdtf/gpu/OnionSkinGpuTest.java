package de.swfdtf.gpu;

import de.swfdtf.graphics.Framebuffer;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.ui.OnionSkin;
import de.swfdtf.ui.SceneTimeline;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Vier Geisterposen in eigener Ebene, Spiel-Framebuffer bytegenau unverändert ({@code #1270}). */
class OnionSkinGpuTest {

    private static final int W = 640;
    private static final int H = 360;

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void fourGhostsLeaveGameFramebufferUntouched() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            Framebuffer layer = new Framebuffer(W, H);
            layer.init();
            try {
                SceneTimeline timeline = new SceneTimeline();
                SceneTimeline.TrackKind kind = SceneTimeline.TrackKind.values()[0];
                SceneTimeline.Track x = timeline.addTrack(kind, "eva", "xpos");
                SceneTimeline.Track y = timeline.addTrack(kind, "eva", "ypos");
                for (int i = 0; i < 5; i++) {
                    x.add(i, 20.0f + i * 120.0f);
                    y.add(i, 40.0f);
                }
                pipeline.beginFrame(W, H);
                pipeline.drawRect(0, 200, 100, 100, 0.0f, 0.0f, 1.0f, 1.0f);
                pipeline.endFrame();
                byte[] game = pipeline.getOffscreenFramebuffer().readPixelsRgba();

                OnionSkin skin = new OnionSkin();
                skin.setEnabled(true);
                List<OnionSkin.Ghost> ghosts = skin.ghosts(timeline, "eva", 2.0);
                assertEquals(4, ghosts.size());
                skin.renderLayer(pipeline, layer, ghosts, OnionSkin.box(60, 60));
                byte[] ghostPixels = layer.readPixelsRgba();
                for (int key : new int[]{0, 1, 3, 4}) {
                    assertTrue(alpha(ghostPixels, 50 + key * 120, 70) > 0, "Geist bei Key " + key);
                }
                assertEquals(0, alpha(ghostPixels, 50 + 2 * 120, 70), "aktuelle Pose ist kein Geist");
                assertArrayEquals(game, pipeline.getOffscreenFramebuffer().readPixelsRgba());

                skin.composite(pipeline, layer);
                ByteBuffer pixel = ByteBuffer.allocateDirect(4);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
                GL11.glReadPixels(50 + 120, H - 70, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
                assertTrue((pixel.get(0) & 0xff) > 60, "Geist im Fensterbild an richtiger Stelle");
                assertArrayEquals(game, pipeline.getOffscreenFramebuffer().readPixelsRgba());
                gl.assertNoGlError();
            } finally {
                layer.dispose();
                pipeline.dispose();
            }
        }
    }

    private static int alpha(byte[] rgba, int x, int y) {
        return rgba[(y * W + x) * 4 + 3] & 0xff;
    }
}
