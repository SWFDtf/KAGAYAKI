package de.swfdtf.gpu;

import de.swfdtf.graphics.PaletteDitherPass;
import de.swfdtf.graphics.PaletteDitherPass.GlPass;
import de.swfdtf.graphics.PaletteDitherPass.Palette;
import de.swfdtf.graphics.PaletteDitherPass.Threshold;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1440} auf echter GPU: Jedes von der GPU gerenderte Ausgabepixel (gelesen aus dem echten
 * {@code RGBA8}-Framebuffer) ist exakt ein Eintrag der geladenen Hex-Palette; die GPU stimmt (bis auf Rundungsgrenzen
 * der Nächste-Farbe-Suche) mit der CPU-Referenz überein.
 */
class PaletteDitherPassGpuTest {

    private static final int W = 320;
    private static final int H = 180;

    private static Palette palette(int count) {
        int[] rgb = new int[count];
        for (int i = 0; i < count; i++) {
            rgb[i] = (((i * 37 + 11) & 0xFF) << 16) | (((i * 91 + 53) & 0xFF) << 8) | ((i * 151 + 7) & 0xFF);
        }
        return Palette.of(rgb);
    }

    private static int[] image() {
        Random random = new Random(1440L);
        int[] px = new int[W * H];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int b = (int) (127.5 + 127.5 * Math.sin((x + y) * 0.07)) + random.nextInt(9) - 4;
                px[y * W + x] = 0xFF000000 | ((x * 255 / (W - 1)) << 16) | ((y * 255 / (H - 1)) << 8)
                        | Math.max(0, Math.min(255, b));
            }
        }
        return px;
    }

    @Test
    void gpuOutputPixelsAreExactlyPaletteColorsAndMatchTheCpuReference() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int[] src = image();
            ByteBuffer upload = MemoryUtil.memAlloc(W * H * 4);
            for (int p : src) {
                upload.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) 0xFF);
            }
            upload.flip();
            int srcTex = texture(W, H, upload);
            int dstTex = texture(W, H, null);
            int fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, dstTex, 0);
            assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);

            for (int colors : new int[]{16, 64, 256}) {
                Palette palette = palette(colors);
                Set<Integer> allowed = new HashSet<>();
                for (int i = 0; i < colors; i++) {
                    allowed.add(palette.color(i));
                }
                for (Threshold t : Threshold.values()) {
                    float spread = palette.defaultSpread();
                    try (GlPass pass = new GlPass(palette, t, spread)) {
                        long nanos = gl.gpuTimeNanos(() -> pass.render(srcTex, W, H, fbo));
                        gl.assertNoGlError();
                        int[] gpu = read(fbo);
                        int[] cpu = PaletteDitherPass.apply(src, W, H, palette, t, spread);
                        int outside = 0;
                        int diff = 0;
                        for (int i = 0; i < gpu.length; i++) {
                            if (!allowed.contains(gpu[i])) {
                                outside++;
                            }
                            if (gpu[i] != cpu[i]) {
                                diff++;
                            }
                        }
                        System.out.printf("[#1440 GPU] %s: %d Farben, %s: %d/%d Pixel ausserhalb der Palette, "
                                        + "%d Abweichungen zur CPU, GPU %.3f ms%n", gl.renderer(), colors, t, outside,
                                gpu.length, diff, nanos / 1e6);
                        assertEquals(0, outside, "alle GPU-Pixel exakt in der Palette (" + colors + ", " + t + ")");
                        assertTrue(diff < gpu.length / 1000, "GPU = CPU-Referenz bis auf Rundungsgrenzen: " + diff);
                    }
                }
            }
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(new int[]{srcTex, dstTex});
            MemoryUtil.memFree(upload);
        }
    }

    private static int texture(int w, int h, ByteBuffer data) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, data);
        return tex;
    }

    private static int[] read(int fbo) {
        ByteBuffer buf = MemoryUtil.memAlloc(W * H * 4);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0);
        int[] out = new int[W * H];
        for (int i = 0; i < out.length; i++) {
            out[i] = ((buf.get(4 * i) & 0xFF) << 16) | ((buf.get(4 * i + 1) & 0xFF) << 8) | (buf.get(4 * i + 2) & 0xFF);
        }
        MemoryUtil.memFree(buf);
        return out;
    }
}
