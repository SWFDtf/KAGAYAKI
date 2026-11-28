package de.swfdtf.platform;

/**
 * Fenster- bzw. Oberflächenmodell der Plattform ({@code #5422}).
 *
 * <p>Auf Desktop ein GLFW-Fenster, im Web ein Canvas, auf Mobilgeräten die Vollbild-Oberfläche. Größenänderungen
 * meldet der Host über {@link #onResize(int, int)}.</p>
 */
public interface PlatformWindow {

    /**
     * Fenstertitel.
     *
     * @return Titel
     */
    String title();

    /**
     * Setzt den Titel (ohne Wirkung, wo die Plattform keinen Titel kennt).
     *
     * @param title Titel
     */
    void setTitle(String title);

    /**
     * Breite der Zeichenfläche in Pixeln.
     *
     * @return Breite
     */
    int width();

    /**
     * Höhe der Zeichenfläche in Pixeln.
     *
     * @return Höhe
     */
    int height();

    /**
     * Vom Host gemeldete Größenänderung.
     *
     * @param width  neue Breite (> 0)
     * @param height neue Höhe (> 0)
     */
    void onResize(int width, int height);

    /**
     * Versucht, den Mauszeiger ein- oder auszublenden.
     *
     * @param visible gewünschte Sichtbarkeit
     * @return tatsächliche Sichtbarkeit nach dem Aufruf ({@code false} auf Plattformen ohne Cursor)
     */
    boolean setCursorVisible(boolean visible);

    /**
     * Aktuelle Cursor-Sichtbarkeit.
     *
     * @return {@code true}, wenn ein Cursor sichtbar ist
     */
    boolean cursorVisible();
}
