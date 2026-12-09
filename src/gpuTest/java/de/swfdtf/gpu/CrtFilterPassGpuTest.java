package de.swfdtf.gpu;

import de.swfdtf.graphics.CrtFilterPass;
import de.swfdtf.graphics.CrtFilterPass.GlPass;
import de.swfdtf.graphics.CrtFilterPass.Mask;
import de.swfdtf.graphics.CrtFilterPass.Settings;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1439} auf echter GPU: Der Masken-Moiré-Test bei 1080p, 1440p und 4K läuft am echten GPU-Ergebnis
 * ({@code RGBA32F}-Framebuffer): gleichmäßige Luminanz, keine Spektralanteile unterhalb der halben
 * Masken-Grundfrequenz; die GPU stimmt mit der CPU-Referenz überein.
 */
class CrtFilterPassGpuTest {

    private static final int SW = 320;
    private static final int SH = 180;

    @Test
    void gpuMaskShowsNoInterferenceFringesAtFullHdQhdAndUhd() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] gray = new float[SW * SH * 3];
            Arrays.fill(gray, 0.5f);
            int srcTex = texture(SW, SH, GL30.GL_RGBA16F, gray, true);
            try (GlPass pass = new GlPass()) {
                int[][] resolutions = {{1920, 1080}, {2560, 1440}, {3840, 2160}};
                for (Mask mask : new Mask[]{Mask.APERTURE_GRILLE, Mask.SHADOW_MASK}) {
                    Settings s = Settings.maskOnly(mask, 0.6f, 0.5f);
                    for (int[] res : resolutions) {
                        int w = res[0];
                        int h = res[1];
                        int dst = texture(w, h, GL30.GL_RGBA32F, null, false);
                        int fbo = fbo(dst);
                        long nanos = gl.gpuTimeNanos(() -> pass.render(srcTex, SW, SH, s, fbo, w, h));
                        gl.assertNoGlError();
                        float[] gpu = read(fbo, w, h);
                        float[] cpu = CrtFilterPass.apply(gray, SW, SH, w, h, s);
                        double maxDiff = 0.0;
                        for (int i = 0; i < gpu.length; i++) {
                            maxDiff = Math.max(maxDiff, Math.abs(gpu[i] - cpu[i]));
                        }
                        double[] l = luma(gpu, w * h);
                        double ex = lowBand(profile(l, w, h, true), CrtFilterPass.triadPitch(w, s));
                        double ey = lowBand(profile(l, w, h, false), CrtFilterPass.scanlinePitch(h, SH));
                        double mean = Arrays.stream(l).sum() / l.length;
                        System.out.printf("[#1439 GPU] %s %s %dx%d: GPU %.3f ms; Niederband-Energie x=%.2e y=%.2e; "
                                        + "Mittel-Luma %.4f; max. |GPU-CPU| = %.2e%n", gl.renderer(), mask, w, h,
                                nanos / 1e6, ex, ey, mean, maxDiff);
                        assertTrue(ex < 1e-6, mask + " " + w + "x" + h + ": Interferenzstreifen in x: " + ex);
                        assertTrue(ey < 1e-6, mask + " " + w + "x" + h + ": Interferenzstreifen in y: " + ey);
                        assertEquals(0.5, mean, 0.005, "mittlere Luminanz bleibt erhalten");
                        assertTrue(maxDiff < 2e-3, "GPU = CPU-Referenz: " + maxDiff);
                        GL30.glDeleteFramebuffers(fbo);
                        GL11.glDeleteTextures(dst);
                    }
                }
            }
            GL11.glDeleteTextures(srcTex);
        }
    }

    @Test
    void gpuFullEffectChainMatchesTheCpuReference() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] src = new float[SW * SH * 3];
            for (int y = 0; y < SH; y++) {
                for (int x = 0; x < SW; x++) {
                    for (int c = 0; c < 3; c++) {
                        src[(y * SW + x) * 3 + c] = ((x / 8 + y / 8 + c) % 3) * 0.4f + (x % 40 == 0 ? 0.2f : 0.0f);
                    }
                }
            }
            int srcTex = texture(SW, SH, GL30.GL_RGBA16F, src, true);
            int w = 1920;
            int h = 1080;
            int dst = texture(w, h, GL30.GL_RGBA32F, null, false);
            int fbo = fbo(dst);
            Settings s = Settings.defaults();
            try (GlPass pass = new GlPass()) {
                long best = Long.MAX_VALUE;
                for (int run = 0; run < 20; run++) {
                    long nanos = gl.gpuTimeNanos(() -> pass.render(srcTex, SW, SH, s, fbo, w, h));
                    best = Math.min(best, nanos);
                }
                gl.assertNoGlError();
                float[] gpu = read(fbo, w, h);
                float[] cpu = CrtFilterPass.apply(src, SW, SH, w, h, s);
                int bad = 0;
                double maxDiff = 0.0;
                for (int i = 0; i < gpu.length; i++) {
                    double d = Math.abs(gpu[i] - cpu[i]);
                    maxDiff = Math.max(maxDiff, d);
                    if (d > 5e-3) {
                        bad++;
                    }
                }
                System.out.printf("[#1439 GPU] %s Standard 1080p: best-of-20 GPU %.3f ms; %d von %d Werten "
                        + "weichen > 5e-3 ab (max. %.3f)%n", gl.renderer(), best / 1e6, bad, gpu.length, maxDiff);
                assertTrue(bad < gpu.length / 1000, "GPU = CPU-Referenz: " + bad);
            }
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(new int[]{srcTex, dst});
        }
    }

    private static double[] luma(float[] rgb, int n) {
        double[] l = new double[n];
        for (int i = 0; i < n; i++) {
            l[i] = 0.2126 * rgb[3 * i] + 0.7152 * rgb[3 * i + 1] + 0.0722 * rgb[3 * i + 2];
        }
        return l;
    }

    private static double[] profile(double[] l, int w, int h, boolean axisX) {
        double[] p = new double[axisX ? w : h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                p[axisX ? x : y] += l[y * w + x] / (axisX ? h : w);
            }
        }
        return p;
    }

    /** Relative Leistung unterhalb der halben Masken-Grundfrequenz (Hann-Fenster, Mittelwert entfernt). */
    private static double lowBand(double[] signal, double period) {
        int n = signal.length;
        double mean = Arrays.stream(signal).sum() / n;
        double[] win = new double[n];
        double winSum = 0.0;
        for (int i = 0; i < n; i++) {
            double w = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * (i + 0.5) / n);
            win[i] = (signal[i] - mean) * w;
            winSum += w;
        }
        int kMax = (int) Math.floor(n * 0.5 / period);
        double energy = 0.0;
        for (int k = 1; k < kMax; k++) {
            double re = 0.0;
            double im = 0.0;
            double step = 2.0 * Math.PI * k / n;
            for (int i = 0; i < n; i++) {
                re += win[i] * Math.cos(step * i);
                im -= win[i] * Math.sin(step * i);
            }
            energy += re * re + im * im;
        }
        return energy / (winSum * winSum * mean * mean);
    }

    private static int texture(int w, int h, int internalFormat, float[] rgb, boolean linear) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        int filter = linear ? GL11.GL_LINEAR : GL11.GL_NEAREST;
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        if (rgb == null) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, w, h, 0, GL11.GL_RGBA, GL11.GL_FLOAT,
                    (FloatBuffer) null);
        } else {
            FloatBuffer fb = MemoryUtil.memAllocFloat(w * h * 4);
            for (int i = 0; i < w * h; i++) {
                fb.put(rgb[3 * i]).put(rgb[3 * i + 1]).put(rgb[3 * i + 2]).put(1.0f);
            }
            fb.flip();
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, w, h, 0, GL11.GL_RGBA, GL11.GL_FLOAT, fb);
            MemoryUtil.memFree(fb);
        }
        return tex;
    }

    private static int fbo(int texture) {
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        return fbo;
    }

    private static float[] read(int fbo, int w, int h) {
        FloatBuffer buf = MemoryUtil.memAllocFloat(w * h * 4);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
        GL11.glReadPixels(0, 0, w, h, GL11.GL_RGBA, GL11.GL_FLOAT, buf);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0);
        float[] out = new float[w * h * 3];
        for (int i = 0; i < w * h; i++) {
            out[3 * i] = buf.get(4 * i);
            out[3 * i + 1] = buf.get(4 * i + 1);
            out[3 * i + 2] = buf.get(4 * i + 2);
        }
        MemoryUtil.memFree(buf);
        return out;
    }
}
