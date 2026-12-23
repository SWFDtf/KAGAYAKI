package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

/**
 * Zuschaltbare Safe-Area-Maske über Fenster B ({@code #1347}): 90-%-Action- und 80-%-Title-Rahmen, gerechnet auf der
 * logischen Spielfläche. Weil diese als Ganzes skaliert und gelettert wird, gelten die Anteile bei jeder Fenstergröße.
 */
public class SafeAreaMaskScreen extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "safe_area_mask";

    /** Anteil des Action-Safe-Rahmens. */
    public static final float ACTION_SAFE = 0.9f;

    /** Anteil des Title-Safe-Rahmens. */
    public static final float TITLE_SAFE = 0.8f;

    /** Erzeugt die Maske (nicht modal, oberste Ebene). */
    public SafeAreaMaskScreen() {
        super(SCREEN_NAME, 10_000, false);
        setRoot(new Mask());
        setVisible(false);
    }

    /**
     * Zentrierter Rahmen mit einem Anteil der Breite und Höhe.
     *
     * @param content  sichtbare Spielfläche
     * @param fraction Anteil in {@code (0, 1]}
     * @return Rahmen
     */
    public static Rect2f frame(Rect2f content, float fraction) {
        float width = content.width() * fraction;
        float height = content.height() * fraction;
        return new Rect2f(content.x() + (content.width() - width) / 2.0f,
                content.y() + (content.height() - height) / 2.0f, width, height);
    }

    private static final class Mask extends UiNode {
        private static final float LINE = 2.0f;

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                double elapsedSeconds) {
            outline(pipeline, frame(getBounds(), ACTION_SAFE), ThemePalette.WARNING);
            outline(pipeline, frame(getBounds(), TITLE_SAFE), ThemePalette.SUCCESS);
        }

        private void outline(RenderPipeline2D pipeline, Rect2f r, String color) {
            UiRenderSupport.drawRect(pipeline, r.x(), r.y(), r.width(), LINE, color, getAlpha());
            UiRenderSupport.drawRect(pipeline, r.x(), r.y() + r.height() - LINE, r.width(), LINE, color, getAlpha());
            UiRenderSupport.drawRect(pipeline, r.x(), r.y(), LINE, r.height(), color, getAlpha());
            UiRenderSupport.drawRect(pipeline, r.x() + r.width() - LINE, r.y(), LINE, r.height(), color, getAlpha());
        }
    }
}
