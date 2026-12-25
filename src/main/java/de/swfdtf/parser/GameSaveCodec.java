package de.swfdtf.parser;

import com.google.gson.JsonParser;
import de.swfdtf.game.Game;
import de.swfdtf.state.SaveValueCodec;

import java.util.Map;

/**
 * Der Weg der Projektobjekte durch {@link SaveValueCodec}. Eigene Klasse, weil der Web-Build sie ersetzt: der
 * reflexive Deserialisierer darf dort nicht erreichbar sein.
 */
final class GameSaveCodec {

    private GameSaveCodec() {
    }

    /** {@code @Save}-Werte als Text, so wie sie in der Variablen liegen. */
    static String encode(Map<String, Object> saved) {
        return SaveValueCodec.encode(saved).toString();
    }

    static Object decode(GameCode code, String json) {
        return SaveValueCodec.decode(JsonParser.parseString(json), loader(code, Game.class.getClassLoader()));
    }

    /** Objekt einer aelteren Fassung in eines der heutigen Klasse umwandeln. */
    static Object convert(GameCode code, Object value) {
        return SaveValueCodec.decode(SaveValueCodec.encode(value), loader(code, Game.class.getClassLoader()));
    }

    static ClassLoader loader(GameCode code, ClassLoader parent) {
        return SaveValueCodec.projectLoader(parent, code);
    }
}
