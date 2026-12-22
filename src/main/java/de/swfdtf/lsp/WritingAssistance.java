package de.swfdtf.lsp;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Bündelt die Schreibhilfen für Dialoge ({@code #5318}–{@code #5320}) als Diagnosen des Servers. Wörterbücher liegen
 * je Arbeitsbereich in {@code dictionaries/<sprache>.dic} (mit optionaler {@code .aff}), das Projekt-Wörterbuch in
 * {@code dictionaries/project.txt} (ein Wort je Zeile; {@code # language: xx} setzt die Ausgangssprache, sonst
 * {@code de}).
 */
final class WritingAssistance {

    private static final String LANGUAGE_DIRECTIVE = "# language:";

    private record Cached(long stamp, HunspellDictionary dictionary) {
    }

    private final AnalysisDatabase db;
    private final ProjectIndex index;
    private final Supplier<List<Path>> roots;
    private final Map<Path, Cached> cache = new HashMap<>();

    /**
     * Erzeugt die Schreibhilfen.
     *
     * @param db    Analyse-Datenbank
     * @param index Projektindex
     * @param roots Arbeitsbereichsordner
     */
    WritingAssistance(AnalysisDatabase db, ProjectIndex index, Supplier<List<Path>> roots) {
        this.db = db;
        this.index = index;
        this.roots = roots;
    }

    /**
     * Berechnet Rechtschreib-, Stil- und Stimmhinweise eines Dokuments.
     *
     * @param uri Dokument-URI
     * @return Diagnosen
     */
    List<AnalysisDatabase.Diagnostic> diagnostics(String uri) {
        FileTokenIndex idx = index.of(uri);
        if (idx == null) {
            return List.of();
        }
        Set<String> characters = new HashSet<>();
        Set<String> ruleFiles = new HashSet<>();
        for (ProjectIndex.DeclSite site : index.allDeclarations()) {
            if (site.decl().kind().equals("character")) {
                characters.add(site.decl().name());
                ruleFiles.add(site.uri());
            }
        }
        List<DialogueLines.Line> lines = DialogueLines.extract(idx, characters);
        if (lines.isEmpty()) {
            return List.of();
        }
        Map<String, HunspellDictionary> dictionaries = new HashMap<>();
        Set<String> projectWords = new HashSet<>();
        String language = loadProject(dictionaries, projectWords);
        List<AnalysisDatabase.Diagnostic> out = new ArrayList<>();
        if (!dictionaries.isEmpty()) {
            Set<String> names = new HashSet<>(characters);
            for (String file : db.files()) {
                names.addAll(DialogueSpellChecker.declaredNames(db.fileText(file)));
            }
            out.addAll(new DialogueSpellChecker(dictionaries, projectWords, language).check(lines, names));
        }
        out.addAll(ProseStyleAnalyzer.analyze(lines, language));
        Map<String, List<VoiceConsistencyHints.Rule>> rules = new HashMap<>();
        ruleFiles.forEach(file -> rules.putAll(VoiceConsistencyHints.rules(index.of(file))));
        out.addAll(VoiceConsistencyHints.check(lines, rules));
        return out;
    }

    private String loadProject(Map<String, HunspellDictionary> dictionaries, Set<String> projectWords) {
        String language = "de";
        for (Path root : roots.get()) {
            Path dir = root.resolve("dictionaries");
            if (!Files.isDirectory(dir)) {
                continue;
            }
            try (Stream<Path> files = Files.list(dir)) {
                for (Path file : files.sorted().toList()) {
                    String name = file.getFileName().toString();
                    if (name.equals("project.txt")) {
                        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                            if (line.startsWith(LANGUAGE_DIRECTIVE)) {
                                language = line.substring(LANGUAGE_DIRECTIVE.length()).trim();
                            } else if (!line.startsWith("#") && !line.isBlank()) {
                                projectWords.add(line.trim());
                            }
                        }
                    } else if (name.endsWith(".dic")) {
                        dictionaries.put(name.substring(0, name.length() - 4), load(file));
                    }
                }
            } catch (IOException | UncheckedIOException e) {
                // Nicht lesbare Wörterbücher werden übersprungen; die übrigen Hinweise bleiben.
            }
        }
        return language;
    }

    private HunspellDictionary load(Path dic) throws IOException {
        Path aff = dic.resolveSibling(dic.getFileName().toString().replaceFirst("\\.dic$", ".aff"));
        boolean hasAff = Files.isRegularFile(aff);
        long stamp = Files.getLastModifiedTime(dic).toMillis()
                + (hasAff ? 31 * Files.getLastModifiedTime(aff).toMillis() : 0);
        Cached cached = cache.get(dic);
        if (cached == null || cached.stamp() != stamp) {
            cached = new Cached(stamp, HunspellDictionary.parse(
                    hasAff ? Files.readAllBytes(aff) : new byte[0], Files.readAllBytes(dic)));
            cache.put(dic, cached);
        }
        return cached.dictionary();
    }
}
