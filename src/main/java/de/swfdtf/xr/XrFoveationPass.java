package de.swfdtf.xr;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Feste oder blickgeführte Foveation ({@code #6033}) als Multi-Resolution-Durchgang, OpenGL 3.3 Core.
 *
 * <p>Die Szene wird zuerst verkleinert gerendert und hochskaliert (Peripherie), danach nur im Fovea-Ausschnitt in
 * voller Auflösung (Scissor, gleiche Projektion). Das ist der Rückfall ohne OpenXR-Foveation-Erweiterung; ein
 * Erweiterungspfad ({@code XR_FB_foveation}) ist nicht umgesetzt.</p>
 */
public final class XrFoveationPass implements AutoCloseable {

    private final int width;
    private final int height;
    private final float foveaFraction;
    private final int lowWidth;
    private final int lowHeight;
    private final int texture;
    private final int framebuffer;

    /**
     * Legt das Peripherie-Ziel an.
     *
     * @param width Breite eines Augenpuffers
     * @param height Höhe eines Augenpuffers
     * @param foveaFraction Kantenanteil des scharfen Ausschnitts, {@code (0, 1]}
     * @param peripheryScale Auflösungsfaktor der Peripherie je Achse, {@code (0, 1]}
     */
    public XrFoveationPass(int width, int height, float foveaFraction, float peripheryScale) {
        if (width <= 0 || height <= 0 || !(foveaFraction > 0 && foveaFraction <= 1)
                || !(peripheryScale > 0 && peripheryScale <= 1)) {
            throw new IllegalArgumentException("Ungültige Foveation-Parameter");
        }
        this.width = width;
        this.height = height;
        this.foveaFraction = foveaFraction;
        this.lowWidth = Math.max(1, Math.round(width * peripheryScale));
        this.lowHeight = Math.max(1, Math.round(height * peripheryScale));
        texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, lowWidth, lowHeight, 0, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, 0L);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        framebuffer = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        int status = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        if (status != GL30.GL_FRAMEBUFFER_COMPLETE) {
            close();
            throw new IllegalStateException("Peripherie-Ziel unvollständig: " + status);
        }
    }

    /**
     * Rendert ein Auge mit Foveation.
     *
     * @param scene zeichnet die Szene in das gebundene Ziel und lässt Viewport, Scissor und Bindung unverändert
     * @param targetFramebuffer Augen-Ziel in voller Größe
     * @param gazeU Blickpunkt horizontal, {@code [0, 1]} (fest: 0,5)
     * @param gazeV Blickpunkt vertikal von unten, {@code [0, 1]} (fest: 0,5)
     */
    public void render(Runnable scene, int targetFramebuffer, float gazeU, float gazeV) {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        GL11.glViewport(0, 0, lowWidth, lowHeight);
        scene.run();
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, framebuffer);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, targetFramebuffer);
        GL30.glBlitFramebuffer(0, 0, lowWidth, lowHeight, 0, 0, width, height, GL11.GL_COLOR_BUFFER_BIT,
                GL11.GL_LINEAR);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFramebuffer);
        GL11.glViewport(0, 0, width, height);
        int[] r = foveaRect(gazeU, gazeV);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(r[0], r[1], r[2], r[3]);
        scene.run();
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    /**
     * Scharfer Ausschnitt für einen Blickpunkt, immer vollständig im Bild.
     *
     * @param gazeU Blickpunkt horizontal
     * @param gazeV Blickpunkt vertikal
     * @return {@code {x, y, breite, höhe}} in Pixeln
     */
    public int[] foveaRect(float gazeU, float gazeV) {
        int w = Math.round(width * foveaFraction);
        int h = Math.round(height * foveaFraction);
        int x = Math.clamp(Math.round(gazeU * width) - w / 2, 0, width - w);
        int y = Math.clamp(Math.round(gazeV * height) - h / 2, 0, height - h);
        return new int[] {x, y, w, h};
    }

    @Override
    public void close() {
        GL30.glDeleteFramebuffers(framebuffer);
        GL11.glDeleteTextures(texture);
    }
}
