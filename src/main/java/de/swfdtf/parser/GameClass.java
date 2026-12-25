package de.swfdtf.parser;

import de.swfdtf.game.Game;

import java.util.List;
import java.util.Map;

/**
 * Eine Klasse aus den {@code .java}-Dateien des Projekts, so wie die Laufzeit sie braucht. Die Desktop-Fassung ist
 * {@link ReflectiveGameClass}; Plattformen ohne Reflexion erzeugen eigene Implementierungen und uebergeben sie mit
 * {@link GameCode#of}.
 */
public interface GameClass {

    /**
     * Ereignis, fuer das eine Methode angemeldet ist.
     *
     * @param kind   Art
     * @param value  Label, Id oder Zeichner-Name; leer, wenn die Annotation keinen hat
     * @param method Schluessel fuer {@link GameClass#fire}
     */
    record Hook(Kind kind, String value, String method) {
    }

    /** Art eines Ereignisses. */
    enum Kind {
        /** {@code @EveryFrame}. */
        FRAME,
        /** {@code @OnLabel}. */
        LABEL,
        /** {@code @OnClick}. */
        CLICK,
        /** {@code @OnZone}. */
        ZONE,
        /** {@code @OnSave}. */
        SAVE,
        /** {@code @OnLoad}. */
        LOAD,
        /** {@code @Draw}. */
        DRAW
    }

    /**
     * Name in Skripten.
     *
     * @return einfacher Name
     */
    String name();

    /**
     * Name im Spielstand.
     *
     * @return Binaername
     */
    String binaryName();

    /**
     * Java-Klasse der Objekte.
     *
     * @return Klasse
     */
    Class<?> type();

    /**
     * Ob sich das eine Objekt der Klasse ohne Argumente erzeugen laesst; nur dann haben seine {@code @Save}-Felder
     * einen Platz im Spielstand.
     *
     * @return ob ohne Argumente erzeugbar
     */
    boolean hasEmptyConstructor();

    /**
     * Neues Objekt.
     *
     * @param args Argumente
     * @param game Engine, wird vor dem ersten Methodenaufruf gesetzt
     * @return Objekt
     */
    Object create(List<Object> args, Game game);

    /**
     * Ob es eine aufrufbare statische Methode gibt.
     *
     * @param method Name
     * @return ob statisch
     */
    boolean isStatic(String method);

    /**
     * Ruft eine {@code @VJava}-Methode.
     *
     * @param target Objekt; {@code null} bei statischen Methoden
     * @param method Name
     * @param args   Argumente
     * @param game   Engine
     * @return Ergebnis
     * @throws GameFault wenn die Methode selbst eine Ausnahme wirft
     */
    Object call(Object target, String method, List<Object> args, Game game);

    /**
     * Oeffentliches Feld, Enum-Konstante oder parameterlose {@code @VJava}-Methode.
     *
     * @param target Objekt; {@code null} fuer den Zugriff ueber den Klassennamen
     * @param member Name
     * @param game   Engine
     * @return Wert
     */
    Object member(Object target, String member, Game game);

    /**
     * Angemeldete Ereignisse.
     *
     * @return Ereignisse
     */
    List<Hook> hooks();

    /**
     * Fuehrt ein Ereignis aus.
     *
     * @param target   Objekt
     * @param hook     Ereignis aus {@link #hooks()}
     * @param argument Labelname, Sekunden oder Zeichenflaeche; {@code null}, wenn keines passt
     * @param game     Engine
     */
    void fire(Object target, Hook hook, Object argument, Game game);

    /**
     * Ob es {@code @Save}-Felder gibt.
     *
     * @return ob etwas zu speichern ist
     */
    boolean hasSaveFields();

    /**
     * Zustand eines Objekts.
     *
     * @param target    Objekt
     * @param allFields alle Felder (Objekt in einer Skriptvariablen) statt nur {@code @Save}
     * @return Feldname und Wert
     */
    Map<String, Object> state(Object target, boolean allFields);

    /**
     * Setzt Felder.
     *
     * @param target Objekt
     * @param state  Feldname und Wert; unbekannte Namen werden uebergangen
     */
    void apply(Object target, Map<String, Object> state);

    /**
     * Baut ein gespeichertes Objekt wieder auf.
     *
     * @param state Feldname und Wert
     * @return neues Objekt
     */
    Object restore(Map<String, Object> state);
}
