package de.swfdtf.xr;

import de.swfdtf.math.Rect2f;

import java.util.List;

/**
 * Bedienbare Menüfläche für den Blick-/Zeigestrahl ({@code #6032}).
 */
public interface XrMenuTarget {

    /**
     * Logische Größe der Fläche.
     *
     * @return Rechteck ab (0, 0) in logischen Pixeln
     */
    Rect2f surface();

    /**
     * Aktuelle Einträge in logischen Pixeln (Ursprung oben links).
     *
     * @return Eintragsflächen
     */
    List<Rect2f> items();

    /**
     * Hebt genau einen Eintrag hervor.
     *
     * @param index Eintrag oder {@code -1} für keinen
     */
    void highlight(int index);

    /**
     * Bestätigt einen Eintrag.
     *
     * @param index Eintrag
     * @return {@code true}, wenn der Eintrag aktiv war und ausgelöst wurde
     */
    boolean activate(int index);
}
