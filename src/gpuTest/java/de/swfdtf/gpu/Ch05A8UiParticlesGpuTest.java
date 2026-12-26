package de.swfdtf.gpu;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.ui.UiCanvasParticleSystem;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** {@code #1947}: 2.000 Partikel zwischen zwei UI-Ebenen und Pause; die Framezeit ist hier nicht belegbar. */
class Ch05A8UiParticlesGpuTest {

    @Test
    void particlesSitBetweenLayersAndPauseWithReduceMotion() {
        PreferencesState preferences = new PreferencesState();
        try (GlTestContext gl = GlTestContext.create(200, 100);
                UiCanvasParticleSystem particles = new UiCanvasParticleSystem(2000, preferences::isReduceMotion, 1L)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(200, 100);
            UiNode root = new UiNode() {
            };
            UiNode below = fill(0, 0, 200, 100, 0f);
            UiNode above = fill(100, 0, 100, 100, 0.5f);
            root.addChild(below);
            root.addChild(particles);
            root.addChild(above);
            root.layout(new Rect2f(0, 0, 200, 100));
            byte[] empty = frame(pipeline, root);

            assertEquals(2000, particles.burst(UiCanvasParticleSystem.Effect.LEVEL_UP, 100, 50, 5000));
            particles.update(0.1);
            byte[] running = frame(pipeline, root);
            assertFalse(Arrays.equals(empty, running), "Partikel sichtbar");
            for (int y = 0; y < 100; y++) {
                for (int x = 100; x < 200; x++) {
                    assertEquals(empty[(y * 200 + x) * 4], running[(y * 200 + x) * 4], "obere Ebene verdeckt");
                }
            }
            // Die Ebene darüber ist nach den Partikeln noch gezeichnet: der Zustand der Pipeline bleibt heil.
            assertEquals(127, running[(50 * 200 + 150) * 4] & 255, 2);

            preferences.setReduceMotion(true);
            particles.update(5.0);
            assertArrayEquals(running, frame(pipeline, root), "steht still");
            assertEquals(0, particles.burst(UiCanvasParticleSystem.Effect.CONFETTI, 10, 10, 10));
            preferences.setReduceMotion(false);
            particles.update(5.0);
            assertEquals(0, particles.activeCount());
            assertArrayEquals(empty, frame(pipeline, root));
            gl.assertNoGlError();
            pipeline.dispose();
        }
    }

    private static UiNode fill(float x, float y, float w, float h, float grey) {
        return new UiNode() {
            @Override
            public void layout(Rect2f bounds) {
                super.layout(new Rect2f(x, y, w, h));
            }

            @Override
            protected void renderSelf(RenderPipeline2D p, FontManager f, TextureManager t, double time) {
                p.drawRect(x, y, w, h, grey, grey, grey, 1);
            }
        };
    }

    private static byte[] frame(RenderPipeline2D pipeline, UiNode node) {
        pipeline.beginFrame(200, 100);
        node.render(pipeline, null, null, 0.0);
        return pipeline.getOffscreenFramebuffer().readPixelsRgba();
    }
}
