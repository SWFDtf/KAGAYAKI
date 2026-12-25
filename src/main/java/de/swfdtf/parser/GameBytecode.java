package de.swfdtf.parser;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Uebersetzte {@code .java}-Dateien eines Projekts; so koennen Exporte sie ohne Quelltext mitliefern.
 *
 * @param classes Binaername und Klassendatei
 * @param sources Binaername der Klasse auf oberster Ebene und Projektpfad ihrer Datei
 */
public record GameBytecode(Map<String, byte[]> classes, Map<String, String> sources) {

    /** Kopiert die Maps. */
    public GameBytecode {
        classes = Collections.unmodifiableMap(new LinkedHashMap<>(classes));
        sources = Collections.unmodifiableMap(new LinkedHashMap<>(sources));
    }
}
