package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5423}: Die Referenzszene wird über denselben {@link RenderCommandBuffer} auf
 * {@link Gl33RenderDevice} und {@link Gles3RenderDevice} (sowie {@link WebGl2RenderDevice}) gerendert; weniger als
 * 1 % der Pixel weichen um mehr als 1 LSB ab, und der mittlere Kanalfehler liegt unter 1 %.
 */
class RenderDeviceParityTest {

    private static final int WIDTH = 320;
    private static final int HEIGHT = 180;

    @Test
    void referenceSceneMatchesOnGl33AndGles3WithinOnePercent() {
        byte[] gl33 = render(new Gl33RenderDevice());
        byte[] gles3 = render(new Gles3RenderDevice());
        assertParity(gl33, gles3, "GLES3");
        assertTrue(distinctColors(gl33) > 200, "Referenzszene muss nicht-trivial sein");
    }

    @Test
    void referenceSceneMatchesOnWebGl2WithinOnePercent() {
        assertParity(render(new Gl33RenderDevice()), render(new WebGl2RenderDevice()), "WEBGL2");
    }

    @Test
    void renderingIsDeterministicPerBackend() {
        assertArrayEquals(render(new Gles3RenderDevice()), render(new Gles3RenderDevice()));
    }

    @Test
    void backendsExposeTheirDialectAndFormatLimits() {
        RenderDevice gl = new Gl33RenderDevice();
        RenderDevice es = new Gles3RenderDevice();
        RenderDevice web = new WebGl2RenderDevice();
        assertTrue(gl.translateShader("void main() {}").startsWith("#version 330 core\n"));
        assertTrue(es.translateShader("void main() {}").startsWith("#version 300 es\nprecision mediump float;"));
        assertEquals(ShaderDialect.GLSL_300_ES_WEBGL2, web.shaderDialect());
        assertThrows(IllegalArgumentException.class, () -> gl.translateShader("#version 450\nvoid main() {}"));

        assertTrue(gl.supportsRenderTargetFormat(RenderTargetFormat.RGBA16F));
        assertFalse(es.supportsRenderTargetFormat(RenderTargetFormat.RGBA16F));
        assertThrows(IllegalArgumentException.class,
                () -> web.createRenderTarget(8, 8, RenderTargetFormat.RGBA16F));
        assertThrows(IllegalArgumentException.class,
                () -> es.createRenderTarget(es.maxTextureSize() + 1, 8, RenderTargetFormat.RGBA8));
    }

    @Test
    void floatTargetKeepsHdrValuesAboveOne() {
        RenderDevice gl = new Gl33RenderDevice();
        RenderTarget hdr = gl.createRenderTarget(4, 4, RenderTargetFormat.RGBA16F);
        gl.submit(new RenderCommandBuffer().clear(0.75f, 0, 0, 1).blend(RenderBlendMode.ADDITIVE)
                .drawTriangles(quad(-1, -1, 1, 1, 0.75f, 0, 0, 0)), hdr);
        assertEquals(1.5f, hdr.channel(1, 1, 0), 1e-3f);

        RenderTarget ldr = gl.createRenderTarget(4, 4, RenderTargetFormat.RGBA8);
        gl.submit(new RenderCommandBuffer().clear(0.75f, 0, 0, 1).blend(RenderBlendMode.ADDITIVE)
                .drawTriangles(quad(-1, -1, 1, 1, 0.75f, 0, 0, 0)), ldr);
        assertEquals(1.0f, ldr.channel(1, 1, 0), 1e-6f);
    }

    @Test
    void sharedEdgesAreRasterizedExactlyOnce() {
        RenderDevice gl = new Gl33RenderDevice();
        RenderTarget target = gl.createRenderTarget(16, 16, RenderTargetFormat.RGBA8);
        gl.submit(new RenderCommandBuffer().clear(0, 0, 0, 0).blend(RenderBlendMode.ADDITIVE)
                .drawTriangles(quad(-1, -1, 1, 1, 0.25f, 0.25f, 0.25f, 0.25f)), target);
        byte[] px = target.toRgba8();
        for (int i = 0; i < px.length; i++) {
            assertEquals(64, px[i] & 0xFF, "Pixel doppelt oder gar nicht gefüllt bei Index " + i);
        }
    }

