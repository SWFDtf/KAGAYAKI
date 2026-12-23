package de.swfdtf.gpu;

import de.swfdtf.graphics.TextureManager;
import de.swfdtf.tools.AssetLatencyHistogram;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1287}: Laden einer 4K-PNG zeigt Dekodierung und Upload getrennt. */
class AssetLatencyHistogramGpuTest {

    @Test
    void fourKPngShowsDecodeAndUploadMillisecondsSeparately(@TempDir Path dir) throws Exception {
        int width = 3840;
        int height = 2160;
        byte[] rgba = new byte[width * height * 4];
        for (int i = 0; i < rgba.length; i++) {
            rgba[i] = (byte) (i * 31);
        }
        Path png = dir.resolve("big.png");
        TextureManager.writePng(png, width, height, rgba);
        AssetLatencyHistogram histogram = new AssetLatencyHistogram();
        var decoded = histogram.decodeAsync(png, ForkJoinPool.commonPool()).get(60, TimeUnit.SECONDS);
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, width, height, 0, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            var load = histogram.upload(decoded, AssetLatencyHistogram.glSubImageUploader());
            gl.assertNoGlError();
            GL11.glDeleteTextures(texture);
            System.out.println(load.format());
            assertTrue(load.decodeNanos() > 0 && load.uploadNanos() > 0);
            assertTrue(histogram.render().contains("| Dekodierung "));
            assertTrue(histogram.render().contains("| Upload "));
        }
    }
}
