package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

/**
 * Statusbalken (HP, Ausdauer, Mana) mit verzögerter Schadens-Spur und Heilungsvorschau ({@code #1871}). Jeder
 * Treffer lässt die Spur stehen und startet die Haltezeit neu; danach läuft sie gleichmäßig zum Wert. Die Spur
 * springt nie zurück.
 */
public final class DelayedTrailResourceBar extends UiNode {

    /** Haltezeit der Spur nach einem Treffer in Sekunden. */
    public static final double HOLD_SECONDS = 0.5;

    private static final double DRAIN_PER_SECOND = 0.6;

    private final double max;
    private String colorHex = ThemePalette.ERROR;
    private String trailHex = "#ffffff";
    private double value;
    private double trail;
    private double hold;
    private double preview;

    /**
     * Erzeugt einen vollen Balken.
     *
     * @param max Höchstwert ({@code > 0})
     */
    public DelayedTrailResourceBar(double max) {
        if (!(max > 0.0)) {
            throw new IllegalArgumentException("Höchstwert muss positiv sein: " + max);
        }
        this.max = max;
        this.value = max;
        this.trail = max;
        setPreferredSize(240.0f, 18.0f);
    }

    /**
     * Setzt Füll- und Spurfarbe.
     *
     * @param fill  Füllfarbe
     * @param ghost Spurfarbe (weiß oder rot)
     */
    public void setColors(String fill, String ghost) {
        this.colorHex = fill;
        this.trailHex = ghost;
    }

    /**
     * Setzt den Wert (Treffer oder Heilung).
     *
     * @param next neuer Wert, wird auf {@code [0, max]} begrenzt
     */
    public void setValue(double next) {
        double clamped = Math.clamp(next, 0.0, max);
        if (clamped < value) {
            hold = HOLD_SECONDS;
        }
        value = clamped;
        trail = Math.max(trail, value);
    }

    /**
     * Zeigt, wie weit eine Heilung reichen würde.
     *
     * @param amount Heilmenge ({@code 0} = aus)
     */
    public void setHealPreview(double amount) {
        this.preview = Math.max(0.0, amount);
    }

    /**
     * Aktueller Wert.
     *
     * @return Wert
     */
    public double value() {
        return value;
    }

    /**
     * Wert am Ende der Spur.
     *
     * @return Spur
     */
    public double trail() {
        return trail;
    }

    /**
     * Ende des Vorschausegments.
     *
     * @return Wert plus Vorschau, höchstens {@code max}
     */
    public double previewEnd() {
        return Math.min(max, value + preview);
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        double remaining = dt;
        if (hold > 0.0) {
            double used = Math.min(hold, remaining);
            hold -= used;
            remaining -= used;
        }
        if (hold <= 0.0) {
            trail = Math.max(value, trail - DRAIN_PER_SECOND * max * remaining);
        }
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        float alpha = getAlpha();
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(), ThemePalette.PANEL_SURFACE, alpha);
        float scale = (float) (b.width() / max);
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), (float) trail * scale, b.height(), trailHex, alpha);
        UiRenderSupport.drawRect(pipeline, b.x() + (float) value * scale, b.y(),
                (float) (previewEnd() - value) * scale, b.height(), ThemePalette.SUCCESS, alpha * 0.6f);
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), (float) value * scale, b.height(), colorHex, alpha);
    }
}