    private static void assertParity(byte[] reference, byte[] candidate, String backend) {
        int pixels = WIDTH * HEIGHT;
        int deviating = 0;
        long absError = 0;
        for (int p = 0; p < pixels; p++) {
            int maxDiff = 0;
            for (int c = 0; c < 4; c++) {
                int diff = Math.abs((reference[p * 4 + c] & 0xFF) - (candidate[p * 4 + c] & 0xFF));
                maxDiff = Math.max(maxDiff, diff);
                absError += diff;
            }
            if (maxDiff > 1) {
                deviating++;
            }
        }
        double deviatingRatio = deviating / (double) pixels;
        double meanError = absError / (pixels * 4.0 * 255.0);
        assertTrue(deviatingRatio < 0.01, backend + ": " + (deviatingRatio * 100) + " % Pixel weichen ab");
        assertTrue(meanError < 0.01, backend + ": mittlerer Fehler " + (meanError * 100) + " %");
    }

    private static int distinctColors(byte[] rgba) {
        Set<Integer> colors = new HashSet<>();
        for (int i = 0; i < rgba.length; i += 4) {
            colors.add(((rgba[i] & 0xFF) << 24) | ((rgba[i + 1] & 0xFF) << 16) | ((rgba[i + 2] & 0xFF) << 8)
                    | (rgba[i + 3] & 0xFF));
        }
        return colors.size();
    }

    /** Referenzszene: Verlauf, halbtransparenter Kreis, additive Glows, Scissor, Viewport-Teilbereich. */
    static byte[] render(RenderDevice device) {
        RenderTarget target = device.createRenderTarget(WIDTH, HEIGHT, RenderTargetFormat.RGBA8);
        RenderCommandBuffer cb = new RenderCommandBuffer();
        cb.clear(0.05f, 0.05f, 0.08f, 1.0f);
        cb.blend(RenderBlendMode.REPLACE);
        cb.drawTriangles(
                -1, -1, 0.10f, 0.20f, 0.60f, 1,
                1, -1, 0.80f, 0.30f, 0.20f, 1,
                1, 1, 0.95f, 0.90f, 0.40f, 1,
                -1, -1, 0.10f, 0.20f, 0.60f, 1,
                1, 1, 0.95f, 0.90f, 0.40f, 1,
                -1, 1, 0.20f, 0.70f, 0.50f, 1);
        cb.blend(RenderBlendMode.PREMULTIPLIED_ALPHA);
        cb.drawTriangles(circle(-0.2f, 0.1f, 0.55f, 64, 0.6f, 0.1f, 0.5f, 0.7f));
        cb.blend(RenderBlendMode.ADDITIVE);
        cb.drawTriangles(circle(0.45f, -0.3f, 0.35f, 48, 0.15f, 0.25f, 0.05f, 0.0f));
        cb.scissor(40, 30, 120, 70);
        cb.blend(RenderBlendMode.PREMULTIPLIED_ALPHA);
        cb.drawTriangles(
                -0.9f, -0.9f, 0.0f, 0.4f, 0.4f, 0.5f,
                0.3f, -0.6f, 0.2f, 0.0f, 0.3f, 0.5f,
                -0.4f, 0.8f, 0.1f, 0.1f, 0.0f, 0.5f);
        cb.disableScissor();
        cb.viewport(200, 100, 100, 60);
        cb.drawTriangles(quad(-1, -1, 1, 1, 0.3f, 0.3f, 0.3f, 0.5f));
        device.submit(cb, target);
        return target.toRgba8();
    }

    static float[] quad(float x0, float y0, float x1, float y1, float r, float g, float b, float a) {
        return new float[] {
            x0, y0, r, g, b, a, x1, y0, r, g, b, a, x1, y1, r, g, b, a,
            x0, y0, r, g, b, a, x1, y1, r, g, b, a, x0, y1, r, g, b, a
        };
    }

    private static float[] circle(float cx, float cy, float radius, int segments, float r, float g, float b,
                                  float a) {
        float[] out = new float[segments * 3 * RenderCommandBuffer.FLOATS_PER_VERTEX];
        int o = 0;
        for (int i = 0; i < segments; i++) {
            double a0 = 2 * Math.PI * i / segments;
            double a1 = 2 * Math.PI * (i + 1) / segments;
            float[][] verts = {
                {cx, cy, r, g, b, a},
                {cx + (float) Math.cos(a0) * radius, cy + (float) Math.sin(a0) * radius * 16f / 9f, 0, 0, 0, 0},
                {cx + (float) Math.cos(a1) * radius, cy + (float) Math.sin(a1) * radius * 16f / 9f, 0, 0, 0, 0}
            };
            for (float[] v : verts) {
                System.arraycopy(v, 0, out, o, v.length);
                o += v.length;
            }
        }
        return out;
    }
}
