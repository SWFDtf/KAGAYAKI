package de.swfdtf.core;

/**
 * OpenGL-3.3-Core-Backend (Desktop). Volle Float-Genauigkeit, {@code RGBA16F}-Targets renderbar ({@code #5423}).
 *
 * <p>Headless Referenz-Implementierung auf dem {@link SoftwareRasterizer}.</p>
 */
public final class Gl33RenderDevice implements RenderDevice {

    private final SoftwareRasterizer rasterizer = new SoftwareRasterizer(ShaderDialect.GLSL_330_CORE.mediumPrecision());

    /** Erzeugt das Gerät. */
    public Gl33RenderDevice() {
    }

    @Override
    public String backendName() {
        return "GL33";
    }

    @Override
    public ShaderDialect shaderDialect() {
        return ShaderDialect.GLSL_330_CORE;
    }

    @Override
    public int maxTextureSize() {
        return 16384;
    }

    @Override
    public boolean supportsRenderTargetFormat(RenderTargetFormat format) {
        return format == RenderTargetFormat.RGBA8 || format == RenderTargetFormat.RGBA16F;
    }

    @Override
    public void submit(RenderCommandBuffer commands, RenderTarget target) {
        rasterizer.execute(commands, target);
    }
}
