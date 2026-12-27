package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

/**
 * Tutorial-Maske ({@code #1955}): dunkelt alles außer einem pulsierend umrandeten Ausschnitt um das Ziel-Widget ab,
 * zeigt daneben eine Erklärung und lässt Klicks nur ins Ziel durch. Die Lage wird bei jedem Zeichnen und Klicken vom
 * Ziel gelesen und folgt ihm deshalb im selben Frame.
 */
public final class TutorialSpotlightOverlay extends UiNode {

    private static final float MARGIN = 8.0f;
    private static final float CALLOUT_WIDTH = 420.0f;
    private static final float CALLOUT_HEIGHT = 96.0f;
    private static final String SHADE = "#000000";

    private final UiNode target;
    private final String text;

    /**
     * Erzeugt die Maske.
     *
     * @param target Ziel-Widget
     * @param text   Erklärung
     */
    public TutorialSpotlightOverlay(UiNode target, String text) {
        this.target = target;
        this.text = text == null ? "" : text;
    }

    /**
     * Verpackt die Maske in ein Overlay über allen Screens.
     *
     * @return Screen
     */
    public Screen asScreen() {
        Screen screen = new Screen("tutorial_spotlight", SceneLayer.Z_TOAST + 100, false);
        screen.setRoot(this);
        return screen;
    }

    /**
     * Ausschnitt um das Ziel.
     *
     * @return Rechteck
     */
    public Rect2f cutout() {
        Rect2f b = target.getBounds();
        return new Rect2f(b.x() - MARGIN, b.y() - MARGIN, b.width() + 2 * MARGIN, b.height() + 2 * MARGIN);
    }

    /**
     * Lage der Erklärung: unter dem Ausschnitt, sonst darüber.
     *
     * @return Rechteck
     */
    public Rect2f callout() {
        Rect2f hole = cutout();
        Rect2f all = getBounds();
        float x = Math.clamp(hole.centerX() - CALLOUT_WIDTH / 2, all.x(),
                Math.max(all.x(), all.right() - CALLOUT_WIDTH));
        float below = hole.bottom() + MARGIN;
        float y = below + CALLOUT_HEIGHT <= all.bottom() ? below : hole.y() - MARGIN - CALLOUT_HEIGHT;
        return new Rect2f(x, y, CALLOUT_WIDTH, CALLOUT_HEIGHT);
    }

    private boolean blocks(float lx, float ly) {
        return target.isVisible() && !target.getBounds().contains(lx, ly);
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        return blocks(lx, ly);
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        return blocks(lx, ly);
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollY) {
        return blocks(lx, ly);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (!target.isVisible()) {
            return;
        }
        Rect2f all = getBounds();
        Rect2f hole = cutout();
        shade(pipeline, all.x(), all.y(), all.width(), hole.y() - all.y());
        shade(pipeline, all.x(), hole.bottom(), all.width(), all.bottom() - hole.bottom());
        shade(pipeline, all.x(), hole.y(), hole.x() - all.x(), hole.height());
        shade(pipeline, hole.right(), hole.y(), all.right() - hole.right(), hole.height());
        float pulse = 0.6f + 0.4f * (float) Math.sin(elapsedSeconds * 4.0);
        UiRenderSupport.drawRoundedRect(pipeline, hole.x(), hole.y(), hole.width(), hole.height(), 8.0f, null, 3.0f,
                ThemePalette.ACCENT_HOVER, pulse);
        Rect2f box = callout();
        UiRenderSupport.drawRoundedRect(pipeline, box.x(), box.y(), box.width(), box.height(), 8.0f,
                ThemePalette.ELEVATED, 1.0f, ThemePalette.BORDER, 1.0f);
        HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, text,
                new Rect2f(box.x() + 16.0f, box.y() + 16.0f, box.width() - 32.0f, box.height() - 32.0f), 20.0f,
                ThemePalette.TEXT_PRIMARY, 1.0f);
    }

    private static void shade(RenderPipeline2D pipeline, float x, float y, float w, float h) {
        UiRenderSupport.drawRoundedRect(pipeline, x, y, w, h, 0.0f, SHADE, 0.0f, null, 0.7f);
    }
}
