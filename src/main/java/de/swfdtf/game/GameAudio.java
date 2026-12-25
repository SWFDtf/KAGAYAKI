package de.swfdtf.game;

/** Musik und Klaenge. */
public interface GameAudio {

    /**
     * Nimmt an: Datei im Projekt.
     *
     * @param file Datei im Projekt
     */
    void music(String file);

    /** Haelt die Musik an. */
    void stopMusic();

    /**
     * Nimmt an: Datei im Projekt.
     *
     * @param file Datei im Projekt
     */
    void sound(String file);
}
