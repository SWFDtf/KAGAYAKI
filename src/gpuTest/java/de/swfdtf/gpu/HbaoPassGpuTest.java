package de.swfdtf.gpu;

import de.swfdtf.graphics.HbaoPass;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1677}: Kein Halo um Vordergrundfiguren, aber Verdeckung an nahen Kontaktkanten. */
class HbaoPassGpuTest {

    private static final int SIZE = 128;

    private static float[] render(HbaoPass pass, float near, float far) {
        float[] depth = new float[SIZE * SIZE];
        float[] normal = new float[SIZE * SIZE * 3];
        for (int i = 0; i < depth.length; i++) {
            int x = i % SIZE;
            depth[i] = x >= 48 && x < 80 ? near : far;
            normal[i * 3 + 2] = 1;
        }
        int d = GlPassSupport.texture(GL30.GL_R32F, SIZE, SIZE, GL11.GL_RED, depth);
        int n = GlPassSupport.texture(GL30.GL_RGB32F, SIZE, SIZE, GL11.GL_RGB, normal);
        int target = GlPassSupport.texture(GL30.GL_RGBA32F, SIZE, SIZE, GL11.GL_RGBA, null);
        int fbo = GlPassSupport.framebuffer(target, SIZE, SIZE);
        pass.render(d, n, fbo, 0.5f, 0.8f);
        return GlPassSupport.read(SIZE, SIZE, GL11.GL_RGBA, 4);
    }

    @Test
    void distantBackgroundStaysCleanWhileContactEdgesDarken() {
        try (GlTestContext gl = GlTestContext.create(16, 16); HbaoPass pass = new HbaoPass(SIZE, SIZE)) {
            float[] figure = render(pass, 2f, 20f);
            for (int i = 0; i < SIZE * SIZE; i++) {
                assertEquals(1.0f, figure[i * 4], 1e-3f, "Halo bei " + i % SIZE + "/" + i / SIZE);
            }
            float[] contact = render(pass, 4.8f, 5f);
            int row = SIZE / 2 * SIZE;
            assertTrue(contact[(row + 46) * 4] < 0.9f, "Kontaktschatten: " + contact[(row + 46) * 4]);
            assertEquals(1.0f, contact[(row + 8) * 4], 1e-3f);
            assertEquals(1.0f, contact[(row + 49) * 4], 1e-2f, "Denoiser verschmiert nicht über die Kante");
            gl.assertNoGlError();
        }
    }
}
