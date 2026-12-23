package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Natives Szenenziel für Dynamic Resolution ({@code #1731}): die Szene nutzt nur den skalierten Ausschnitt
 * (keine Neuallokation), die UI wird danach unskaliert in das Ausgabeziel gezeichnet.
 */
public final class DrsRenderTarget implements AutoCloseable {

    private final int width;
    private final int height;
    private final int texture;
    private final int fbo;
    private int sceneWidth;
    private int sceneHeight;

    /**
     * Legt das Ziel in nativer Größe an.
     *
     * @param width Breite
     * @param height Höhe
     */
    public DrsRenderTarget(int width, int height) {
        this.width = width;
        this.height = height;
        texture = PassGl.texture(GL11.GL_RGBA8, width, height, GL11.GL_LINEAR);
        fbo = PassGl.framebuffer(texture);
    }

    /**
     * Bindet das Szenenziel mit der Skalierung des Reglers.
     *
     * @param controller Regler
     */
    public void beginScene(PidResolutionController controller) {
        sceneWidth = controller.scaled(width);
        sceneHeight = controller.scaled(height);
        PassGl.target(fbo, sceneWidth, sceneHeight);
    }

    /**
     * Skaliert die Szene in das Ziel und lässt es für die UI mit nativem Viewport gebunden.
     *
     * @param targetFbo Ausgabeziel
     */
    public void present(int targetFbo) {
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, targetFbo);
        GL30.glBlitFramebuffer(0, 0, sceneWidth, sceneHeight, 0, 0, width, height, GL11.GL_COLOR_BUFFER_BIT,
                GL11.GL_LINEAR);
        PassGl.target(targetFbo, width, height);
    }

    @Override
    public void close() {
        GL30.glDeleteFramebuffers(fbo);
        GL11.glDeleteTextures(texture);
    }
}
