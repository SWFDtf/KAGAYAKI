package de.swfdtf.core;

import de.swfdtf.math.Rect2f;

/**
 * Geometrie des Hochformat-VN-Layouts ({@code #5592}) in logischen Koordinaten.
 *
 * @param stage   Bereich der Bühne am oberen Rand (Seitenverhältnis des Querformats)
 * @param textbox Bereich der Textbox am unteren Rand
 */
public record PortraitLayout(Rect2f stage, Rect2f textbox) {

    private static final float MARGIN = 40.0f;
    private static final float TEXTBOX_HEIGHT = 420.0f;

    /**
     * Berechnet das Layout zum Querformat-Canvas; der Hochformat-Canvas ist dessen Transponierte.
     *
     * @param landscapeWidth  Breite des Querformat-Canvas
     * @param landscapeHeight Höhe des Querformat-Canvas
     * @return Layout
     */
    public static PortraitLayout of(int landscapeWidth, int landscapeHeight) {
        float width = landscapeHeight;
        float height = landscapeWidth;
        Rect2f stage = new Rect2f(0.0f, 0.0f, width, width * landscapeHeight / landscapeWidth);
        Rect2f textbox = new Rect2f(MARGIN, height - TEXTBOX_HEIGHT - MARGIN, width - 2 * MARGIN, TEXTBOX_HEIGHT);
        return new PortraitLayout(stage, textbox);
    }
}
