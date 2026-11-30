package de.swfdtf.xr;

/**
 * Grafik-SPI des {@link StereoRenderer} ({@code #6024}).
 *
 * <p>Ein GL-Backend bildet {@link #beginPass(int, int, StereoMode)} auf ein Framebuffer-Objekt mit
 * {@code glFramebufferTextureMultiviewOVR} (Multiview) bzw. eine Array-Textur mit {@code glFramebufferTexture}
 * (Layered) ab, {@link #setViewProjections(float[][])} auf einen Uniform-Puffer und {@link #draw(StereoMesh, int)}
 * auf {@code glDrawArraysInstanced}. {@link HeadlessStereoBackend} ist die headless Referenz.</p>
 */
public interface StereoRenderBackend {

    /**
     * Unterstützt das Backend {@code OVR_multiview2}?
     *
     * @return {@code true}, wenn Multiview verfügbar ist
     */
    boolean supportsMultiview();

    /**
     * Unterstützt das Backend Layered-Rendering ({@code gl_Layer} im Vertex-Shader)?
     *
     * @return {@code true}, wenn Layered verfügbar ist
     */
    boolean supportsLayered();

    /**
     * Bindet das Ziel und löscht es.
     *
     * @param layerCount Ebenen des Ziels (1 = Mono, 2 = Stereo-Array)
     * @param viewCount gleichzeitig gerenderte Ansichten (Multiview-/Layered-Breite)
     * @param mode Renderpfad
     */
    void beginPass(int layerCount, int viewCount, StereoMode mode);

    /**
     * Wählt beim {@link StereoMode#PER_EYE}-Pfad die Zielebene.
     *
     * @param layer Ebene
     */
    void setActiveLayer(int layer);

    /**
     * Lädt die View-Projection-Matrizen (spaltenweise, je 16 Werte) in den Uniform-Puffer.
     *
     * @param viewProjections eine Matrix je Ansicht
     */
    void setViewProjections(float[][] viewProjections);

    /**
     * Löst einen Draw-Call aus.
     *
     * @param mesh Geometrie
     * @param instanceCount Instanzen (Layered: 2 je Objekt)
     */
    void draw(StereoMesh mesh, int instanceCount);

    /** Schließt den Durchgang ab. */
    void endPass();
}
