package de.swfdtf.gpu;

import de.swfdtf.graphics.ColorBlindnessFilter.AccessibilityMode;
import de.swfdtf.graphics.DaltonizePass;
import de.swfdtf.graphics.DeepParallaxCard;
import de.swfdtf.graphics.GpuImageDiff;
import de.swfdtf.graphics.HatchingShader2D;
import de.swfdtf.graphics.Hdr10OutputPass;
import de.swfdtf.graphics.ScaleFxPass;
import de.swfdtf.graphics.SelectiveFxMask;
import de.swfdtf.graphics.StochasticAlphaPass;
import de.swfdtf.graphics.TemporalAntiAliasing;
import de.swfdtf.graphics.VhsGlitchPass;
import de.swfdtf.graphics.WatercolorPostPass;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziele {@code #1538} bis {@code #1544}, {@code #1551}, {@code #1553}, {@code #1554}, {@code #1558} auf echter GPU: Die Shader übersetzen unter
 * OpenGL 4.1 und stimmen mit den CPU-Referenzen überein.
 */
class Ch03StylizePassesGpuTest {

    private static final int W = 64;
    private static final int H = 48;

    private static int source(float[] rgb, int w, int h) {
        return GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGB, rgb);
    }

    private static int target(int w, int h) {
        return GlPassSupport.framebuffer(GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, null), w, h);
    }

    private static float[] read(int fbo, int w, int h) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        float[] rgba = GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
        float[] rgb = new float[w * h * 3];
        for (int i = 0; i < w * h; i++) {
            System.arraycopy(rgba, 4 * i, rgb, 3 * i, 3);
        }
        return rgb;
    }

    private static float[] noise(int n, long seed) {
        Random random = new Random(seed);
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            out[i] = random.nextFloat();
        }
        return out;
    }

    @Test
    void postPassesMatchTheirCpuReferences() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] src = noise(W * H * 3, 3);
            int tex = source(src, W, H);
            int out = target(W, H);
            try (VhsGlitchPass.GlPass pass = new VhsGlitchPass.GlPass()) {
                pass.render(tex, 0.7f, 31, out, W, H);
                assertArrayEquals(VhsGlitchPass.apply(src, W, H, 0.7f, 31), read(out, W, H), 2e-3f, "#1538");
            }
            float[] ui = new float[W * H * 3];
            float[] uiMask = new float[W * H];
            for (int i = 0; i < W * 8; i++) {
                ui[3 * i] = 1;
                uiMask[i] = 1;
            }
            try (WatercolorPostPass.GlPass pass = new WatercolorPostPass.GlPass()) {
                pass.render(tex, source(ui, W, H), 0.8f, 0.2f, out, W, H);
                assertArrayEquals(WatercolorPostPass.apply(src, uiMask, W, H, 0.8f, 0.2f), read(out, W, H), 2e-3f,
                        "#1539");
            }
            try (HatchingShader2D.GlPass pass = new HatchingShader2D.GlPass()) {
                pass.render(tex, 2.0f, out, W, H);
                float[] gpu = read(out, W, H);
                for (int i = 0; i < W * H; i++) {
                    float luma = 0.2126f * src[3 * i] + 0.7152f * src[3 * i + 1] + 0.0722f * src[3 * i + 2];
                    assertEquals(1 - HatchingShader2D.coverage(i % W + 0.5f, i / W + 0.5f, 1 - luma, 2.0f),
                            gpu[3 * i], 2e-3f, "#1540");
                }
            }
            SelectiveFxMask mask = new SelectiveFxMask(W, H);
            float[] alpha = new float[30 * 30];
            java.util.Arrays.fill(alpha, 1f);
            mask.stamp(mask.idFor("characters", "ghost"), 5, 5, 30, 30, alpha);
            mask.stamp(mask.idFor("characters", "friend"), 20, 10, 30, 30, alpha);
            mask.selectCharacter("ghost");
            try (SelectiveFxMask.GlPass pass = new SelectiveFxMask.GlPass()) {
                for (SelectiveFxMask.Effect effect : SelectiveFxMask.Effect.values()) {
                    pass.render(tex, mask, effect, 4, out);
                    assertArrayEquals(mask.apply(src, effect, 4), read(out, W, H), 2e-3f, "#1553 " + effect);
                }
            }
            try (DaltonizePass.GlPass pass = new DaltonizePass.GlPass()) {
                pass.render(tex, AccessibilityMode.PROTANOPIA, 1.0f, out, W, H);
                float[] gpu = read(out, W, H);
                for (int i = 0; i < W * H; i++) {
                    float[] cpu = DaltonizePass.correct(AccessibilityMode.PROTANOPIA, 1.0f,
                            new float[]{src[3 * i], src[3 * i + 1], src[3 * i + 2]});
                    for (int c = 0; c < 3; c++) {
                        assertEquals(cpu[c], gpu[3 * i + c], 3e-3f, "#1558");
                    }
                }
            }
            try (Hdr10OutputPass.GlPass pass = new Hdr10OutputPass.GlPass()) {
                for (Hdr10OutputPass.Mode mode : Hdr10OutputPass.Mode.values()) {
                    pass.render(tex, mode, out, W, H);
                    float[] gpu = read(out, W, H);
                    for (int i = 0; i < W * H; i++) {
                        double[] cpu = Hdr10OutputPass.encode(mode,
                                new float[]{src[3 * i], src[3 * i + 1], src[3 * i + 2]});
                        for (int c = 0; c < 3; c++) {
                            assertEquals(cpu[c], gpu[3 * i + c], 2e-3, "#1544 " + mode);
                        }
                    }
                }
            }
            gl.assertNoGlError();
        }
    }

    @Test
    void scalerAndParallaxCardMatchTheirCpuReferences() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] pixels = new float[16 * 16 * 3];
            for (int i = 0; i < 256; i++) {
                float v = Math.hypot(i % 16 - 7.5, i / 16 - 7.5) <= 6 ? 1 : 0;
                pixels[3 * i] = v;
                pixels[3 * i + 1] = v;
                pixels[3 * i + 2] = 0.2f;
            }
            int out = target(128, 128);
            try (ScaleFxPass.GlPass pass = new ScaleFxPass.GlPass()) {
                pass.render(source(pixels, 16, 16), 16, 16, out, 128, 128);
                assertArrayEquals(ScaleFxPass.apply(pixels, 16, 16, 128, 128), read(out, 128, 128), 4e-3f, "#1541");
            }
            float[] color = new float[W * H * 3];
            float[] height = new float[W * H];
            float[] heightRgb = new float[W * H * 3];
            for (int i = 0; i < W * H; i++) {
                boolean hair = i % W >= 30 && i % W < 34;
                height[i] = hair ? 0.9f : 0.2f;
                heightRgb[3 * i] = height[i];
                color[3 * i] = hair ? 1 : 0;
                color[3 * i + 1] = hair ? 0 : (i % W) / 64f;
            }
            int card = target(W, H);
            try (DeepParallaxCard.GlPass pass = new DeepParallaxCard.GlPass()) {
                for (float shift : new float[]{-10, 10}) {
                    pass.render(source(color, W, H), source(heightRgb, W, H), shift, 0, card, W, H);
                    assertArrayEquals(DeepParallaxCard.render(color, height, W, H, shift, 0), read(card, W, H), 2e-3f,
                            "#1551");
                }
            }
            gl.assertNoGlError();
        }
    }

    @Test
    void ditheredShadowsConvergeUnderTaaOnTheGpu() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] alpha = new float[W * H * 3];
            for (int i = 0; i < W * H; i++) {
                alpha[3 * i] = (i % W) / (W - 1f);
            }
            int alphaTex = source(alpha, W, H);
            int velocity = source(new float[W * H * 3], W, H);
            int[] textures = new int[3];
            int[] fbos = new int[3];
            for (int i = 0; i < 3; i++) {
                textures[i] = GlPassSupport.texture(GL30.GL_RGBA32F, W, H, GL11.GL_RGBA, null);
                fbos[i] = GlPassSupport.framebuffer(textures[i], W, H);
            }
            int history = 1;
            try (StochasticAlphaPass.GlPass dither = new StochasticAlphaPass.GlPass();
                    TemporalAntiAliasing.GlPass taa = new TemporalAntiAliasing.GlPass()) {
                for (int frame = 0; frame < 96; frame++) {
                    int into = frame == 0 ? history : 0;
                    GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[into]);
                    GL11.glClearColor(0, 0, 0, 1);
                    GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                    dither.render(alphaTex, frame, fbos[into], W, H);
                    if (frame > 0) {
                        int next = 3 - history;
                        taa.render(textures[0], textures[history], velocity, W, H,
                                TemporalAntiAliasing.Params.defaults(), fbos[next]);
                        history = next;
                    }
                }
            }
            float[] result = read(fbos[history], W, H);
            double sum = 0;
            for (int i = 0; i < W * H; i++) {
                double d = result[3 * i] - alpha[3 * i];
                sum += d * d;
            }
            double rms = Math.sqrt(sum / (W * H));
            System.out.printf("[#1543 GPU] %s RMS mit TAA %.3f%n", gl.renderer(), rms);
            assertTrue(rms < 0.15, "Restrauschen " + rms);
            gl.assertNoGlError();
        }
    }

    @Test
    void imageDiffScoresIdenticalImagesExactlyAndLocatesOnePixel() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int w = 37;
            int h = 21;
            float[] a = new float[w * h * 3];
            for (int i = 0; i < a.length; i++) {
                a[i] = (i * 31 % 251) / 255f;
            }
            float[] b = a.clone();
            b[(7 * w + 13) * 3 + 1] += 1f / 255f;
            int expected = source(a, w, h);
            try (GpuImageDiff.GlPass pass = new GpuImageDiff.GlPass()) {
                GpuImageDiff.Result same = pass.compare(expected, source(a, w, h), w, h);
                assertTrue(same.ssim() == 1.0, "SSIM " + same.ssim());
                assertEquals(0, same.exitCode());
                GpuImageDiff.Result changed = pass.compare(expected, source(b, w, h), w, h);
                assertEquals(1, changed.exitCode());
                assertEquals(1, changed.changedPixels());
                assertArrayEquals(new int[]{13, 7}, changed.coordinates().get(0));
                assertEquals(GpuImageDiff.compare(a, b, w, h).ssim(), changed.ssim(), 1e-6);
            }
            gl.assertNoGlError();
        }
    }
}
