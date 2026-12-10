package de.swfdtf.gpu;

import de.swfdtf.graphics.PortalStencilPass;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #3844} auf echter GPU: Die Stencil-/Tiefenmaskierung aus {@link PortalStencilPass} lässt zwei
 * verschachtelte Portale nur innerhalb ihrer Öffnung den jeweils dahinterliegenden Sektor zeigen (obwohl dessen
 * Geometrie näher an der Kamera liegt als die Wand), stellt Stencil auf {@code 0} und die Portal-Tiefe wieder her.
 */
class PortalStencilGpuTest {

    private static final int SIZE = 64;

    private static final String VERTEX = """
            #version 330 core
            uniform vec4 uRect;
            uniform float uZ;
            void main() {
                vec2 c = vec2(float(gl_VertexID & 1), float((gl_VertexID >> 1) & 1));
                gl_Position = vec4(mix(uRect.xy, uRect.zw, c), uZ, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            uniform vec4 uColor;
            out vec4 oColor;
            void main() { oColor = uColor; }
            """;

    private static void quad(int prog, float[] rect, float z, float[] color) {
        GL20.glUniform4f(GL20.glGetUniformLocation(prog, "uRect"), rect[0], rect[1], rect[2], rect[3]);
        GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uZ"), z);
        GL20.glUniform4f(GL20.glGetUniformLocation(prog, "uColor"), color[0], color[1], color[2], 1f);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
    }

    /** Zeichnet eine Rekursionsstufe: Portal markieren, Tiefe löschen, Sektor zeichnen, Tiefe sichern. */
    private static void level(int prog, int depth, float[] portal, float portalZ, Runnable sector) {
        List<PortalStencilPass.Step> steps = PortalStencilPass.steps(depth);
        PortalStencilPass.apply(steps.get(0));
        quad(prog, portal, portalZ, new float[]{1, 1, 1});
        PortalStencilPass.apply(steps.get(1));
        quad(prog, portal, 1.0f, new float[]{1, 1, 1});
        PortalStencilPass.apply(steps.get(2));
        sector.run();
        PortalStencilPass.apply(steps.get(3));
        quad(prog, portal, portalZ, new float[]{1, 1, 1});
        PortalStencilPass.reset();
    }

    private static int[] pixels() {
        ByteBuffer bb = ByteBuffer.allocateDirect(SIZE * SIZE * 4);
        GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, bb);
        int[] out = new int[SIZE * SIZE];
        for (int i = 0; i < out.length; i++) {
            int r = bb.get(i * 4) & 0xFF;
            int g = bb.get(i * 4 + 1) & 0xFF;
            int b = bb.get(i * 4 + 2) & 0xFF;
            out[i] = r > 200 ? 'R' : g > 200 ? 'G' : b > 200 ? 'B' : '.';
        }
        return out;
    }

    @Test
    void nestedPortalsRevealEachSectorOnlyInsideTheirOpeningAndRestoreStencilAndDepth() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            int tex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, SIZE, SIZE, 0, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            int rbo = GL30.glGenRenderbuffers();
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, rbo);
            GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL30.GL_DEPTH24_STENCIL8, SIZE, SIZE);
            int fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);
            GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_STENCIL_ATTACHMENT,
                    GL30.GL_RENDERBUFFER, rbo);
            assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
            GL11.glViewport(0, 0, SIZE, SIZE);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            int prog = GlPassSupport.program(VERTEX, FRAGMENT);
            GL20.glUseProgram(prog);

            GL11.glClearColor(0, 0, 0, 1);
            GL11.glClearDepth(1.0);
            GL11.glClearStencil(0);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL30.GL_STENCIL_BUFFER_BIT);

            float[] full = {-1, -1, 1, 1};
            float[] portal1 = {-0.5f, -0.5f, 0.5f, 0.5f};
            float[] portal2 = {-0.2f, -0.2f, 0.2f, 0.2f};
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LESS);
            quad(prog, full, 0.0f, new float[]{1, 0, 0}); // Außenwelt (Wand) in Rot

            level(prog, 0, portal1, 0.0f, () -> {
                // Sektor 1: Blau liegt NÄHER als die Wand; ohne Maske würde es das ganze Bild überdecken
                quad(prog, full, -0.5f, new float[]{0, 0, 1});
                level(prog, 1, portal2, -0.6f, () -> quad(prog, full, -0.7f, new float[]{0, 1, 0}));
            });

            int[] px = pixels();
            int red = 0;
            int blue = 0;
            int green = 0;
            for (int p : px) {
                red += p == 'R' ? 1 : 0;
                blue += p == 'B' ? 1 : 0;
                green += p == 'G' ? 1 : 0;
            }
            assertEquals('G', px[32 * SIZE + 32], "Mitte: Sektor 2 durch beide Portale");
            assertEquals('B', px[32 * SIZE + 20], "Ring zwischen den Portalen: Sektor 1");
            assertEquals('R', px[5 * SIZE + 5], "außerhalb: Außenwelt");
            assertEquals(SIZE * SIZE - 32 * 32, red, "Außenwelt exakt außerhalb von Portal 1");
            assertEquals(32 * 32, blue + green, "Sektoren exakt innerhalb von Portal 1");
            assertTrue(green > 100 && green < blue, "Portal 2 ist die kleinere Öffnung: " + green + "/" + blue);

            ByteBuffer st = ByteBuffer.allocateDirect(SIZE * SIZE);
            GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_STENCIL_INDEX, GL11.GL_UNSIGNED_BYTE, st);
            int nonZero = 0;
            for (int i = 0; i < SIZE * SIZE; i++) {
                nonZero += st.get(i) != 0 ? 1 : 0;
            }
            assertEquals(0, nonZero, "Stencil nach Rückbau überall 0");

            FloatBuffer depth = ByteBuffer.allocateDirect(SIZE * SIZE * 4).order(ByteOrder.nativeOrder())
                    .asFloatBuffer();
            GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, depth);
            assertEquals(0.5f, depth.get(32 * SIZE + 32), 1e-3f, "Portal-Tiefe in der Öffnung wiederhergestellt");
            assertEquals(0.5f, depth.get(5 * SIZE + 5), 1e-3f, "Wand-Tiefe außerhalb unverändert");
            gl.assertNoGlError();
            System.out.printf("[#3844 GPU] %s: Rot %d, Blau %d, Grün %d, Stencil-Reste %d%n", gl.renderer(), red,
                    blue, green, nonZero);
        }
    }
}
