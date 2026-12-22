package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.VJavaLexer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Semantische Workspace-Suche ({@code #5313}): findet Anweisungen über das gesamte Projekt anhand eines
 * Musters mit Platzhaltern.
 *
 * <p>Ein Muster besteht aus Wörtern und Satzzeichen einer Anweisung; {@code $name} ist ein Platzhalter für genau
 * ein Wort. Beispiel: {@code show $c at left} findet jede Zeile, die {@code show <beliebig> at left} enthält. Ein
 * Treffer liegt innerhalb einer einzelnen Anweisungszeile ({@link VJavaLexer.TokenType#LINE}); eine Zeile wird je
 * Muster höchstens einmal gemeldet. Die LSP-Anfrage {@code vjava/structuralSearch} liefert die Treffer als Liste
 * mit {@code uri}, {@code line} (1-basiert) und {@code text}.</p>
 */
final class StructuralSearch {

    /** Anfrage-Methode des Sprachservers. */
    static final String METHOD = "vjava/structuralSearch";

    private static final Pattern TOKEN =
            Pattern.compile("\\$[A-Za-z_][A-Za-z0-9_]*|[A-Za-z0-9_]+|\\S");

    private StructuralSearch() {
    }

    /**
     * Ein Treffer im Projekt.
     *
     * @param file Quelldatei
     * @param line 1-basierte Zeile
     * @param text Inhalt der getroffenen Anweisung
     */
    record Match(Path file, int line, String text) {
    }

    /**
     * Sucht ein Muster in allen {@code .vjava}-Dateien unterhalb der Wurzelordner.
     *
     * @param roots   Wurzelordner des Arbeitsbereichs
     * @param pattern Suchmuster mit {@code $name}-Platzhaltern
     * @return Treffer in Dateireihenfolge und Zeilenreihenfolge
     * @throws IOException bei Lesefehlern
     * @throws IllegalArgumentException bei leerem Muster
     */
    static List<Match> search(List<Path> roots, String pattern) throws IOException {
        Objects.requireNonNull(roots, "roots must not be null");
        List<String> query = tokens(Objects.requireNonNull(pattern, "pattern must not be null"));
        if (query.isEmpty()) {
            throw new IllegalArgumentException("Suchmuster ist leer");
        }
        String anchor = firstLiteral(query);
        List<Match> matches = new ArrayList<>();
        for (Path file : scriptFiles(roots)) {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            if (anchor != null && !source.contains(anchor)) {
                continue;
            }
            for (VJavaLexer.Token token : VJavaLexer.tokenize(source, file.toString())) {
                if (token.type() == VJavaLexer.TokenType.LINE && matchesLine(query, token.text())) {
                    matches.add(new Match(file, token.lineNumber(), token.text()));
                }
            }
        }
        return matches;
    }

    /**
     * Beantwortet eine {@code vjava/structuralSearch}-Anfrage.
     *
     * @param params Parameter mit {@code pattern}
     * @param roots  Wurzelordner des Arbeitsbereichs
     * @return Treffer als JSON-Array
     * @throws UncheckedIOException bei Lesefehlern
     */
    static JsonArray request(JsonObject params, List<Path> roots) {
        String pattern = params.get("pattern").getAsString();
        JsonArray result = new JsonArray();
        try {
            for (Match match : search(roots, pattern)) {
                JsonObject entry = new JsonObject();
                entry.addProperty("uri", match.file().toUri().toString());
                entry.addProperty("line", match.line());
                entry.addProperty("text", match.text());
                result.add(entry);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return result;
    }

    /**
     * Zerlegt Text in Muster- oder Anweisungswörter.
     *
     * @param text Muster oder Anweisungszeile
     * @return Wörter, Platzhalter als {@code $name}
     */
    static List<String> tokens(String text) {
        List<String> words = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(text);
        while (matcher.find()) {
            words.add(matcher.group());
        }
        return words;
    }

    /** Das Muster muss die gesamte Anweisung abdecken, nicht nur einen Teil davon. */
    private static boolean matchesLine(List<String> query, String line) {
        List<String> words = tokens(line);
        return words.size() == query.size() && matchesAt(query, words, 0);
    }

    private static boolean matchesAt(List<String> query, List<String> words, int start) {
        for (int i = 0; i < query.size(); i++) {
            String want = query.get(i);
            if (!isPlaceholder(want) && !want.equals(words.get(start + i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isPlaceholder(String word) {
        return word.startsWith("$");
    }

    /** Erstes festes Wort des Musters; die Datei muss es enthalten, damit sie überhaupt passen kann. */
    private static String firstLiteral(List<String> query) {
        for (String word : query) {
            if (!isPlaceholder(word) && word.matches("[A-Za-z0-9_]+")) {
                return word;
            }
        }
        return null;
    }

    private static List<Path> scriptFiles(List<Path> roots) throws IOException {
        List<Path> files = new ArrayList<>();
        for (Path root : roots) {
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> walk = Files.walk(root)) {
                walk.filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().endsWith(".vjava"))
                        .filter(p -> !insideHiddenOrBuild(root.relativize(p)))
                        .sorted()
                        .forEach(files::add);
            }
        }
        return files;
    }

    private static boolean insideHiddenOrBuild(Path relative) {
        for (Path part : relative) {
            String name = part.toString();
            if (name.startsWith(".") || "build".equals(name)) {
                return true;
            }
        }
        return false;
    }
}
