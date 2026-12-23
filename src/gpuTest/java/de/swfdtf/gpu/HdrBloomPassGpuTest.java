package de.swfdtf.gpu;

import de.swfdtf.graphics.HdrBloomPass;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1676}: Bloom-Energie bei 720p und 1440p gleich, kein Flackern eines Ein-Pixel-Punkts. */
class HdrBloomPassGpuTest {

    /** Mittlere Bloom-Energie je Pixel für ein Rechteck gleicher Intensität. */
    private static double energy(HdrBloomPass pass, int w, int h, int x0, int y0, int bw, int bh, float streak) {
        float[] scene = new float[w * h * 4];
        for (int y = y0; y < y0 + bh; y++) {
            for (int x = x0; x < x0 + bw; x++) {
                scene[(y * w + x) * 4] = 50f;
            }
        }
        int source = GlPassSupport.texture(GL30.GL_RGBA16F, w, h, GL11.GL_RGBA, scene);
        int target = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, null);
        int fbo = GlPassSupport.framebuffer(target, w, h);
        pass.render(source, fbo, w, h, 1f, 0.5f, 1f, streak);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        float[] out = GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
        double sum = 0;
        for (int i = 0; i < out.length; i += 4) {
            sum += out[i] - scene[i];
        }
        GL11.glDeleteTextures(source);
        GL11.glDeleteTextures(target);
        GL30.glDeleteFramebuffers(fbo);
        return sum / (w * h);
    }

    @Test
    void energyIsResolutionIndependentAndSinglePixelsDoNotFlicker() {
        try (GlTestContext gl = GlTestContext.create(16, 16); HdrBloomPass pass = new HdrBloomPass()) {
            for (float streak : new float[] {0f, 0.5f}) {
                double hd = energy(pass, 1280, 720, 600, 340, 80, 40, streak);
                double qhd = energy(pass, 2560, 1440, 1200, 680, 160, 80, streak);
                assertTrue(hd > 0.05, "Bloom vorhanden: " + hd);
                assertEquals(1.0, qhd / hd, 0.01);
            }
            double first = energy(pass, 1280, 720, 640, 360, 1, 1, 0f);
            assertTrue(first > 0);
            for (int step = 1; step < 12; step++) {
                assertEquals(1.0, energy(pass, 1280, 720, 640 + step, 360 + step / 2, 1, 1, 0f) / first, 0.01,
                        "Flackern bei Schritt " + step);
            }
            gl.assertNoGlError();
        }
    }
}
