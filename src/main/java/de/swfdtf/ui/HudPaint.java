package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.LinkedHashMap;
import java.util.Map;

/** Paketinterne Zeichenhilfen der HUD-Widgets: Ringsektoren, Linien und zwischengespeicherte Texte. */
final class HudPaint {

    private static final int MAX_LABELS = 256;
    private static final Map<String, TextWidget> LABELS = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, TextWidget> eldest) {
            return size() > MAX_LABELS;
        }
    };

    private HudPaint() {
    }

    /**
     * Liegt die Richtung {@code (dx, dy)} im Sektor? Winkel in Grad im Uhrzeigersinn ab 12 Uhr.
     */
    static boolean inSector(float dx, float dy, float startDegrees, float sweepDegrees) {
        double angle = Math.toDegrees(Math.atan2(dx, -dy));
        double rel = ((angle - startDegrees) % 360.0 + 360.0) % 360.0;
        return rel <= sweepDegrees;
    }

    /**
     * Füllt einen Ringsektor als waagerechte Läufe (ein Rechteck je Lauf, ohne Überlappung).
     *
     * @param clip optionales Rechteck; Pixel außerhalb werden per GPU-Scissor verworfen
     */
    static void sector(RenderPipeline2D pipeline, float cx, float cy, float inner, float outer,
                       float startDegrees, float sweepDegrees, String hex, float alpha, Rect2f clip) {
        if (!UiRenderSupport.isPipelineReady(pipeline) || sweepDegrees <= 0.0f || outer <= 0.0f || alpha <= 0.0f) {
            return;
        }
        UiRenderSupport.ScissorState scissor = clip == null ? null : UiRenderSupport.pushScissor(pipeline, clip);
        float minX = clip == null ? cx - outer : Math.max(cx - outer, clip.x());
        float maxX = clip == null ? cx + outer : Math.min(cx + outer, clip.x() + clip.width());
        float minY = clip == null ? cy - outer : Math.max(cy - outer, clip.y());
        float maxY = clip == null ? cy + outer : Math.min(cy + outer, clip.y() + clip.height());
        for (float y = (float) Math.floor(minY); y < maxY; y += 1.0f) {
            float runStart = Float.NaN;
            for (float x = (float) Math.floor(minX); x <= maxX; x += 1.0f) {
                float dx = x + 0.5f - cx;
                float dy = y + 0.5f - cy;
                float r2 = dx * dx + dy * dy;
                boolean inside = x < maxX && r2 >= inner * inner && r2 <= outer * outer
                        && (sweepDegrees >= 360.0f || inSector(dx, dy, startDegrees, sweepDegrees));
                if (inside && Float.isNaN(runStart)) {
                    runStart = x;
                } else if (!inside && !Float.isNaN(runStart)) {
                    UiRenderSupport.drawRect(pipeline, runStart, y, x - runStart, 1.0f, hex, alpha);
                    runStart = Float.NaN;
                }
            }
        }
        if (scissor != null) {
            UiRenderSupport.popScissor(pipeline, scissor);
        }
    }

    /** Linie als Folge kleiner Quadrate. */
    static void line(RenderPipeline2D pipeline, float x0, float y0, float x1, float y1, float width, String hex,
                     float alpha) {
        float length = (float) Math.hypot(x1 - x0, y1 - y0);
        int steps = Math.max(1, (int) Math.ceil(length / Math.max(1.0f, width * 0.5f)));
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            UiRenderSupport.drawRect(pipeline, x0 + (x1 - x0) * t - width / 2.0f,
                    y0 + (y1 - y0) * t - width / 2.0f, width, width, hex, alpha);
        }
    }

    /** Zeichnet einen einzeiligen Text in das Rechteck. */
    static void text(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                     double elapsed, String text, Rect2f area, float size, String hex, float alpha) {
        if (!UiRenderSupport.isPipelineReady(pipeline) || text == null || text.isEmpty() || alpha <= 0.0f) {
            return;
        }
        TextWidget label = LABELS.computeIfAbsent(text + '|' + size + '|' + hex,
                key -> new TextWidget(text).setFontSize(size).setColorHex(hex));
        label.setAlpha(alpha);
        label.layout(area);
        label.render(pipeline, fontManager, textureManager, elapsed);
    }
}
