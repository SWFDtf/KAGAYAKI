package de.swfdtf.core;

/**
 * Render-Geräte-Abstraktion, die Engine-Code von einer konkreten Grafik-API entkoppelt ({@code #5423}).
 *
 * <p>Engine-Systeme zeichnen über einen {@link RenderCommandBuffer} und übergeben ihn mit
 * {@link #submit(RenderCommandBuffer, RenderTarget)}; das Backend ({@link Gl33RenderDevice},
 * {@link Gles3RenderDevice}, {@link WebGl2RenderDevice}) übersetzt in seinen Dialekt. Die mitgelieferten Backends
 * führen headless auf dem {@link SoftwareRasterizer} aus und bilden dabei die Präzisions- und Formatunterschiede
 * ihres Ziel-APIs nach; ein natives GPU-Backend implementiert dieselbe Schnittstelle.</p>
 */
public interface RenderDevice {

    /**
     * Name des Backends (z. B. {@code "GL33"}).
     *
     * @return Backend-Name
     */
    String backendName();

    /**
     * Shader-Dialekt dieses Backends.
     *
     * @return Dialekt
     */
    ShaderDialect shaderDialect();

    /**
     * Maximale Texturkantenlänge in Pixeln.
     *
     * @return maximale Texturgröße
     */
    int maxTextureSize();

    /**
     * Gibt an, ob in ein Target dieses Formats gerendert werden kann.
     *
     * @param format Format
     * @return {@code true}, wenn das Format farbrenderbar ist
     */
    boolean supportsRenderTargetFormat(RenderTargetFormat format);

    /**
     * Erzeugt ein Render-Target.
     *
     * @param width  Breite
     * @param height Höhe
     * @param format Format
     * @return neues Target
     * @throws IllegalArgumentException bei nicht unterstütztem Format oder ungültiger Größe
     */
    default RenderTarget createRenderTarget(int width, int height, RenderTargetFormat format) {
        if (!supportsRenderTargetFormat(format)) {
            throw new IllegalArgumentException(backendName() + " kann nicht in " + format + " rendern");
        }
        if (width > maxTextureSize() || height > maxTextureSize()) {
            throw new IllegalArgumentException("Target größer als maxTextureSize " + maxTextureSize());
        }
        return new RenderTarget(width, height, format);
    }

    /**
     * Führt einen Befehlspuffer auf einem Target aus.
     *
     * @param commands Befehle
     * @param target   Ziel (von diesem Gerät erzeugt)
     */
    void submit(RenderCommandBuffer commands, RenderTarget target);

    /**
     * Übersetzt einen backend-neutralen Shader-Rumpf in den Dialekt dieses Geräts.
     *
     * @param body Shader-Rumpf ohne {@code #version}
     * @return Quelltext im Dialekt
     */
    default String translateShader(String body) {
        return shaderDialect().apply(body);
    }
}
