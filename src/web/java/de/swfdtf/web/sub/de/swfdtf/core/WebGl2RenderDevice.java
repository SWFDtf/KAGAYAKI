package de.swfdtf.web.sub.de.swfdtf.core;

import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.ShaderDialect;
import de.swfdtf.web.render.WebGl2Renderer;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;

/**
 * Browser-Fassung von {@code de.swfdtf.core.WebGl2RenderDevice} ({@code #5436}): rendert auf der GPU statt im
 * Software-Rasterisierer. Alle Instanzen teilen einen Kontext auf einem unsichtbaren Canvas, weil Browser die Zahl
 * gleichzeitiger WebGL-Kontexte begrenzen.
 */
public final class WebGl2RenderDevice implements RenderDevice {

    private static WebGl2Renderer shared;

    /** Erzeugt das Gerät; der Kontext entsteht erst bei der ersten Benutzung. */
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
        return renderer().maxTextureSize();
    }

    @Override
    public boolean supportsRenderTargetFormat(RenderTargetFormat format) {
        return format == RenderTargetFormat.RGBA8;
    }

    @Override
    public void submit(RenderCommandBuffer commands, RenderTarget target) {
        renderer().render(commands, target);
    }

    private static WebGl2Renderer renderer() {
        if (shared == null) {
            shared = new WebGl2Renderer(offscreenCanvas(), () -> {
            });
        }
        return shared;
    }

    // Im Fenster vermerkt, damit die Abnahme den Kontextverlust auslösen kann.
    @JSBody(script = "window.kagayakiGlCanvas = document.createElement('canvas'); return window.kagayakiGlCanvas;")
    private static native JSObject offscreenCanvas();
}
