package de.swfdtf.ui;

import de.swfdtf.graphics.ColorBlindnessFilter;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.Objects;

/**
 * Statusanzeige, die Farbe (aus {@link StatusPalette}) und Form gemeinsam trägt ({@code #1834}).
 */
public final class StatusBadge extends UiNode {

    /** Bevorzugte Kantenlänge in logischen Pixeln. */
    public static final float DEFAULT_SIZE = 28.0f;

    private final StatusPalette.Status status;
    private ColorBlindnessFilter.AccessibilityMode mode = ColorBlindnessFilter.AccessibilityMode.NONE;

    /**
     * Erzeugt die Anzeige.
     *
     * @param status dargestellter Status
     */
    public StatusBadge(StatusPalette.Status status) {
        this.status = Objects.requireNonNull(status, "status");
    }

    /**
     * Schaltet die Palette um.
     *
     * @param newMode Barrierefreiheitsmodus
     * @return {@code this}
     */
    public StatusBadge setAccessibilityMode(ColorBlindnessFilter.AccessibilityMode newMode) {
        this.mode = Objects.requireNonNull(newMode, "newMode");
        return this;
    }

    /**
     * Aktuell gezeichnete Farbe.
     *
     * @return Hex-Farbe
     */
    public String colorHex() {
        return StatusPalette.forMode(mode).color(status);
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        float w = getPreferredWidth() > 0.0f ? getPreferredWidth() : DEFAULT_SIZE;
        float h = getPreferredHeight() > 0.0f ? getPreferredHeight() : DEFAULT_SIZE;
        return new Vec2f(w, h);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getContentBounds();
        String[] rows = status.symbolRows();
        float cell = Math.min(b.width(), b.height()) / rows.length;
        float[] rgb = ThemePalette.straightRgba(colorHex());
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                if (rows[y].charAt(x) == '#') {
                    pipeline.drawRect(b.x() + x * cell, b.y() + y * cell, cell, cell,
                            rgb[0], rgb[1], rgb[2], getAlpha());
                }
            }
        }
    }
}
