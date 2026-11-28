package de.swfdtf.core;

/**
 * WebGL-2-Backend (Browser). {@code mediump}-Fragmentgenauigkeit; {@code RGBA16F} ist ohne
 * {@code EXT_color_buffer_float} nicht farbrenderbar ({@code #5423}).
 *
 * <p>Headless Referenz-Implementierung auf dem {@link SoftwareRasterizer}.</p>
 */
public final class WebGl2RenderDevice implements RenderDevice {

    private final SoftwareRasterizer rasterizer =
            new SoftwareRasterizer(ShaderDialect.GLSL_300_ES_WEBGL2.mediumPrecision());

    /** Erzeugt das Gerät. */
    public WebGl2RenderDevice() {
    }

    @Override
    public String backendName() {
        return "WEBGL2";
    }

    @Override
    public ShaderDialect shaderDialect() {
        return ShaderDialect.GLSL_300_ES_WEBGL2;
    }

    @Override
    public int maxTextureSize() {
        return 4096;
    }

    @Override
    public boolean supportsRenderTargetFormat(RenderTargetFormat format) {
        return format == RenderTargetFormat.RGBA8;
    }

    @Override
    public void submit(RenderCommandBuffer commands, RenderTarget target) {
        rasterizer.execute(commands, target);
    }
}
