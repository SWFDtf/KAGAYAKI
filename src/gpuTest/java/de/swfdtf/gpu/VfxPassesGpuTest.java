package de.swfdtf.gpu;

import de.swfdtf.graphics.GlVolumetricLightRenderer;
import de.swfdtf.graphics.GlWaterCausticsRenderer;
import de.swfdtf.vfx.VolumetricLight2D;
import de.swfdtf.vfx.WaterCausticsPass;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Echte GL-Prüfung der Shader zu {@code #1443} und {@code #1448} gegen die CPU-Referenzen. */
class VfxPassesGpuTest {

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void causticsShaderMatchesCpuReference() {
        int n = 96;
        WaterCausticsPass water = new WaterCausticsPass(n, n, 0.5f, 0.998f, 12f);
        try (GlTestContext gl = GlTestContext.create(64, 64);
             GlWaterCausticsRenderer renderer = new GlWaterCausticsRenderer(water)) {
            water.drop(48f, 48f, 3f, 0.5f);
            for (int i = 0; i < 50; i++) {
                water.step();
            }
            int texture = GlPassSupport.texture(GL30.GL_RGBA32F, n, n, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(texture, n, n);
            renderer.render(fbo);
            float[] actual = GlPassSupport.read(n, n, GL11.GL_RED, 1);
            float[] expected = new float[n * n];
            water.caustics(expected);
            for (int i = 0; i < expected.length; i++) {
                assertEquals(expected[i], actual[i], 1e-3f * Math.max(1f, expected[i]), "Texel " + i);
            }
            gl.assertNoGlError();
        }
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void godRayShaderTintsExactlyByAlphaRgb() {
        int w = 96;
        int h = 64;
        float[][] glass = {{1f, 0f, 0f, 0.5f}, {0.2f, 0.9f, 0.1f, 0.75f}, {0.1f, 0.3f, 1f, 0.4f}};
        VolumetricLight2D open = new VolumetricLight2D(w, h);
        try (GlTestContext gl = GlTestContext.create(64, 64);
             GlVolumetricLightRenderer plainRenderer = new GlVolumetricLightRenderer(open)) {
            int texture = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(texture, w, h);
            open.light(48f, 200f, 0.9f, 0.8f, 0.7f, 400f);
            plainRenderer.render(fbo);
            float[] plain = GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
            int pixel = (10 * w + 48) * 4;
            for (float[] pane : glass) {
                VolumetricLight2D pass = new VolumetricLight2D(w, h);
                try (GlVolumetricLightRenderer renderer = new GlVolumetricLightRenderer(pass)) {
                    pass.light(48f, 200f, 0.9f, 0.8f, 0.7f, 400f);
                    pass.fill(30, 40, 36, 7, pane[0], pane[1], pane[2], pane[3]);
                    renderer.render(fbo);
                    float[] tinted = GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
                    for (int c = 0; c < 3; c++) {
                        float expected = 1f - pane[3] + pane[3] * pane[c];
                        assertEquals(expected, tinted[pixel + c] / plain[pixel + c], 1e-5f, "Kanal " + c);
                    }
                }
            }
            gl.assertNoGlError();
        }
    }
}
