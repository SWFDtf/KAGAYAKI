package de.swfdtf.gpu;

import de.swfdtf.graphics.ContactShadowPass;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1651} auf echter GPU: Der Fragment-Shader {@link ContactShadowPass#FRAGMENT_GLSL} (8-Schritt-Raymarch
 * im {@code R32F}-Tiefenpuffer) liefert dieselbe Kontakt-Verdunklung wie die CPU-Referenz; ein Prop unterhalb der
 * Shadow-Map-Texelgröße verdunkelt den Boden an seinem Kontaktpunkt sichtbar.
 */
class ContactShadowPassGpuTest {

    private static final int W = 64;
    private static final int H = 32;
    private static final double PPU = 210.0;

    @Test
    void gpuContactShadowMatchesCpuAndDarkensTheContactLine() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] depth = new float[W * H];
            Arrays.fill(depth, 10f);
            for (int y = 12; y < 18; y++) {
                for (int x = 20; x < 26; x++) {
                    depth[y * W + x] = 9.94f;
                }
            }
            ContactShadowPass pass = new ContactShadowPass(0.1, PPU, 0.005, 0.5, 1.0);
            double[] dir = {0.6, 0.0, -0.8};
            float[] cpu = pass.render(depth, W, H, dir[0], dir[1], dir[2]);

            int depthTex = GlPassSupport.texture(GL30.GL_R32F, W, H, GL11.GL_RED, depth);
            int target = GlPassSupport.texture(GL30.GL_R32F, W, H, GL11.GL_RED, null);
            GlPassSupport.framebuffer(target, W, H);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            int prog = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, ContactShadowPass.FRAGMENT_GLSL);
            GL20.glUseProgram(prog);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTex);
            GL20.glUniform1i(GL20.glGetUniformLocation(prog, "uDepth"), 0);
            GL20.glUniform3f(GL20.glGetUniformLocation(prog, "uDir"), (float) dir[0], (float) dir[1], (float) dir[2]);
            GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uRayLength"), (float) pass.rayLength());
            GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uPixelsPerUnit"), (float) pass.pixelsPerUnit());
            GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uBias"), (float) pass.bias());
            GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uThickness"), (float) pass.thickness());
            GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uStrength"), (float) pass.strength());
            long nanos = gl.gpuTimeNanos(() -> GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3));
            float[] gpu = GlPassSupport.read(W, H, GL11.GL_RED, 1);
            gl.assertNoGlError();

            int mismatches = 0;
            float contact = gpu[14 * W + 19];
            for (int i = 0; i < gpu.length; i++) {
                if (Math.abs(gpu[i] - cpu[i]) > 1e-4f) {
                    mismatches++;
                }
            }
            System.out.printf("[#1651 GPU] %s: %dx%d Raymarch %.3f ms, %d Abweichungen zur CPU, "
                    + "Kontaktpixel %.3f%n", gl.renderer(), W, H, nanos / 1e6, mismatches, contact);
            assertEquals(0, mismatches, "GPU = CPU-Referenz");
            assertTrue(contact <= 0.6f, "sichtbare Kontakt-Verdunklung auf der GPU: " + contact);
            assertEquals(1.0f, gpu[14 * W + 5], 1e-6f);
        }
    }
}
