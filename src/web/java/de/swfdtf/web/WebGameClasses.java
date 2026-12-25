package de.swfdtf.web;

import de.swfdtf.parser.GameClass;
import de.swfdtf.parser.GameCode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Register der zur Build-Zeit übersetzten eigenen {@code .java}-Klassen; die Startklasse füllt es. */
public final class WebGameClasses {

    private static final List<GameClass> CLASSES = new ArrayList<>();
    private static final Map<String, String> SOURCES = new LinkedHashMap<>();
    private static GameCode code;

    private WebGameClasses() {
    }

    /**
     * Trägt eine Klasse ein.
     *
     * @param gameClass erzeugte Klasse
     * @param source    Projektpfad der Datei, leer bei inneren Klassen
     */
    public static void register(GameClass gameClass, String source) {
        CLASSES.add(gameClass);
        if (!source.isEmpty()) {
            SOURCES.put(gameClass.binaryName(), source);
        }
    }

    /**
     * Baut die Projektklassen.
     *
     * @param imports    Namen aus {@code @Java import}
     * @param fullAccess ob das Projekt freigeschaltet ist
     * @return Projektklassen oder {@code null}, wenn der Build keine enthält
     */
    public static GameCode create(List<String> imports, boolean fullAccess) {
        if (code == null && !CLASSES.isEmpty()) {
            code = GameCode.of(CLASSES, SOURCES, imports, fullAccess);
        }
        return code;
    }

    /**
     * Die laufenden Projektklassen.
     *
     * @return Klassen oder {@code null}
     */
    public static GameCode code() {
        return code;
    }
}
