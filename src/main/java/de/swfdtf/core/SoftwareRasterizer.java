package de.swfdtf.core;

/**
 * Headless Referenz-Rasterisierer, auf dem alle mitgelieferten {@link RenderDevice}-Backends ausführen
 * ({@code #5423}).
 *
 * <p>Implementiert die für KAGAYAKI relevante Teilmenge der OpenGL-Semantik: Viewport-Transformation,
 * Pixelzentren bei {@code +0,5}, Top-Left-Füllregel, baryzentrische Farbinterpolation, Scissor-Test sowie
 * Premultiplied-/Additiv-Blending. Bei {@code mediump}-Dialekten wird die interpolierte Fragmentfarbe wie auf
 * ES-/WebGL-Hardware auf FP16 gerundet; dadurch entstehen dieselben kleinen Abweichungen wie zwischen echten
 * GL- und GLES-Treibern.</p>
 */
public final class SoftwareRasterizer {

    private final boolean mediumPrecision;

    /**
     * Erzeugt einen Rasterisierer.
     *
     * @param mediumPrecision ob Fragmentfarben auf FP16 ({@code mediump}) gerundet werden
     */
    public SoftwareRasterizer(boolean mediumPrecision) {
        this.mediumPrecision = mediumPrecision;
    }

    /**
     * Gibt an, ob dieser Rasterisierer mit {@code mediump}-Genauigkeit arbeitet.
     *
     * @return {@code true} bei FP16-Fragmentgenauigkeit
     */
    public boolean mediumPrecision() {
        return mediumPrecision;
    }

    /**
     * Führt alle Befehle eines Puffers auf einem Target aus. Der Zustand (Viewport = ganzes Target, Scissor aus,
     * {@link RenderBlendMode#REPLACE}) wird pro Aufruf zurückgesetzt.
     *
     * @param buffer Befehlspuffer
     * @param target Ziel
     */
    public void execute(RenderCommandBuffer buffer, RenderTarget target) {
        int[] viewport = {0, 0, target.width(), target.height()};
        int[] scissor = null;
        RenderBlendMode blend = RenderBlendMode.REPLACE;
        for (RenderCommandBuffer.Command command : buffer.commands()) {
            switch (command) {
                case RenderCommandBuffer.Clear c -> clear(target, c);
                case RenderCommandBuffer.Viewport v -> viewport = new int[] {v.x(), v.y(), v.width(), v.height()};
                case RenderCommandBuffer.Scissor s -> scissor = s.enabled() ? box(s) : null;
                case RenderCommandBuffer.Blend b -> blend = b.mode();
                case RenderCommandBuffer.DrawTriangles d -> drawTriangles(target, d.rawVertices(), viewport,
                        scissor, blend);
            }
        }
    }

    private static int[] box(RenderCommandBuffer.Scissor s) {
        return new int[] {s.x(), s.y(), s.width(), s.height()};
    }

    private static void clear(RenderTarget target, RenderCommandBuffer.Clear c) {
        float[] px = target.raw();
        float r = target.quantize(c.r());
        float g = target.quantize(c.g());
        float b = target.quantize(c.b());
        float a = target.quantize(c.a());
        for (int i = 0; i < px.length; i += 4) {
            px[i] = r;
            px[i + 1] = g;
            px[i + 2] = b;
            px[i + 3] = a;
        }
    }

