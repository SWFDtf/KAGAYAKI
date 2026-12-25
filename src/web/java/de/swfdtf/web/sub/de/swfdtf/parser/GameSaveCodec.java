package de.swfdtf.web.sub.de.swfdtf.parser;

import de.swfdtf.parser.GameCode;

import java.util.Map;

/**
 * Web-Ersatz: im Browser gibt es noch keine Projektklassen ({@code GameCodeCompiler}). Wer sie vorkompiliert
 * mitliefert, speichert ihre Werte hier ueber den Web-Spielstand.
 */
public final class GameSaveCodec {

    private GameSaveCodec() {
    }

    /**
     * Noch nicht unterstuetzt.
     *
     * @param saved Werte
     * @return nie
     */
    public static String encode(Map<String, Object> saved) {
        throw unsupported();
    }

    /**
     * Noch nicht unterstuetzt.
     *
     * @param code Klassen
     * @param json Text
     * @return nie
     */
    public static Object decode(GameCode code, String json) {
        throw unsupported();
    }

    /**
     * Noch nicht unterstuetzt.
     *
     * @param code  Klassen
     * @param value Objekt
     * @return nie
     */
    public static Object convert(GameCode code, Object value) {
        throw unsupported();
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

    private static UnsupportedOperationException unsupported() {
        return new UnsupportedOperationException("@Save ist im Web-Build noch nicht unterstuetzt");
    }
}
