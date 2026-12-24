package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;

/**
 * Gedämpftes Schutzdreieck zwischen Zeiger und offenem Untermenü ({@code #1948}).
 *
 * @param apexX    Spitze X (Zeiger beim Verlassen des Eintrags, um {@value #SLACK} px zurückgesetzt)
 * @param apexY    Spitze Y
 * @param edgeX    X der zugewandten Untermenü-Kante
 * @param top      obere Ecke
 * @param bottom   untere Ecke
 */
public record SafeMenuHoverTriangle(float apexX, float apexY, float edgeX, float top, float bottom) {

    /** Toleranz in Pixeln, die Treppenschritte ganzzahliger Mauspositionen abfängt. */
    public static final float SLACK = 12.0f;

    /**
     * Baut das Dreieck zur nächstliegenden Untermenü-Kante.
     *
     * @param x       Zeiger X
     * @param y       Zeiger Y
     * @param submenu Untermenü
     * @return Dreieck
     */
    public static SafeMenuHoverTriangle between(float x, float y, Rect2f submenu) {
        boolean right = submenu.x() >= x;
        return new SafeMenuHoverTriangle(x + (right ? -SLACK : SLACK), y,
                right ? submenu.x() : submenu.right(), submenu.y() - SLACK, submenu.bottom() + SLACK);
    }

    /**
     * Prüft, ob der Zeiger noch im Korridor liegt.
     *
     * @param x Zeiger X
     * @param y Zeiger Y
     * @return {@code true} innerhalb des Dreiecks
     */
    public boolean contains(float x, float y) {
        float span = edgeX - apexX;
        float t = span == 0.0f ? 0.0f : (x - apexX) / span;
        if (t < 0.0f || t > 1.0f) {
            return false;
        }
        float low = apexY + (top - apexY) * t - SLACK;
        float high = apexY + (bottom - apexY) * t + SLACK;
        return y >= low && y <= high;
    }
}
