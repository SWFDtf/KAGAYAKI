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
        layout(fontManager, text, size, colorHex).render(pipeline, textureManager, x, y, 0.0, -1, alpha);
    }

    /**
     * Wie {@code draw}, legt die Grundlinie aber unabhängig von der Schrift auf {@code rowTop + baseline}, damit sie
     * mit dem an die IME gemeldeten Cursor-Rechteck übereinstimmt ({@code #1844}).
     */
    static void drawOnBaseline(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            String text, float x, float rowTop, float baseline, float size, String colorHex, float alpha) {
        if (!UiRenderSupport.isPipelineReady(pipeline) || text.isEmpty()) {
            return;
        }
        StyledTextLayout layout = layout(fontManager, text, size, colorHex);
        float y = rowTop + baseline - layout.getLines().get(0).baselineY();
        layout.render(pipeline, textureManager, x, y, 0.0, -1, alpha);
    }

    private static StyledTextLayout layout(FontManager fontManager, String text, float size, String colorHex) {
        String literal = text.replace("{", "{{").replace("[", "[[");
        return StyledTextLayout.layout(TextTagParser.parse(literal), UiRenderSupport.resolveFontManager(fontManager),
                Float.POSITIVE_INFINITY, size, 1.0f, colorHex, true);
    }
}
