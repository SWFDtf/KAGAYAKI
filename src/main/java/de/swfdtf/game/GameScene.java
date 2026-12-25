package de.swfdtf.game;

/** Bilder und Figuren der 2D-Buehne. */
public interface GameScene {

    /**
     * Nimmt an: Bildname wie bei {@code scene}.
     *
     * @param image Bildname wie bei {@code scene}
     */
    void background(String image);

    /**
     * Methode {@code show}.
     *
     * @param image Bildname wie bei {@code show}
     * @param x     logische Position
     * @param y     logische Position
     */
    void show(String image, double x, double y);

    /**
     * Nimmt an: Bild-Tag wie bei {@code hide}.
     *
     * @param tag Bild-Tag wie bei {@code hide}
     */
    void hide(String tag);
}
