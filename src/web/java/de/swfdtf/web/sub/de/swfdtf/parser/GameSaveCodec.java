package de.swfdtf.web.sub.de.swfdtf.parser;

import de.swfdtf.parser.GameCode;
import de.swfdtf.web.WebValueCodec;

import java.util.Map;

/**
 * Web-Ersatz: Projektobjekte ohne Reflexion ueber {@link WebValueCodec}; der reflexive Deserialisierer des Desktops
 * darf im Browser nicht erreichbar sein.
 */
public final class GameSaveCodec {

    private GameSaveCodec() {
    }

    /**
     * {@code @Save}-Werte als Text.
     *
     * @param saved Werte je Klasse
     * @return Text
     */
    public static String encode(Map<String, Object> saved) {
        return WebValueCodec.encode(de.swfdtf.web.WebGameClasses.code(), saved);
    }

    /**
     * Gegenstueck zu {@link #encode}.
     *
     * @param code Klassen
     * @param text Text
     * @return Werte
     */
    public static Object decode(GameCode code, String text) {
        return WebValueCodec.decode(code, text);
    }

    /**
     * Im Web gibt es kein Hot-Reload, also auch keine aelteren Fassungen.
     *
     * @param code  Klassen
     * @param value Objekt
     * @return {@code value}
     */
    public static Object convert(GameCode code, Object value) {
        return value;
    }

    /**
     * Ohne eigene Aufloesung.
     *
     * @param code   Klassen
     * @param parent Klassenlader
     * @return {@code parent}
     */
    public static ClassLoader loader(GameCode code, ClassLoader parent) {
        return parent;
    }
}
