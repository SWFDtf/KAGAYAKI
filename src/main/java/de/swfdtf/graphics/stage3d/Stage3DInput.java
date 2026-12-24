package de.swfdtf.graphics.stage3d;

import java.util.List;

/**
 * Eingaben eines Bildes, geraeteunabhaengig. Tastatur, Gamepad, Maus und Finger werden von der Plattform
 * hierauf abgebildet.
 *
 * @param forward    Laufachse -1..1, positiv vorwaerts
 * @param right      Laufachse -1..1, positiv rechts
 * @param up         Flughoehe -1..1, nur Debug-Flugkamera
 * @param lookYaw    Blickdrehung dieses Bildes in Grad, positiv nach links
 * @param lookPitch  Blickneigung dieses Bildes in Grad, positiv nach oben
 * @param interact   Interagieren gedrueckt (Flanke)
 * @param pointers   Zeigerereignisse dieses Bildes (Maus zaehlt als Zeiger 0)
 * @param viewWidth  Breite der Flaeche, auf die sich die Zeiger beziehen
 * @param viewHeight Hoehe dieser Flaeche
 * @param sprint     Sprinten gehalten
 * @param jump       Springen gedrueckt (Flanke)
 */
public record Stage3DInput(float forward, float right, float up, float lookYaw, float lookPitch, boolean interact,
                           List<Pointer> pointers, float viewWidth, float viewHeight, boolean sprint, boolean jump) {

    /** Art eines Zeigerereignisses. */
    public enum Phase {
        /** Aufgesetzt. */
        DOWN,
        /** Bewegt oder gehalten. */
        MOVE,
        /** Abgehoben. */
        UP
    }

    /**
     * Ein Zeigerereignis.
     *
     * @param id    Finger oder Maus
     * @param phase Art
     * @param x     Position X, 0 links
     * @param y     Position Y, 0 oben
     */
    public record Pointer(long id, Phase phase, float x, float y) {
    }

    /** Keine Eingabe. */
    public static final Stage3DInput NONE = new Stage3DInput(0, 0, 0, 0, 0, false, List.of(), 1, 1);

    /**
     * Eingabe ohne Sprinten und Springen.
     *
     * @param forward    vorwaerts
     * @param right      rechts
     * @param up         Flughoehe
     * @param lookYaw    Blickdrehung
     * @param lookPitch  Blickneigung
     * @param interact   Interagieren
     * @param pointers   Zeiger
     * @param viewWidth  Breite
     * @param viewHeight Hoehe
     */
    public Stage3DInput(float forward, float right, float up, float lookYaw, float lookPitch, boolean interact,
                        List<Pointer> pointers, float viewWidth, float viewHeight) {
        this(forward, right, up, lookYaw, lookPitch, interact, pointers, viewWidth, viewHeight, false, false);
    }

    /** Kopiert die Zeiger. */
    public Stage3DInput {
        pointers = List.copyOf(pointers);
    }

    /**
     * Nur Laufachsen, z. B. fuer Tests.
     *
     * @param forward vorwaerts
     * @param right   rechts
     * @return Eingabe
     */
    public static Stage3DInput move(float forward, float right) {
        return new Stage3DInput(forward, right, 0, 0, 0, false, List.of(), 1, 1);
    }
}
