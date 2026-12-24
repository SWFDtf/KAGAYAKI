package io.github.swfdtf.androidprobe;

import java.util.List;

/** Was die Darstellung braucht: ein Schnappschuss der Buehne und die Eingaben. Nur vom GL-Thread aufrufen. */
public interface Game {

    /** {@return der aktuelle Bildinhalt} */
    View view();

    /**
     * Zeit fortschreiben (Pausen, Menue-Fristen, Bewegungen).
     *
     * @param dt Sekunden
     */
    void update(double dt);

    /** Ein Tipp ausserhalb eines Menues: weiter. */
    void advance();

    /**
     * Menueoption waehlen.
     *
     * @param index Index aus {@link Option#index()}
     */
    void choose(int index);

    /**
     * Beantwortet die offene Texteingabe.
     *
     * @param text Eingabe
     */
    default void submit(String text) {
    }

    /** Menueknopf oder Zurueck-Taste: Pausenmenue auf oder zu. */
    default void toggleMenu() {
    }

    /**
     * Ein Bild in der logischen Flaeche 1920x1080 (Ursprung oben links).
     *
     * @param asset  Pfad relativ zum Projekt
     * @param x      links
     * @param y      oben
     * @param width  Breite
     * @param height Hoehe
     * @param alpha  Deckkraft
     * @param rotate Drehung in Grad
     * @param pivotX Drehpunkt x
     * @param pivotY Drehpunkt y
     */
    record Sprite(String asset, float x, float y, float width, float height, float alpha, float rotate,
                  float pivotX, float pivotY) {
    }

    /**
     * Eine Menuezeile.
     *
     * @param index   Rueckgabewert fuer {@link Game#choose(int)}
     * @param text    Beschriftung ohne Markup
     * @param enabled waehlbar
     */
    record Option(int index, String text, boolean enabled) {
    }

    /**
     * Offene Texteingabe.
     *
     * @param prompt    Frage
     * @param value     Vorgabe
     * @param maxLength Hoechstlaenge, {@code <= 0} = beliebig
     */
    record Input(String prompt, String value, int maxLength) {
    }

    /**
     * Bildinhalt.
     *
     * @param background Pfad des Hintergrunds oder {@code null}
     * @param sprites    Figuren von hinten nach vorn
     * @param speaker    Sprechername oder {@code null}
     * @param color      Farbe des Namens (ARGB)
     * @param text       Text des Textkastens, leer = kein Kasten
     * @param nvl        Text darf fast den ganzen Schirm fuellen
     * @param options    Menue, leer = keines
     * @param input      offene Texteingabe oder {@code null}
     * @param menuButton Knopf fuer das Pausenmenue zeigen
     */
    record View(String background, List<Sprite> sprites, String speaker, int color, String text, boolean nvl,
                List<Option> options, Input input, boolean menuButton) {
    }
}
