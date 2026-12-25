package de.swfdtf.game;

/** Engine-Protokoll. */
public interface GameLog {

    /**
     * Nimmt an: Hinweis.
     *
     * @param message Hinweis
     */
    void info(String message);

    /**
     * Nimmt an: Warnung.
     *
     * @param message Warnung
     */
    void warn(String message);
}
