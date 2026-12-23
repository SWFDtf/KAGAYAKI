package de.swfdtf.gpu;

import de.swfdtf.graphics.Framebuffer;
import de.swfdtf.graphics.FramebufferProbe;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Histogramm und Pipette auf echtem GL-Readback eines Framebuffers {@code #1381} und {@code #1399}. */
class FramebufferProbeGpuTest {

    private static final int SIZE = 64;

    @Test
    void whiteQuadReadbackLandsInLumaBinOne() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            Framebuffer fbo = new Framebuffer(SIZE, SIZE);
            fbo.init();
            try {
                fbo.bind();
                GL11.glClearColor(1.0f, 1.0f, 1.0f, 1.0f);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                byte[] pixels = fbo.readPixelsRgba();
                int[] histogram = FramebufferProbe.lumaHistogram(pixels);
                assertEquals(SIZE * SIZE, histogram[255], "vollweißer Quad bei Luminanz 1.0");
                gl.assertNoGlError();
            } finally {
                fbo.unbind();
                fbo.dispose();
            }
        }
    }

    @Test
    void eyedropperReadsKnownColorFromFramebufferWithinOneLevel() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            Framebuffer fbo = new Framebuffer(SIZE, SIZE);
            fbo.init();
            try {
                fbo.bind();
                GL11.glClearColor(0x12 / 255.0f, 0x34 / 255.0f, 0x56 / 255.0f, 1.0f);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                byte[] pixels = fbo.readPixelsRgba();
                int[] rgb = FramebufferProbe.sampleRgb(pixels, SIZE, SIZE, 10.5f, 20.5f, 1.0f);
                assertTrue(Math.abs(rgb[0] - 0x12) <= 1, "Rot " + rgb[0]);
                assertTrue(Math.abs(rgb[1] - 0x34) <= 1, "Grün " + rgb[1]);
                assertTrue(Math.abs(rgb[2] - 0x56) <= 1, "Blau " + rgb[2]);
                gl.assertNoGlError();
            } finally {
                fbo.unbind();
                fbo.dispose();
            }
        }
    }
}
