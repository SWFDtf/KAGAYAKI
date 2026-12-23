package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Depth-Peeling für halbtransparente 2D-Layer zwischen 3D-Geometrie ({@code #1671}): Jede Runde hält die vorderste
 * noch nicht verarbeitete Schicht vor der opaken Tiefe fest; die Schichten werden von vorn nach hinten über das opake
 * Bild komponiert, unabhängig von der Zeichenreihenfolge.
 *
 * <p>Der Fragment-Shader der transparenten Geometrie bindet {@link #GLSL} ein, ruft zuerst {@code peel()} auf und gibt
 * premultiplied Alpha aus.</p>
 */
public final class DepthPeelingPass implements AutoCloseable {

    /** Textureinheit der vorherigen Peel-Tiefe ({@code uPeelDepth}). */
    public static final int PEEL_UNIT = 6;
    /** Textureinheit der opaken Tiefe ({@code uOpaqueDepth}). */
    public static final int OPAQUE_UNIT = 7;

    /** GLSL-Baustein {@code void peel()}. */
    public static final String GLSL = """
            uniform sampler2D uPeelDepth;
            uniform sampler2D uOpaqueDepth;
            void peel() {
                ivec2 px = ivec2(gl_FragCoord.xy);
                if (gl_FragCoord.z <= texelFetch(uPeelDepth, px, 0).r + 1e-6
                        || gl_FragCoord.z >= texelFetch(uOpaqueDepth, px, 0).r) {
                    discard;
                }
            }
            """;

    private static final String UNDER = """
            #version 330 core
            uniform sampler2D uSource;
            out vec4 fragColor;
            void main() {
                fragColor = texelFetch(uSource, ivec2(gl_FragCoord.xy), 0);
            }
            """;

    private final int width;
    private final int height;
    private final int layers;
    private final int[] depth = new int[2];
    private final int[] color = new int[2];
    private final int[] fbos = new int[2];
    private final int program = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, UNDER);
    private final int vao = GL30.glGenVertexArrays();

    /**
     * Legt die Ziele an.
     *
     * @param width  Breite
     * @param height Höhe
     * @param layers Anzahl der Peel-Runden
     */
    public DepthPeelingPass(int width, int height, int layers) {
        this.width = width;
        this.height = height;
        this.layers = layers;
        for (int i = 0; i < 2; i++) {
            depth[i] = VfxGlSupport.floatTexture(GL30.GL_DEPTH_COMPONENT32F, width, height, GL11.GL_DEPTH_COMPONENT);
            color[i] = VfxGlSupport.floatTexture(GL30.GL_RGBA16F, width, height, GL11.GL_RGBA);
            fbos[i] = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[i]);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D,
                    depth[i], 0);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                    color[i], 0);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    /**
     * Komponiert die transparente Geometrie in das Ziel, das bereits die opake Farbe enthält.
     *
     * @param targetFbo    Ziel
     * @param opaqueDepth  Tiefentextur der opaken Geometrie
     * @param transparent  zeichnet alle transparenten Objekte mit ihrem eigenen Programm
     */
    public void render(int targetFbo, int opaqueDepth, Runnable transparent) {
        int[] accumulated = {
            VfxGlSupport.floatTexture(GL30.GL_RGBA16F, width, height, GL11.GL_RGBA), GL30.glGenFramebuffers()};
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, accumulated[1]);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                accumulated[0], 0);
        GL11.glClearColor(0, 0, 0, 0);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL11.glViewport(0, 0, width, height);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[1]);
        GL11.glClearDepth(0.0);
        GL11.glDepthMask(true);
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glClearDepth(1.0);
        for (int layer = 0; layer < layers; layer++) {
            int now = layer & 1;
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[now]);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LESS);
            GL11.glDisable(GL11.GL_BLEND);
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + PEEL_UNIT);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, depth[1 - now]);
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + OPAQUE_UNIT);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, opaqueDepth);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            transparent.run();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, accumulated[1]);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL14.glBlendFunc(GL11.GL_ONE_MINUS_DST_ALPHA, GL11.GL_ONE);
            fullscreen(color[now]);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        fullscreen(accumulated[0]);
        GL11.glDisable(GL11.GL_BLEND);
        GL30.glDeleteFramebuffers(accumulated[1]);
        GL11.glDeleteTextures(accumulated[0]);
    }

    private void fullscreen(int texture) {
        GL20.glUseProgram(program);
        GL30.glBindVertexArray(vao);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    @Override
    public void close() {
        GL30.glDeleteFramebuffers(fbos);
        GL11.glDeleteTextures(depth);
        GL11.glDeleteTextures(color);
        GL20.glDeleteProgram(program);
        GL30.glDeleteVertexArrays(vao);
    }
}
