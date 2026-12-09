package de.swfdtf.gpu;

import de.swfdtf.graphics.CubeLut3DPass;
import de.swfdtf.graphics.CubeLut3DPass.GlPass;
import de.swfdtf.graphics.CubeLut3DPass.Lut;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.Locale;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1449} auf echter GPU: Die Identity-33×33×33-{@code .cube}-Datei (als {@code GL_TEXTURE_3D}) liefert
 * im Round-Trip über echte {@code RGBA8}-, {@code RGBA16F}- und {@code RGBA32F}-Framebuffer 0 Bit Abweichung; eine
 * nicht-identische LUT stimmt mit der CPU-Referenz überein.
 */
class CubeLut3DPassGpuTest {

    private static final int W = 256;
    private static final int H = 256;

    @Test
    void identityCubeRoundTripsRgb8AndHdrBuffersWithZeroBitDeviation() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            Lut lut = CubeLut3DPass.parse(CubeLut3DPass.toCube(CubeLut3DPass.identity(33)));
            try (GlPass pass = new GlPass(lut)) {
                // --- RGB8 ---
                byte[] bytes = new byte[W * H * 4];
                for (int i = 0; i < W * H; i++) {
                    bytes[i * 4] = (byte) (i & 0xFF);
                    bytes[i * 4 + 1] = (byte) ((i * 7 + (i >> 8)) & 0xFF);
                    bytes[i * 4 + 2] = (byte) ((i * 13 + 5 * (i >> 8)) & 0xFF);
                    bytes[i * 4 + 3] = (byte) 0xFF;
                }
                int src8 = textureRgba8(bytes);
                int dst8 = target(GL11.GL_RGBA8, GL11.GL_UNSIGNED_BYTE);
                int fbo8 = fbo(dst8);
                long nanos = gl.gpuTimeNanos(() -> pass.render(src8, W, H, fbo8));
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo8);
                byte[] out8 = readBytes();
                gl.assertNoGlError();
                int dev8 = 0;
                for (int i = 0; i < bytes.length; i++) {
                    if (bytes[i] != out8[i]) {
                        dev8++;
                    }
                }
                System.out.printf("[#1449 GPU] %s: RGB8 33^3 identity, %d Abweichungen von %d Bytes, GPU %.3f ms%n",
                        gl.renderer(), dev8, bytes.length, nanos / 1e6);
                assertEquals(0, dev8, "RGB8: 0 Bit Abweichung auf der GPU");

