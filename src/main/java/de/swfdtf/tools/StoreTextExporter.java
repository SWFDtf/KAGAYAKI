package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Store- und Achievement-Texte aus demselben {@code translate}-Ablauf wie das Spiel ({@code #2740}): Schlüssel,
 * die mit {@code store.}, {@code achievement.} oder {@code patch.} beginnen, je Sprache als JSON.
 */
public final class StoreTextExporter {

    private static final List<String> PREFIXES = List.of("store.", "achievement.", "patch.");

    /**
     * Ergebnis.
     *
     * @param json je Sprache eine Datei im Steam-Format
     * @param findings fehlende Schlüssel und veränderte Eigennamen; leer, wenn alles stimmt
     */
    public record Result(Map<String, String> json, List<String> findings) {
    }

    private StoreTextExporter() {
    }

    /**
     * Exportiert und prüft.
     *
     * @param project Projekt
     * @param sourceLanguage Sprache, deren Schlüssel gelten, z. B. {@code english}
     * @param languages Zielsprachen
     * @param names Eigennamen zusätzlich zu den Figurennamen
     * @return Dateien und Befunde
     */
    public static Result export(VJavaAst.ProjectAst project, String sourceLanguage, List<String> languages,
                                Collection<String> names) {
        List<String> proper = new ArrayList<>(names);
        project.characters().values().forEach(character -> proper.add(character.displayName()));
        Map<String, String> source = strings(project, sourceLanguage);
        Map<String, String> json = new LinkedHashMap<>();
        List<String> findings = new ArrayList<>();
        List<String> all = new ArrayList<>(List.of(sourceLanguage));
        all.addAll(languages);
        for (String language : all) {
            Map<String, String> own = strings(project, language);
            source.forEach((key, text) -> {
                String translated = own.get(key);
                if (translated == null) {
                    findings.add(language + ": " + key + " fehlt");
                    return;
                }
                proper.stream().filter(name -> !name.isBlank() && text.contains(name) && !translated.contains(name))
                        .forEach(name -> findings.add(language + ": " + key + " ohne Eigennamen " + name));
            });
            json.put(language, source.keySet().stream().filter(own::containsKey)
                    .map(key -> "    " + LocDeltaPackager.quote(key) + ": " + LocDeltaPackager.quote(own.get(key)))
                    .collect(Collectors.joining(",\n", "{\n  \"language\": " + LocDeltaPackager.quote(language)
                            + ",\n  \"tokens\": {\n", "\n  }\n}\n")));
        }
        return new Result(json, findings);
    }

    private static Map<String, String> strings(VJavaAst.ProjectAst project, String language) {
        Map<String, String> result = new LinkedHashMap<>();
        project.translations().stream().filter(b -> b.language().equals(language))
                .forEach(block -> block.entries().forEach(e -> {
                    if (e.translatedText() != null && PREFIXES.stream().anyMatch(e.originalText()::startsWith)) {
                        result.put(e.originalText(), e.translatedText());
                    }
                }));
        return result;
    }
}
