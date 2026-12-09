package de.swfdtf.gpu;

import de.swfdtf.graphics.TemporalAntiAliasing;
import de.swfdtf.graphics.TemporalAntiAliasing.GlPass;
import de.swfdtf.graphics.TemporalAntiAliasing.Params;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1637} auf echter GPU: Der TAA-Resolve-Shader (Velocity-Reprojektion mit Catmull-Rom, YCoCg-Variance-
 * Clipping) stimmt über eine 40 Bilder lange Rückkopplungskette mit der CPU-Referenz überein, d. h. Flimmer- und
 * Geisterverhalten der CPU-Messung gelten auch für die GPU-Ausführung.
 */
class TemporalAntiAliasingGpuTest {

    private static final int W = 64;
    private static final int H = 48;

    private static boolean wire(double s, double offset) {
        double t = (s - offset) / 6.0;
        t -= Math.floor(t);
        return t * 6.0 < 1.0;
    }

    private static float[] fence(double ox, double oy, double jx, double jy) {
        float[] img = new float[W * H * 3];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                float v = wire(x + 0.5 + jx, ox) || wire(y + 0.5 + jy, oy) ? 1.0f : 0.1f;
                for (int k = 0; k < 3; k++) {
                    img[(y * W + x) * 3 + k] = v;
                }
            }
        }
        return img;
    }

    private static float[] rgba(float[] rgb) {
        float[] out = new float[W * H * 4];
        for (int i = 0; i < W * H; i++) {
            out[i * 4] = rgb[i * 3];
            out[i * 4 + 1] = rgb[i * 3 + 1];
            out[i * 4 + 2] = rgb[i * 3 + 2];
            out[i * 4 + 3] = 1f;
        }
        return out;
    }

    @Test
    void gpuResolveMatchesTheCpuReferenceOverAFeedbackChain() {
        Params params = Params.defaults();
        double vx = 2.2;
        double vy = 1.1;
        try (GlTestContext gl = GlTestContext.create(64, 64); GlPass pass = new GlPass()) {
            float[] velocity = new float[W * H * 2];
            for (int i = 0; i < W * H; i++) {
                velocity[i * 2] = (float) vx;
                velocity[i * 2 + 1] = (float) vy;
            }
            int velocityTex = GlPassSupport.texture(GL30.GL_RG32F, W, H, GL30.GL_RG, velocity);
            int[] history = {GlPassSupport.texture(GL30.GL_RGBA32F, W, H, GL11.GL_RGBA, null),
                GlPassSupport.texture(GL30.GL_RGBA32F, W, H, GL11.GL_RGBA, null)};
            int[] fbos = new int[2];
            for (int i = 0; i < 2; i++) {
                fbos[i] = GlPassSupport.framebuffer(history[i], W, H);
            }
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            float[] cpu = null;
            double worst = 0.0;
            int frames = 40;
            int readIdx = 0;
            for (int t = 0; t < frames; t++) {
                double[] j = TemporalAntiAliasing.jitter(t, 8);
                float[] current = fence(vx * t, vy * t, j[0], j[1]);
                if (t == 0) {
                    // Erstes Bild: Resolve ohne Historie = aktuelles Bild
                    GL11.glBindTexture(GL11.GL_TEXTURE_2D, history[0]);
                    GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, W, H, GL11.GL_RGBA, GL11.GL_FLOAT, rgba(current));
                    cpu = current;
                    continue;
                }
                int currentTex = GlPassSupport.texture(GL30.GL_RGBA32F, W, H, GL11.GL_RGBA, rgba(current));
                int write = 1 - readIdx;
                pass.render(currentTex, history[readIdx], velocityTex, W, H, params, fbos[write]);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[write]);
                float[] gpu = GlPassSupport.read(W, H, GL11.GL_RGBA, 4);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
                cpu = TemporalAntiAliasing.resolve(current, cpu, velocity(vx, vy), W, H, params);
                for (int i = 0; i < W * H; i++) {
                    worst = Math.max(worst, Math.abs(gpu[i * 4] - cpu[i * 3]));
                }
                readIdx = write;
                GL11.glDeleteTextures(currentTex);
            }
            System.out.printf("[#1637 GPU] %s: TAA-Resolve GPU vs. CPU über %d Bilder, größte Abweichung %.2e%n",
                    gl.renderer(), frames, worst);
            gl.assertNoGlError();
            assertTrue(worst < 2e-3, "GPU = CPU-Referenz: " + worst);
        }
    }

    private static float[] velocity(double vx, double vy) {
        float[] v = new float[W * H * 2];
        for (int i = 0; i < W * H; i++) {
            v[i * 2] = (float) vx;
            v[i * 2 + 1] = (float) vy;
        }
        return v;
    }
}
