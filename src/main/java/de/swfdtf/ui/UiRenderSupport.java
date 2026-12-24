package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.graphics.Texture;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.ColorMatrix4f;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.lwjgl.opengl.GL11;

/**
 * Package-private rendering, scissor-clipping, and headless font fallback utilities shared across
 * {@code de.swfdtf.ui} containers and widgets.
 */
final class UiRenderSupport {

    private static final Rect2f FULL_UV_RECT = new Rect2f(0.0f, 0.0f, 1.0f, 1.0f);
    private static final float[] NO_COLOR = new float[]{0.0f, 0.0f, 0.0f, 0.0f};
    private static final FontManager HEADLESS_FALLBACK_FONT_MANAGER = new FontManager();

    record ScissorState(boolean usedPipelineStack, boolean wasEnabled, int x, int y, int width, int height) {
    }

    private UiRenderSupport() {
    }

    private static FontManager readingFontManager;
    private static int typographyEpoch;

    static FontManager resolveFontManager(FontManager fontManager) {
        if (fontManager != null) {
            return fontManager;
        }
        return readingTypographyActive() ? readingFontManager : HEADLESS_FALLBACK_FONT_MANAGER;
    }

    /** Setzt den Font-Manager des Lesbarkeitsprofils ({@code null} = aus) und erzwingt den Reflow ({@code #1835}). */
    static void setReadingFontManager(FontManager fontManager) {
        readingFontManager = fontManager;
        typographyEpoch++;
    }

    static boolean readingTypographyActive() {
        return readingFontManager != null && !readingFontManager.isDisposed();
    }

    /** Zähler, an dem Widgets veraltete Textlayouts erkennen. */
    static int typographyEpoch() {
        return typographyEpoch + FontManager.atlasGeneration();
    }

    /** Größe eines Labels unter den aktuellen Metriken. */
    static Vec2f measureText(String text, float fontSize, float lineSpacing, float maxWidth) {
        StyledTextLayout layout = StyledTextLayout.layout(TextTagParser.parse(text), resolveFontManager(null),
                maxWidth, fontSize, lineSpacing, ThemePalette.TEXT_PRIMARY, false);
        return new Vec2f(layout.getTotalWidth(), layout.getTotalHeight());
    }

    static boolean isPipelineReady(RenderPipeline2D pipeline) {
        return pipeline != null && pipeline.isInitialized();
    }

    static float[] straightRgba(String hex, float alphaMultiplier) {
        float[] s = ThemePalette.straightRgba(hex);
        float a = Math.clamp(s[3] * alphaMultiplier, 0.0f, 1.0f);
        return new float[]{s[0], s[1], s[2], a};
    }

    static void drawRoundedRect(
            RenderPipeline2D pipeline,
            float x,
            float y,
            float width,
            float height,
            float cornerRadius,
            String fillHex,
            float borderThickness,
            String borderHex,
            float effectiveAlpha
    ) {
        if (!isPipelineReady(pipeline) || width <= 0.0f || height <= 0.0f || effectiveAlpha <= 0.0f) {
            return;
        }
        float[] fill = fillHex != null ? straightRgba(fillHex, effectiveAlpha) : NO_COLOR;
        float[] border = (borderHex != null && borderThickness > 0.0f)
                ? straightRgba(borderHex, effectiveAlpha)
                : NO_COLOR;
        pipeline.drawRoundedRect(x, y, width, height, cornerRadius, fill, borderThickness, border);
    }

    static void drawRect(
            RenderPipeline2D pipeline,
            float x,
            float y,
            float width,
            float height,
            String fillHex,
            float effectiveAlpha
    ) {
        if (!isPipelineReady(pipeline)
                || width <= 0.0f || height <= 0.0f || effectiveAlpha <= 0.0f || fillHex == null) {
            return;
        }
        pipeline.drawRect(x, y, width, height, straightRgba(fillHex, effectiveAlpha));
    }

    static void drawTexture(
            RenderPipeline2D pipeline,
            TextureManager textureManager,
            String path,
            Rect2f bounds,
            Rect2f uvRect,
            float effectiveAlpha
    ) {
        if (!isPipelineReady(pipeline) || textureManager == null || path == null || path.isBlank()
                || bounds == null || bounds.width() <= 0.0f || bounds.height() <= 0.0f || effectiveAlpha <= 0.0f) {
            return;
        }
        Texture tex = textureManager.loadTexture(path);
        if (tex != null && tex.getTextureId() != 0) {
            pipeline.drawTexturedQuad(
                    tex.getTextureId(),
                    bounds.x(),
                    bounds.y(),
                    bounds.width(),
                    bounds.height(),
                    uvRect != null ? uvRect : FULL_UV_RECT,
                    new float[]{1.0f, 1.0f, 1.0f, Math.clamp(effectiveAlpha, 0.0f, 1.0f)},
                    ColorMatrix4f.identity()
            );
        }
    }

    static ScissorState pushScissor(RenderPipeline2D pipeline, Rect2f clipBounds) {
        if (!isPipelineReady(pipeline) || clipBounds == null) {
            return null;
        }
        pipeline.pushScissor(clipBounds);
        return new ScissorState(true, true, 0, 0, 0, 0);
    }

    static void popScissor(RenderPipeline2D pipeline, ScissorState state) {
        if (state == null) {
            return;
        }
        if (state.usedPipelineStack() && pipeline != null) {
            pipeline.popScissor();
            return;
        }
        if (state.wasEnabled()) {
            GL11.glScissor(state.x(), state.y(), state.width(), state.height());
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
        } else {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
    }

    static void popScissor(ScissorState state) {
        popScissor(null, state);
    }

    static void drawScrollbar(
            RenderPipeline2D pipeline,
            Rect2f trackBounds,
            float scrollY,
            float maxScrollY,
            float contentHeight,
            float viewportHeight,
            float alpha,
            boolean dragging
    ) {
        if (!isPipelineReady(pipeline) || maxScrollY <= 0.0f || contentHeight <= 0.0f || viewportHeight <= 0.0f) {
            return;
        }
        drawRoundedRect(
                pipeline,
                trackBounds.x(), trackBounds.y(), trackBounds.width(), trackBounds.height(),
                trackBounds.width() * 0.5f,
                ThemePalette.PANEL_SURFACE, 0.0f, null, alpha * 0.8f
        );
        float thumbH = Math.max(24.0f, trackBounds.height() * (viewportHeight / contentHeight));
        thumbH = Math.min(trackBounds.height(), thumbH);
        float travel = Math.max(0.0f, trackBounds.height() - thumbH);
        float thumbY = trackBounds.y() + travel * (scrollY / maxScrollY);
        String thumbColor = dragging ? ThemePalette.ACTIVE_SELECTED : ThemePalette.ACCENT_IDLE;
        drawRoundedRect(
                pipeline,
                trackBounds.x(), thumbY, trackBounds.width(), thumbH,
                trackBounds.width() * 0.5f,
                thumbColor, 0.0f, null, alpha
        );
    }
}