                // --- HDR: alle endlichen Halbfloat-Muster, auch >1, <0 und -0,0 ---
                float[] hdr = new float[W * H * 4];
                for (int i = 0; i < W * H; i++) {
                    hdr[i * 4] = finiteHalf(i);
                    hdr[i * 4 + 1] = finiteHalf((i * 7 + 3) & 0xFFFF);
                    hdr[i * 4 + 2] = finiteHalf((i * 13 + 11) & 0xFFFF);
                    hdr[i * 4 + 3] = 1.0f;
                }
                for (int format : new int[]{GL30.GL_RGBA16F, GL30.GL_RGBA32F}) {
                    int srcF = textureFloat(format, hdr);
                    int dstF = target(format, GL11.GL_FLOAT);
                    int fboF = fbo(dstF);
                    pass.render(srcF, W, H, fboF);
                    GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fboF);
                    float[] outF = readFloats();
                    gl.assertNoGlError();
                    int devF = 0;
                    for (int i = 0; i < hdr.length; i++) {
                        if (Float.floatToRawIntBits(hdr[i]) != Float.floatToRawIntBits(outF[i])) {
                            devF++;
                        }
                    }
                    System.out.printf("[#1449 GPU] HDR %s: %d Bit-Abweichungen von %d Werten%n",
                            format == GL30.GL_RGBA16F ? "RGBA16F" : "RGBA32F", devF, hdr.length);
                    assertEquals(0, devF, "HDR 0x" + Integer.toHexString(format) + ": 0 Bit Abweichung auf der GPU");
                    GL30.glDeleteFramebuffers(fboF);
                    GL11.glDeleteTextures(new int[]{srcF, dstF});
                }
                GL30.glDeleteFramebuffers(fbo8);
                GL11.glDeleteTextures(new int[]{src8, dst8});
            }
        }
    }

    @Test
    void nonIdentityLutMatchesTheCpuReferenceOnTheGpu() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int n = 17;
            StringBuilder sb = new StringBuilder("LUT_3D_SIZE " + n + "\n");
            for (int b = 0; b < n; b++) {
                for (int g = 0; g < n; g++) {
                    for (int r = 0; r < n; r++) {
                        double fr = r / (double) (n - 1);
                        double fg = g / (double) (n - 1);
                        double fb = b / (double) (n - 1);
                        // Nichtlinear: Gamma + Kanalmischung
                        sb.append(String.format(Locale.ROOT, "%.8f %.8f %.8f%n", Math.pow(fr, 0.8) * 0.9 + 0.1 * fg,
                                Math.pow(fg, 1.2) * 0.8 + 0.2 * fb, 1.0 - 0.7 * fb * fr));
                    }
                }
            }
            Lut lut = CubeLut3DPass.parse(sb.toString());
            Random random = new Random(1449L);
            float[] rgba = new float[W * H * 4];
            for (int i = 0; i < rgba.length; i += 4) {
                rgba[i] = random.nextFloat() * 1.5f - 0.1f;
                rgba[i + 1] = random.nextFloat();
                rgba[i + 2] = random.nextFloat();
                rgba[i + 3] = 1.0f;
            }
            float[] cpu = CubeLut3DPass.applyHdr(lut, rgba);
            try (GlPass pass = new GlPass(lut)) {
                int src = textureFloat(GL30.GL_RGBA32F, rgba);
                int dst = target(GL30.GL_RGBA32F, GL11.GL_FLOAT);
                int fbo = fbo(dst);
                pass.render(src, W, H, fbo);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                float[] gpu = readFloats();
                gl.assertNoGlError();
                float max = 0.0f;
                for (int i = 0; i < gpu.length; i++) {
                    max = Math.max(max, Math.abs(gpu[i] - cpu[i]));
                }
                System.out.printf("[#1449 GPU] nicht-identische LUT: max. Abweichung GPU/CPU %.3e%n", max);
                assertTrue(max < 1e-5f, "GPU = CPU-Referenz: " + max);
                GL30.glDeleteFramebuffers(fbo);
                GL11.glDeleteTextures(new int[]{src, dst});
            }
        }
    }

    private static float finiteHalf(int bits) {
        float f = Float.float16ToFloat((short) bits);
        return Float.isFinite(f) ? f : 0.0f;
    }

    private static void params() {
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL30.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL30.GL_CLAMP_TO_EDGE);
    }

    private static int textureRgba8(byte[] data) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        params();
        ByteBuffer bb = MemoryUtil.memAlloc(data.length);
        bb.put(data).flip();
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, W, H, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, bb);
        MemoryUtil.memFree(bb);
        return tex;
    }

    private static int textureFloat(int internalFormat, float[] data) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        params();
        FloatBuffer fb = MemoryUtil.memAllocFloat(data.length);
        fb.put(data).flip();
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, W, H, 0, GL11.GL_RGBA, GL11.GL_FLOAT, fb);
        MemoryUtil.memFree(fb);
        return tex;
    }

    private static int target(int internalFormat, int type) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        params();
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, W, H, 0, GL11.GL_RGBA, type, (ByteBuffer) null);
        return tex;
    }

    private static int fbo(int tex) {
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);
        assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        return fbo;
    }

    private static byte[] readBytes() {
        ByteBuffer bb = MemoryUtil.memAlloc(W * H * 4);
        GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, bb);
        byte[] out = new byte[W * H * 4];
        bb.get(out);
        MemoryUtil.memFree(bb);
        return out;
    }

    private static float[] readFloats() {
        FloatBuffer fb = MemoryUtil.memAllocFloat(W * H * 4);
        GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_FLOAT, fb);
        float[] out = new float[W * H * 4];
        fb.get(out);
        MemoryUtil.memFree(fb);
        return out;
    }
}
