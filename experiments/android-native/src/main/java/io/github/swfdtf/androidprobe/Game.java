package io.github.swfdtf.androidprobe;

import java.util.List;

/** Was die Darstellung braucht: ein Schnappschuss der Buehne und die Eingaben. Nur vom GL-Thread aufrufen. */
public interface Game {

    /** {@return der aktuelle Bildinhalt} */
    View view();

    /** {@return ob gerade ein Uebergang laeuft oder begonnen hat; {@code null}, wenn nie einer lief} */
    default Fade fade() {
        return null;
    }

    /** {@return Breite der logischen Buehne} */
    default float stageWidth() {
        return 1920f;
    }

    /** {@return Hoehe der logischen Buehne} */
    default float stageHeight() {
        return 1080f;
    }

    /** {@return Versatz des Bildschirmwackelns ({@code vpunch}, {@code hpunch}) in Buehneneinheiten: x, y} */
    default float[] shake() {
        return new float[2];
    }

    /** Verwirft den laufenden Uebergang, etwa wenn das alte Bild verloren ist. */
    default void cancelFade() {
    }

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
     * @param u      linker Texturrand (0..1)
     * @param v      oberer Texturrand
     * @param uWidth Texturbreite, negativ = gespiegelt
     * @param vHeight Texturhoehe, negativ = gespiegelt
     */
    record Sprite(String asset, float x, float y, float width, float height, float alpha, float rotate,
                  float pivotX, float pivotY, float u, float v, float uWidth, float vHeight) {
    }

    /**
     * Stand eines Uebergangs; die Felder entsprechen den Uniforms des Desktop-Shaders.
     *
     * @param id       zaehlt jeden begonnenen Uebergang; ein neuer Wert friert das alte Bild ein
     * @param active   ob noch ueberblendet wird
     * @param mode     Shader-Modus
     * @param progress Fortschritt 0..1
     * @param color    Blendfarbe (RGBA)
     * @param ramp     Weichheit der Maske
     * @param reverse  Maske umkehren
     * @param slices   Streifen bzw. Kacheln
     * @param focusX   Iris-Mitte x
     * @param focusY   Iris-Mitte y
     * @param curve    Kurvenvorspannung
     * @param mask     Maskenbild relativ zum Projekt oder {@code null}
     */
    record Fade(int id, boolean active, int mode, float progress, float[] color, float ramp, boolean reverse,
                int slices, float focusX, float focusY, float curve, String mask) {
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
