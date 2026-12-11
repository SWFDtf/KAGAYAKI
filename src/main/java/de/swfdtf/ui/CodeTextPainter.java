package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.graphics.TextureManager;

/**
 * Zeichnet unformatierten Quelltext: Rich-Text-Tags ({@code {…}}) und Interpolationen ({@code […]}) werden
 * maskiert, damit Code wörtlich erscheint.
 */
final class CodeTextPainter {

    private CodeTextPainter() {
    }

    static void draw(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, String text,
            float x, float y, float size, String colorHex, float alpha) {
        if (!UiRenderSupport.isPipelineReady(pipeline) || text.isEmpty()) {
            return;
        }
        String literal = text.replace("{", "{{").replace("[", "[[");
        StyledTextLayout.layout(TextTagParser.parse(literal), UiRenderSupport.resolveFontManager(fontManager),
                        Float.POSITIVE_INFINITY, size, 1.0f, colorHex, true)
                .render(pipeline, textureManager, x, y, 0.0, -1, alpha);
    }
}
