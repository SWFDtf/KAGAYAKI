package de.swfdtf.gpu;

import de.swfdtf.graphics.RoundedScissorStack;
import de.swfdtf.graphics.RoundedScissorStack.Clip;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Ziel {@code #1832} auf echter GPU: Sechsfach verschachtelte gerundete Scroll-Viewports werden mit Hardware-Scissor
 * und der Rounded-Clip-Maske im Fragment-Shader auf ein Kind-Widget angewendet, das den ganzen Bildschirm füllt;
 * das gerenderte Pixelmuster entspricht Pixel für Pixel der CPU-Referenz (0 Abweichungen, kein Ausbluten). Ein
 * zweiter Lauf mit 40 verschachtelten Clips zeigt die unbegrenzte Tiefe.
 */
class RoundedScissorStackGpuTest {

    private static final int SIZE = 256;

    private static final String FRAGMENT = "#version 330 core\nuniform sampler2D uClips;\nuniform int uCount;\n"
            + "out vec4 fragColor;\n" + RoundedScissorStack.FRAGMENT_GLSL
            + "void main() { fragColor = vec4(roundedClipMask(uClips, uCount), 0.0, 0.0, 1.0); }\n";

    private static RoundedScissorStack six() {
        RoundedScissorStack stack = new RoundedScissorStack();
        int inset = 4;
        float radius = 60f;
        for (int i = 0; i < 6; i++) {
            stack.push(new Clip(inset, inset, 248 - 2 * (inset - 4), 248 - 2 * (inset - 4), radius));
            inset += 10;
            radius -= 4f;
        }
        return stack;
    }

    private static RoundedScissorStack forty() {
        RoundedScissorStack stack = new RoundedScissorStack();
        for (int i = 0; i < 40; i++) {
            stack.push(new Clip(2 + i, 2 + i, 252 - 2 * i, 252 - 2 * i, 100f));
        }
        return stack;
    }

    private static int mismatches(GlTestContext gl, RoundedScissorStack stack, String label) {
        float[] data = stack.shaderData();
        int count = data.length / RoundedScissorStack.FLOATS_PER_CLIP;
        int clipTex = GlPassSupport.texture(GL30.GL_RGBA32F, 2 * count, 1, GL11.GL_RGBA, data);
        int target = GlPassSupport.texture(GL30.GL_R32F, SIZE, SIZE, GL11.GL_RED, null);
        GlPassSupport.framebuffer(target, SIZE, SIZE);
        GL30.glBindVertexArray(GL30.glGenVertexArrays());
        int prog = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, FRAGMENT);
        GL20.glUseProgram(prog);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, clipTex);
        GL20.glUniform1i(GL20.glGetUniformLocation(prog, "uClips"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(prog, "uCount"), count);
        GL11.glClearColor(0, 0, 0, 0);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        int[] sc = stack.scissor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(sc[0], sc[1], sc[2], sc[3]);
        long nanos = gl.gpuTimeNanos(() -> GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3));
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        float[] px = GlPassSupport.read(SIZE, SIZE, GL11.GL_RED, 1);
        gl.assertNoGlError();
        int bad = 0;
        int drawn = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                boolean gpu = px[y * SIZE + x] > 0.5f;
                drawn += gpu ? 1 : 0;
                if (gpu != stack.containsPixel(x, y)) {
                    bad++;
                }
            }
        }
        System.out.printf("[#1832 GPU] %s %s: %d Tiefe (%d Shader-Clips), %d Pixel gezeichnet, %d Abweichungen, "
                + "GPU %.3f ms%n", gl.renderer(), label, stack.depth(), count, drawn, bad, nanos / 1e6);
        return bad;
    }

    @Test
    void sixNestedRoundedViewportsMatchTheCpuReferencePixelForPixel() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            assertEquals(0, mismatches(gl, six(), "6 Viewports"));
        }
    }

    @Test
    void fortyNestedClipsStillMatchTheCpuReference() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            assertEquals(0, mismatches(gl, forty(), "40 Viewports"));
        }
    }
}
