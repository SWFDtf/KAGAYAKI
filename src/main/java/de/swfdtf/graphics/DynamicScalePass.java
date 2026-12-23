package de.swfdtf.graphics;

import de.swfdtf.core.DynamicResolutionScaler;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Dynamic-Resolution-Scaling des Szenen-FBOs ({@code #1503}) zwischen 50 % und 100 % mit Ziel-GPU-Zeit 15 ms.
 * Die Regelung übernimmt {@link DynamicResolutionScaler}. Das FBO wird einmal in voller Größe angelegt, nur der
 * Viewport ändert sich; UI wird nach {@link GlPass#present} nativ gezeichnet.
 */
public final class DynamicScalePass {

    /** Ziel-GPU-Zeit (15 ms). */
    public static final long TARGET_NANOS = 15_000_000L;
    /** Untergrenze des linearen Faktors. */
    public static final float MIN_SCALE = 0.5f;

    private final DynamicResolutionScaler scaler = new DynamicResolutionScaler(TARGET_NANOS, MIN_SCALE);
    private final int nativeWidth;
    private final int nativeHeight;

    /**
     * Erzeugt den Regler.
     *
     * @param nativeWidth native Breite
     * @param nativeHeight native Höhe
     */
    public DynamicScalePass(int nativeWidth, int nativeHeight) {
        this.nativeWidth = nativeWidth;
        this.nativeHeight = nativeHeight;
    }

    /**
     * Meldet die GPU-Zeit des letzten Bildes.
     *
     * @param gpuNanos GPU-Zeit
     * @return neuer Faktor
     */
    public float onFrameTime(long gpuNanos) {
        return scaler.update(gpuNanos);
    }

    /**
     * Breite des Szenen-Viewports.
     *
     * @return Pixel
     */
    public int sceneWidth() {
        return scaler.sceneWidth(nativeWidth);
    }

    /**
     * Höhe des Szenen-Viewports.
     *
     * @return Pixel
     */
    public int sceneHeight() {
        return scaler.sceneHeight(nativeHeight);
    }

    /** GL-Ziel des Passes (verlangt einen aktuellen GL-Kontext). */
    public static final class GlPass implements AutoCloseable {

        private final DynamicScalePass controller;
        private final int texture;
        private final int fbo;

        /**
         * Legt das Szenen-FBO in voller Größe an.
         *
         * @param controller Regler
         */
        public GlPass(DynamicScalePass controller) {
            this.controller = controller;
            this.texture = PassGl.texture(GL11.GL_RGBA8, controller.nativeWidth, controller.nativeHeight,
                    GL11.GL_LINEAR);
            this.fbo = PassGl.framebuffer(texture);
        }

        /** Bindet das Szenen-FBO mit dem skalierten Viewport. */
        public void beginScene() {
            PassGl.target(fbo, controller.sceneWidth(), controller.sceneHeight());
        }

        /**
         * Skaliert die Szene auf das native Ziel; danach ist das Ziel mit nativem Viewport für die UI gebunden.
         *
         * @param targetFbo Ziel
         */
        public void present(int targetFbo) {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, targetFbo);
            GL30.glBlitFramebuffer(0, 0, controller.sceneWidth(), controller.sceneHeight(), 0, 0,
                    controller.nativeWidth, controller.nativeHeight, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
            PassGl.target(targetFbo, controller.nativeWidth, controller.nativeHeight);
        }

        @Override
        public void close() {
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(texture);
        }
    }
}
