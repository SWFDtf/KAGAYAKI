package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.graphics.TextureManager;

/** Gemeinsame Zeichenhilfe der Studio-Werkzeug-Widgets: Klartext ohne Auswertung von Text-Tags. */
final class StudioWidgetPaint {

    private StudioWidgetPaint() {
    }

    static void text(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures, String value,
                     float x, float y, float size, String colorHex, boolean italic) {
        if (!UiRenderSupport.isPipelineReady(pipeline) || value == null || value.isEmpty()) {
            return;
        }
        String escaped = value.replace("{", "{{").replace("[", "[[");
        StyledTextLayout.layout(
                TextTagParser.parse(italic ? "{i}" + escaped + "{/i}" : escaped),
                UiRenderSupport.resolveFontManager(fonts), 100_000.0f, size, 1.1f, colorHex, true
        ).render(pipeline, textures, x, y, 0.0, -1, 1.0f);
    }
}
