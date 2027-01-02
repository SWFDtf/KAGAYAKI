package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.VerticalTextRenderer;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;

/**
 * Verlauf in Tategaki ({@code #2700}): Das Älteste steht rechts, das Neueste links. Gerollt wird spaltenweise;
 * Mausrad nach oben führt nach rechts in die Vergangenheit.
 */
final class VerticalHistoryView extends UiNode {

    private static final float FONT_SIZE = 26.0f;

    private final String text;
    private int first = Integer.MAX_VALUE;
    private int columns;
    private int visibleColumns = 1;

    VerticalHistoryView(String text) {
        this.text = text;
        setPreferredSize(1520.0f, 740.0f);
    }

    /** Erste sichtbare Spalte, 0 ist die älteste. */
    int firstColumn() {
        return first;
    }

    int columnCount() {
        return columns;
    }

    void scrollColumns(int delta) {
        first = Math.clamp((long) first + delta, 0, Math.max(0, columns - visibleColumns));
    }

    /** Sichtbare Zeichen, schon an ihren Platz verschoben. */
    VerticalTextRenderer.Layout visibleLayout(FontManager fonts, boolean uploadGl) {
        Rect2f inner = getContentBounds();
        VerticalTextRenderer.Layout all = VerticalTextRenderer.layout(TextTagParser.parse(text),
                UiRenderSupport.resolveFontManager(fonts), FONT_SIZE, inner.right(), inner.y(), inner.height(),
                ThemePalette.TEXT_PRIMARY, uploadGl);
        columns = all.columns();
        visibleColumns = Math.max(1, (int) (inner.width() / all.pitch()));
        scrollColumns(0);
        float shift = first * all.pitch();
        List<VerticalTextRenderer.Glyph> shown = new ArrayList<>();
        for (VerticalTextRenderer.Glyph g : all.glyphs()) {
            if (g.column() >= first && g.column() < first + visibleColumns) {
                shown.add(new VerticalTextRenderer.Glyph(g.codePoint(), g.role(), g.column(), g.charIndex(),
                        moved(g.cell(), shift), moved(g.glyph(), shift),
                        new de.swfdtf.math.Vec2f(g.pivot().x() + shift, g.pivot().y()), g.degrees(), g.atlas(), g.uv(),
                        g.color()));
            }
        }
        return new VerticalTextRenderer.Layout(shown, columns, all.pitch());
    }

    private static Rect2f moved(Rect2f r, float dx) {
        return new Rect2f(r.x() + dx, r.y(), r.width(), r.height());
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollY) {
        scrollColumns(scrollY > 0 ? -1 : 1);
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (UiRenderSupport.isPipelineReady(pipeline)) {
            VerticalTextRenderer.render(pipeline, visibleLayout(fontManager, true), -1, getAlpha());
        }
    }
}
