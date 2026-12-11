package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

/**
 * Optionales Leselineal ({@code #1835}): ein nicht-modales Overlay, das eine halbtransparente Zeile in Höhe des
 * Mauszeigers hervorhebt, ohne Eingaben zu schlucken.
 */
public final class ReadingRulerScreen extends Screen {

    /** Screen-Name im {@link ScreenManager}. */
    public static final String SCREEN_NAME = "__reading_ruler__";

    private final Ruler ruler;

    /**
     * Erzeugt das Overlay.
     *
     * @param bandHeight Höhe der hervorgehobenen Zeile in logischen Pixeln
     */
    public ReadingRulerScreen(float bandHeight) {
        super(SCREEN_NAME, 600, false);
        this.ruler = new Ruler(bandHeight);
        setRoot(ruler);
    }

    /**
     * Aktuelles Band.
     *
     * @return Rechteck in Canvas-Koordinaten
     */
    public Rect2f band() {
        return ruler.band();
    }

    private static final class Ruler extends UiNode {

        private final float height;
        private float centerY = 860.0f;

        Ruler(float height) {
            this.height = height;
        }

        Rect2f band() {
            Rect2f b = getBounds();
            return new Rect2f(b.x(), centerY - height * 0.5f, b.width(), height);
        }

        @Override
        protected void onMouseMoved(float lx, float ly, boolean inside) {
            if (inside) {
                centerY = ly;
            }
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                double elapsedSeconds) {
            Rect2f band = band();
            UiRenderSupport.drawRect(pipeline, band.x(), band.y(), band.width(), band.height(),
                    ThemePalette.WARNING, 0.16f * getAlpha());
        }
    }
}