    private void drawTriangles(RenderTarget target, float[] v, int[] viewport, int[] scissor,
                               RenderBlendMode blend) {
        int stride = RenderCommandBuffer.FLOATS_PER_VERTEX;
        int minClipX = Math.max(0, viewport[0]);
        int minClipY = Math.max(0, viewport[1]);
        int maxClipX = Math.min(target.width(), viewport[0] + viewport[2]);
        int maxClipY = Math.min(target.height(), viewport[1] + viewport[3]);
        if (scissor != null) {
            minClipX = Math.max(minClipX, scissor[0]);
            minClipY = Math.max(minClipY, scissor[1]);
            maxClipX = Math.min(maxClipX, scissor[0] + scissor[2]);
            maxClipY = Math.min(maxClipY, scissor[1] + scissor[3]);
        }
        if (minClipX >= maxClipX || minClipY >= maxClipY) {
            return;
        }
        for (int base = 0; base < v.length; base += stride * 3) {
            float[] sx = new float[3];
            float[] sy = new float[3];
            for (int k = 0; k < 3; k++) {
                int o = base + k * stride;
                sx[k] = viewport[0] + (v[o] + 1.0f) * 0.5f * viewport[2];
                sy[k] = viewport[1] + (v[o + 1] + 1.0f) * 0.5f * viewport[3];
            }
            float area = edge(sx[0], sy[0], sx[1], sy[1], sx[2], sy[2]);
            if (area == 0.0f) {
                continue;
            }
            int x0 = Math.max(minClipX, (int) Math.floor(Math.min(sx[0], Math.min(sx[1], sx[2]))));
            int x1 = Math.min(maxClipX, (int) Math.ceil(Math.max(sx[0], Math.max(sx[1], sx[2]))));
            int y0 = Math.max(minClipY, (int) Math.floor(Math.min(sy[0], Math.min(sy[1], sy[2]))));
            int y1 = Math.min(maxClipY, (int) Math.ceil(Math.max(sy[0], Math.max(sy[1], sy[2]))));
            float sign = area > 0 ? 1.0f : -1.0f;
            for (int py = y0; py < y1; py++) {
                float cy = py + 0.5f;
                for (int px = x0; px < x1; px++) {
                    float cx = px + 0.5f;
                    float w0 = edge(sx[1], sy[1], sx[2], sy[2], cx, cy) * sign;
                    float w1 = edge(sx[2], sy[2], sx[0], sy[0], cx, cy) * sign;
                    float w2 = edge(sx[0], sy[0], sx[1], sy[1], cx, cy) * sign;
                    if (!covers(w0, sx[1], sy[1], sx[2], sy[2], sign)
                            || !covers(w1, sx[2], sy[2], sx[0], sy[0], sign)
                            || !covers(w2, sx[0], sy[0], sx[1], sy[1], sign)) {
                        continue;
                    }
                    float inv = 1.0f / (area * sign);
                    float b0 = w0 * inv;
                    float b1 = w1 * inv;
                    float b2 = w2 * inv;
                    shade(target, px, py, v, base, b0, b1, b2, blend);
                }
            }
        }
    }

    private void shade(RenderTarget target, int px, int py, float[] v, int base, float b0, float b1, float b2,
                       RenderBlendMode blend) {
        int stride = RenderCommandBuffer.FLOATS_PER_VERTEX;
        float[] dst = target.raw();
        int idx = (py * target.width() + px) * 4;
        float srcA = fragment(v[base + 5] * b0 + v[base + stride + 5] * b1 + v[base + 2 * stride + 5] * b2);
        for (int c = 0; c < 4; c++) {
            int o = base + 2 + c;
            float src = c == 3 ? srcA : fragment(v[o] * b0 + v[o + stride] * b1 + v[o + 2 * stride] * b2);
            float out = switch (blend) {
                case REPLACE -> src;
                case PREMULTIPLIED_ALPHA -> src + dst[idx + c] * (1.0f - srcA);
                case ADDITIVE -> src + dst[idx + c];
            };
            dst[idx + c] = target.quantize(out);
        }
    }

    private float fragment(float value) {
        return mediumPrecision ? Float.float16ToFloat(Float.floatToFloat16(value)) : value;
    }

    private static float edge(float ax, float ay, float bx, float by, float cx, float cy) {
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
    }

    /** Top-Left-Regel: Pixel auf einer Kante gehören nur zu oberen bzw. linken Kanten. */
    private static boolean covers(float w, float ax, float ay, float bx, float by, float sign) {
        if (w > 0.0f) {
            return true;
        }
        if (w < 0.0f) {
            return false;
        }
        float dx = (bx - ax) * sign;
        float dy = (by - ay) * sign;
        boolean top = dy == 0.0f && dx < 0.0f;
        boolean left = dy > 0.0f;
        return top || left;
    }
}
