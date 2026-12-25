package de.swfdtf.web.sub.de.swfdtf.parser;

import de.swfdtf.parser.GameCode;
import de.swfdtf.parser.VJavaCompileException;
import de.swfdtf.web.WebGameClasses;

import java.nio.file.Path;
import java.util.List;

/**
 * Web-Ersatz: im Browser gibt es kein {@code javac}. Der Web-Build uebersetzt die Klassen vorab und traegt sie in
 * {@link WebGameClasses} ein.
 */
public final class GameCodeCompiler {

    private GameCodeCompiler() {
    }

    /**
     * Liefert die beim Build uebersetzten Klassen.
     *
     * @param root       ungenutzt
     * @param imports    Namen aus {@code @Java import}
     * @param fullAccess ob das Projekt freigeschaltet ist
     * @param previous   bisherige Klassen
     * @return Projektklassen
     */
    public static GameCode compile(Path root, List<String> imports, boolean fullAccess, GameCode previous) {
        if (previous != null) {
            return previous;
        }
        GameCode code = WebGameClasses.create(imports, fullAccess);
        if (code != null) {
            return code;
        }
        throw new VJavaCompileException("Eigene .java-Klassen (" + String.join(", ", imports)
                + ") sind in diesem Web-Build nicht enthalten");
    }
}
