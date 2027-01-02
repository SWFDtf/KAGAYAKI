package de.swfdtf.ui;

import de.swfdtf.graphics.BezierPathTextLayout;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.ColorMatrix4f;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.ArrayList;
import java.util.List;

/**
 * Text entlang einer kubischen Bézier-Kurve ({@code #2716}) für Banner, Karten und Siegel. Im Screen:
 * {@code text "Kapitel 1" path "0,80 100,0 300,0 400,80"}, Punkte relativ zur linken oberen Ecke.
 */
public final class CurvedTextWidget extends UiNode {

    private final String text;
    private final Vec2f[] points;
    private float fontSize = TextWidget.DEFAULT_FONT_SIZE;
    private String colorHex = ThemePalette.TEXT_PRIMARY;

    /**
     * Erzeugt das Widget.
     *
     * @param text Text mit Tags
     * @param path vier Punkte {@code x,y} durch Leerzeichen getrennt
     */
    public CurvedTextWidget(String text, String path) {
        this.text = text;
        String[] parts = path.trim().split("\\s+");
        if (parts.length != 4) {
            throw new IllegalArgumentException("path braucht vier Punkte: " + path);
        }
        points = new Vec2f[4];
        for (int i = 0; i < 4; i++) {
            String[] xy = parts[i].split(",");
            points[i] = new Vec2f(Float.parseFloat(xy[0]), Float.parseFloat(xy[1]));
        }
    }

    /**
     * Schrift.
     *
     * @param size  Pixelgröße
     * @param color Hex-Farbe oder {@code null}
     * @return {@code this}
     */
    public CurvedTextWidget setStyle(float size, String color) {
        this.fontSize = size;
        if (color != null) {
            this.colorHex = color;
        }
        return this;
    }

    /**
     * Ein gedrehtes Zeichen.
     *
     * @param quad    Glyphe
     * @param bounds  Rechteck vor der Drehung
     * @param pivot   Punkt auf der Kurve
     * @param degrees Drehung im Uhrzeigersinn
     */
    record Draw(StyledTextLayout.GlyphQuad quad, Rect2f bounds, Vec2f pivot, float degrees) {
    }

    List<Draw> draws(FontManager fonts, float originX, float originY, boolean uploadGl) {
        List<StyledTextLayout.GlyphQuad> quads = StyledTextLayout.layout(TextTagParser.parse(text), fonts,
                Float.POSITIVE_INFINITY, fontSize, 1.0f, colorHex, uploadGl).getGlyphQuads();
        float[] advances = new float[quads.size()];
        for (int i = 0; i < advances.length; i++) {
            advances[i] = quads.get(i).advance();
        }
        List<Draw> result = new ArrayList<>();
        BezierPathTextLayout curve = new BezierPathTextLayout(points[0], points[1], points[2], points[3]);
        for (BezierPathTextLayout.Placement p : curve.layout(advances, fontSize * 0.8f, 0.0f)) {
            StyledTextLayout.GlyphQuad quad = quads.get(p.index());
            float x = originX + p.position().x();
            float y = originY + p.position().y();
            Rect2f bounds = new Rect2f(x + quad.x() - (quad.x() + quad.advance() * 0.5f),
                    y + quad.y() - quad.baselineY(), quad.width(), quad.height());
            result.add(new Draw(quad, bounds, new Vec2f(x, y), (float) Math.toDegrees(p.angle())));
        }
        return result;
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        float width = 0.0f;
        float height = 0.0f;
        for (Vec2f point : points) {
            width = Math.max(width, point.x());
            height = Math.max(height, point.y());
        }
        return new Vec2f(width, height + fontSize * 0.5f);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f inner = getContentBounds();
        for (Draw draw : draws(UiRenderSupport.resolveFontManager(fontManager), inner.x(), inner.y(), true)) {
            float[] color = draw.quad().colorRgba().clone();
            color[3] *= getAlpha();
            pipeline.drawTexturedQuadPivot(draw.quad().atlas().getGlTextureId(), draw.bounds().x(), draw.bounds().y(),
                    draw.bounds().width(), draw.bounds().height(), draw.quad().uvRect(), color,
                    ColorMatrix4f.identity(), draw.degrees(), draw.pivot().x(), draw.pivot().y());
        }
    }
}
