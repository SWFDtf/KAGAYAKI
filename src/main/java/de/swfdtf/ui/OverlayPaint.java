package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

/** Kleine Zeichenhilfen der Kapitel-5-Widgets; ohne Pipeline wirkungslos. */
final class OverlayPaint {

    private OverlayPaint() {
    }

    static void fill(RenderPipeline2D pipeline, Rect2f r, String colorHex, float alpha) {
        if (UiRenderSupport.isPipelineReady(pipeline) && r.width() > 0.0f && r.height() > 0.0f && alpha > 0.0f) {
            pipeline.drawRect(r.x(), r.y(), r.width(), r.height(), ThemePalette.premultipliedRgba(colorHex, alpha));
        }
    }

    static void label(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures, String value,
                      float x, float y, float size) {
        StudioWidgetPaint.text(pipeline, fonts, textures, value, x, y, size, ThemePalette.TEXT_PRIMARY, false);
    }

    static float textWidth(String value, float size) {
        return value.isEmpty() ? 0.0f
                : UiRenderSupport.measureText(value.replace("{", "{{").replace("[", "[["), size, 1.1f, 100_000.0f).x();
    }
}
