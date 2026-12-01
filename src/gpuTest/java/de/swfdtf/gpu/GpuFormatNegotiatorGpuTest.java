package de.swfdtf.gpu;

import de.swfdtf.core.GpuFormatNegotiator;
import de.swfdtf.core.InMemoryVfsSource;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Formatverhandlung gegen die echten Extensions des GL-Kontexts ({@code #5446}). */
class GpuFormatNegotiatorGpuTest {

    private static final int GL_COMPRESSED_RGBA_S3TC_DXT5_EXT = 0x83F3;

    @Test
    void negotiatesAgainstRealContextAndUploadsChosenCompressedBlock() throws Exception {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            GpuFormatNegotiator.Capabilities caps = GpuFormatNegotiator.Capabilities.fromCurrentGlContext();
            gl.assertNoGlError();
            InMemoryVfsSource archive = new InMemoryVfsSource("vpak");
            for (GpuFormatNegotiator.TextureFormat f : GpuFormatNegotiator.TextureFormat.values()) {
                archive.write("textures/bg" + f.suffix(), new byte[16]);
            }

            GpuFormatNegotiator.Selection sel = new GpuFormatNegotiator(null).load(archive, "textures/bg", caps);
            System.out.println("GPU-Format: " + caps.api() + " " + caps.major() + "." + caps.minor()
                    + " -> " + sel.format() + " " + sel.chain());

            assertTrue(caps.extensions().size() > 0);
            assertNull(GpuFormatNegotiator.unsupportedReason(sel.format(), caps));
            assertEquals(GpuFormatNegotiator.supportedChain(caps).get(0), sel.format());
            if (sel.format() == GpuFormatNegotiator.TextureFormat.S3TC) {
                // Ein 4×4-DXT5-Block (16 Bytes) muss sich ohne GL-Fehler hochladen lassen.
                int tex = GL11.glGenTextures();
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
                ByteBuffer block = MemoryUtil.memAlloc(16);
                try {
                    block.put(sel.data()).flip();
                    GL13.glCompressedTexImage2D(GL11.GL_TEXTURE_2D, 0, GL_COMPRESSED_RGBA_S3TC_DXT5_EXT, 4, 4, 0,
                            block);
                    gl.assertNoGlError();
                } finally {
                    MemoryUtil.memFree(block);
                    GL11.glDeleteTextures(tex);
                }
            }
        }
    }
}
