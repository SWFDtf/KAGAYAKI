package de.swfdtf.game;

/**
 * Zeichenflaeche in logischen Spielkoordinaten (Ursprung oben links) mit den Eingaben des Bildes. Welche Eingaben
 * der Zeichner damit fuer sich behaelt, steht bei {@link Draw}.
 */
public interface GameCanvas {

    /**
     * Liefert: Breite.
     *
     * @return Breite
     */
    double width();

    /**
     * Liefert: Hoehe.
     *
     * @return Hoehe
     */
    double height();

    /**
     * Methode {@code rect}.
     *
     * @param x      links
     * @param y      oben
     * @param w      Breite
     * @param h      Hoehe
     * @param color  {@code #rgb}, {@code #rrggbb} oder {@code #rrggbbaa}
     */
    void rect(double x, double y, double w, double h, String color);

    /**
     * Methode {@code line}.
     *
     * @param x1    Anfang
     * @param y1    Anfang
     * @param x2    Ende
     * @param y2    Ende
     * @param width Strichbreite
     * @param color Farbe wie bei {@link #rect}
     */
    void line(double x1, double y1, double x2, double y2, double width, String color);

    /**
     * Methode {@code image}.
     *
     * @param image Bilddatei oder Bildname
     * @param x     links
     * @param y     oben
     * @param w     Breite
     * @param h     Hoehe
     */
    void image(String image, double x, double y, double w, double h);

    /**
     * Methode {@code text}.
     *
     * @param text  Text
     * @param x     links
     * @param y     Grundlinie
     * @param color Farbe wie bei {@link #rect}
     */
    void text(String text, double x, double y, String color);

    /**
     * Liefert: Zeiger x.
     *
     * @return Zeiger x
     */
    double mouseX();

    /**
     * Liefert: Zeiger y.
     *
     * @return Zeiger y
     */
    double mouseY();

    /**
     * Liefert: ob in diesem Bild geklickt oder getippt wurde.
     *
     * @return ob in diesem Bild geklickt oder getippt wurde
     */
    boolean clicked();

    /**
     * Methode {@code pressed}.
     *
     * @param action {@code left}, {@code right}, {@code up}, {@code down}, {@code confirm} oder {@code cancel}
     *               (Tastatur und Gamepad)
     * @return ob in diesem Bild neu gedrueckt
     */
    boolean pressed(String action);
}
