package de.swfdtf.gpu;

import de.swfdtf.core.NativeResourceLeakDetector;
import de.swfdtf.graphics.Texture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echter OpenGL-4.1-Akzeptanztest für {@link NativeResourceLeakDetector} ({@code #3234}).
 */
class NativeResourceLeakGpuTest {

    @RegisterExtension
    final GpuNativeResourceLeakExtension leakExtension = new GpuNativeResourceLeakExtension();

    @Test
    void realGlTexturesAndDirectBuffersReportZeroLeaksAfterDisposal(NativeResourceLeakDetector detector) {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            byte[] pixels = new byte[4 * 4 * 4];
            for (int i = 0; i < pixels.length; i += 4) {
                pixels[i] = (byte) 255;
                pixels[i + 1] = (byte) 128;
                pixels[i + 2] = (byte) 64;
                pixels[i + 3] = (byte) 255;
            }
            Texture texture = Texture.createFromRgba(4, 4, pixels, false, "gpu-leak-test");
            assertTrue(GL11.glIsTexture(texture.getTextureId()));

            ByteBuffer staging = detector.allocByteBuffer(1024, "gpu-staging");
            staging.putInt(0, 0xCAFEBABE);
            detector.free(staging);

            texture.dispose();
            gl.assertNoGlError();
        }
        NativeResourceLeakDetector.LeakReport report = leakExtension.consumeReport();
        assertFalse(report.hasLeaks(), report.formatReport());
        assertEquals(0L, report.leakedByteBufferCount());
        assertEquals(0L, report.leakedGlTextureCount());
    }

    @Test
    void unfreedGlTextureAndBufferAreFlaggedInRealContext(NativeResourceLeakDetector detector) {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int rawTex = detector.glGenTexture("forgotten-real-tex");
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, rawTex);
            ByteBuffer rawBuf = detector.allocByteBuffer(64, "forgotten-real-buf");
            assertTrue(GL11.glIsTexture(rawTex));
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);

            NativeResourceLeakDetector.LeakReport report = leakExtension.consumeReport();
            try {
                assertEquals(1L, report.leakedGlTextureCount(), report.formatReport());
                assertEquals(1L, report.leakedByteBufferCount(), report.formatReport());
            } finally {
                GL11.glDeleteTextures(rawTex);
                org.lwjgl.system.MemoryUtil.memFree(rawBuf);
                gl.assertNoGlError();
            }
        }
    }
}
