package de.swfdtf.game;

import java.util.function.Consumer;

/**
 * Die Engine aus Sicht eigener Java-Klassen. Ein Feld vom Typ {@code Game} setzt die Engine selbst, bevor die
 * erste Methode laeuft.
 */
public interface Game {

    /**
     * Liefert: Skriptvariablen.
     *
     * @return Skriptvariablen
     */
    GameVars vars();

    /**
     * Liefert: Bilder und Figuren auf der Buehne.
     *
     * @return Bilder und Figuren auf der Buehne
     */
    GameScene scene();

    /**
     * Liefert: Musik und Klaenge.
     *
     * @return Musik und Klaenge
     */
    GameAudio audio();

    /**
     * Liefert: 3D-Buehne.
     *
     * @return 3D-Buehne
     */
    GameStage stage3d();

    /**
     * Liefert: Protokoll.
     *
     * @return Protokoll
     */
    GameLog log();

    /**
     * Springt ohne Wiederkehr in ein Label, sobald der laufende Aufruf beendet ist.
     *
     * @param label Zielabel
     */
    void jump(String label);

    /**
     * Ruft ein Label als Unterprogramm auf.
     *
     * @param label    Zielabel
     * @param onReturn erhaelt den Rueckgabewert von {@code return} (auch {@code null})
     */
    void call(String label, Consumer<Object> onReturn);

    /**
     * Fuehrt {@code task} nach einer Spielzeit im Spiel-Takt aus. Offene Aufgaben werden nicht gespeichert.
     *
     * @param seconds Spielsekunden
     * @param task    Aufgabe
     */
    void after(double seconds, Runnable task);
}
