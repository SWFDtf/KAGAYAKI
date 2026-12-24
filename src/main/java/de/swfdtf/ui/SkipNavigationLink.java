package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.Objects;

/**
 * Verstecktes Sprungziel wie „Direkt zum Dialog“ ({@code #1903}): steht in der Tab-Reihenfolge vor allen anderen
 * Elementen, wird nur mit Tastaturfokus gezeichnet und setzt den Fokus bei Enter/Leertaste auf sein Ziel.
 */
public final class SkipNavigationLink extends UiNode {

    private static final float FONT_SIZE = 18.0f;

    private final String label;
    private final UiNode target;
    private final ScreenManager screens;

    /**
     * Erzeugt den Link.
     *
     * @param label   Beschriftung
     * @param target  Sprungziel; ist es nicht fokussierbar, gilt sein erstes fokussierbares Kind
     * @param screens Fokusverwaltung
     */
    public SkipNavigationLink(String label, UiNode target, ScreenManager screens) {
        this.label = Objects.requireNonNull(label, "label");
        this.target = Objects.requireNonNull(target, "target");
        this.screens = Objects.requireNonNull(screens, "screens");
        setFocusable(true);
        setPreferredSize(260.0f, 32.0f);
    }

    /**
     * Beschriftung.
     *
     * @return Text
     */
    public String label() {
        return label;
    }

    /** Springt zum Ziel. */
    public void activate() {
        screens.focusFirstIn(target);
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (isFocused() && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER
                || key == GLFW.GLFW_KEY_SPACE)) {
            activate();
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!isFocused() || !UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getBounds();
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(), ThemePalette.ELEVATED, getAlpha());
        CodeTextPainter.draw(pipeline, fontManager, textureManager, label, b.x() + 10.0f, b.y() + 6.0f, FONT_SIZE,
                ThemePalette.ACCENT_HOVER, getAlpha());
    }
}
