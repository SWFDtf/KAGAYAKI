package de.swfdtf.web.sub.de.swfdtf.parser;

import de.swfdtf.parser.GameCode;
import de.swfdtf.parser.VJavaCompileException;

import java.nio.file.Path;
import java.util.List;

/**
 * Web-Ersatz: im Browser gibt es kein {@code javac}. Ein Web-Build muss die Klassen vorab erzeugen und mit
 * {@code ScriptRuntime.setGameCode} setzen.
 */
public final class GameCodeCompiler {

    private GameCodeCompiler() {
    }

    /**
     * Schlaegt immer fehl.
     *
     * @param root       ungenutzt
     * @param imports    Namen aus {@code @Java import}
     * @param fullAccess ungenutzt
     * @param previous   bisherige Klassen
     * @return {@code previous}, falls vorhanden
     */
    public static GameCode compile(Path root, List<String> imports, boolean fullAccess, GameCode previous) {
        if (previous != null) {
            return previous;
        }
        throw new VJavaCompileException("Eigene .java-Klassen (" + String.join(", ", imports)
                + ") sind im Web-Build noch nicht enthalten");
    }
}
