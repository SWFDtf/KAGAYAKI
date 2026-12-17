package de.swfdtf.ai;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Projektglossar: Quellbegriff → vorgegebene Übersetzung ({@code #6039}).
 *
 * @param terms Begriffe; gebeugte Formen mit Umlautwechsel als eigene Einträge führen
 */
public record TranslationGlossary(Map<String, String> terms) {

    private static final Pattern CHARACTER = Pattern.compile("\\bCharacter\\(\\s*\"([^\"]+)\"");

    /**
     * Kopiert die Begriffe.
     *
     * @param terms Begriffe
     */
    public TranslationGlossary {
        terms = Map.copyOf(terms);
    }

    /**
     * Ergänzt die Figurennamen aus {@code Character("…")}-Definitionen; vorhandene Einträge haben Vorrang,
     * neue Namen bleiben unübersetzt.
     *
     * @param script Skripttext mit Definitionen
     * @return erweitertes Glossar
     */
    public TranslationGlossary withCharacterNames(String script) {
        Map<String, String> result = new LinkedHashMap<>(terms);
        Matcher m = CHARACTER.matcher(script);
        while (m.find()) {
            result.putIfAbsent(m.group(1), m.group(1));
        }
        return new TranslationGlossary(result);
    }
}
