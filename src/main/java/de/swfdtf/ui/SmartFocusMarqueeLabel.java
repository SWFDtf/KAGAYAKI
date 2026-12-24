package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Überlange Titel mit Ellipsis; nur bei Fokus oder Hover langsames Hin-und-Her-Scrollen ({@code #1945}).
 *
 * <p>Bei reduzierter Bewegung entfällt das Scrollen, stattdessen zeigt der {@link ScreenManager} den vollen
 * Titel als Tooltip (bei Hover und Tastaturfokus).</p>
 */
public class SmartFocusMarqueeLabel extends UiNode {

    private static final float SPEED = 40.0f;
    private static final double PAUSE = 1.0;

    private final String text;
    private final float fontSize;
    private final BooleanSupplier reduceMotion;
    private double active;
    private float offset;

    /**
     * Erzeugt das Label.
     *
     * @param text         Titel
     * @param fontSize     Schriftgröße
     * @param reduceMotion live gelesen, z. B. {@code preferences::isReduceMotion}
     */
    public SmartFocusMarqueeLabel(String text, float fontSize, BooleanSupplier reduceMotion) {
        this.text = Objects.requireNonNull(text, "text");
        this.fontSize = fontSize;
        this.reduceMotion = Objects.requireNonNull(reduceMotion, "reduceMotion");
        setFocusable(true);
    }

    /**
     * Liefert, ob der Titel nicht passt.
     *
     * @return {@code true} bei Überlänge
     */
    public boolean isTruncated() {
        return width(text) > getContentBounds().width();
    }

    /**
     * Liefert den aktuell gezeichneten Text.
     *
     * @return voller Text beim Scrollen, sonst ggf. mit {@code …} gekürzt
     */
    public String displayText() {
        if (!isTruncated() || scrolling()) {
            return text;
        }
        float available = getContentBounds().width();
        int end = text.length();
        while (end > 0 && width(text.substring(0, end) + "…") > available) {
            end = text.offsetByCodePoints(end, -1);
        }
        return text.substring(0, end) + "…";
    }

    /**
     * Liefert den Scroll-Versatz.
     *
     * @return Pixel nach links
     */
    public float scrollOffset() {
        return offset;
    }

    private boolean scrolling() {
        return (isHovered() || isFocused()) && !reduceMotion.getAsBoolean();
    }

    private float width(String value) {
        return UiRenderSupport.measureText(value.replace("[", "[["), fontSize, 1.0f, Float.MAX_VALUE).x();
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        boolean truncated = isTruncated();
        setTooltipText(truncated && reduceMotion.getAsBoolean() ? text : "");
        if (!truncated || !scrolling()) {
            active = 0.0;
            offset = 0.0f;
            return;
        }
        active += dt;
        double travel = (width(text) - getContentBounds().width()) / SPEED;
        double phase = active % (2.0 * (travel + PAUSE));
        double forward = Math.clamp(phase - PAUSE, 0.0, travel);
        double back = Math.clamp(phase - 2.0 * PAUSE - travel, 0.0, travel);
        offset = (float) ((forward - back) * SPEED);
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        return new Vec2f(Math.min(width(text), availableWidth), fontSize * 1.4f);
    }

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        Rect2f b = getContentBounds();
        UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, b);
        try {
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, displayText(), b.x() - offset, b.y(),
                    fontSize, ThemePalette.TEXT_PRIMARY, false);
        } finally {
            UiRenderSupport.popScissor(pipeline, scissor);
        }
    }
}
