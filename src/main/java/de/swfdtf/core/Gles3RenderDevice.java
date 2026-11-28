package de.swfdtf.core;

/**
 * OpenGL-ES-3.0-Backend (Android, iOS über ANGLE). {@code mediump}-Fragmentgenauigkeit; {@code RGBA16F} ist ohne
 * {@code EXT_color_buffer_half_float} nicht farbrenderbar ({@code #5423}).
 *
 * <p>Headless Referenz-Implementierung auf dem {@link SoftwareRasterizer}.</p>
 */
public final class Gles3RenderDevice implements RenderDevice {

    private final SoftwareRasterizer rasterizer = new SoftwareRasterizer(ShaderDialect.GLSL_300_ES.mediumPrecision());

    /** Erzeugt das Gerät. */
    public Gles3RenderDevice() {
    }

    @Override
    public String backendName() {
        return "GLES3";
    }

    @Override
    public ShaderDialect shaderDialect() {
        return ShaderDialect.GLSL_300_ES;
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
