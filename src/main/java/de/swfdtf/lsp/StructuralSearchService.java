package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Semantische Workspace-Suche ({@code #5313}): LSP-Erweiterung {@value #METHOD} für AST-/Anweisungsmuster mit
 * Platzhaltern über das gesamte Projekt.
 *
 * <p>Platzhalter der Form {@code $name} stehen für genau ein Wort; tritt derselbe Platzhalter mehrfach im Muster auf,
 * müssen alle Vorkommen dasselbe Wort binden. Kommentarzeilen ({@code #}, {@code //}) und eingebettete Java-Blöcke
 * ({@code @->{ ... }<<}) werden ignoriert. Bereits in der {@link AnalysisDatabase} gehaltene Dokumente werden direkt
 * im Speicher durchsucht, übrige Dateien unterhalb der Workspace-Wurzeln parallel gelesen und über Literal-Vorfilter
 * schnell abgeglichen.</p>
 */
public final class StructuralSearchService {

    /** LSP-Erweiterungsmethode für die strukturelle Suche. */
    public static final String METHOD = "vjava/structuralSearch";

    private static final Pattern TOKEN = Pattern.compile("\\$[A-Za-z_][A-Za-z0-9_]*|[A-Za-z0-9_]+|\\S");
    private static final int PARALLEL_FILE_THRESHOLD = 64;

    private StructuralSearchService() {
    }

    /**
     * Ein Treffer im Arbeitsbereich.
     *
     * @param uri  Dokument-URI
     * @param line 1-basierte Zeilennummer
     * @param text bereinigte Anweisungszeile
     */
    public record Match(String uri, int line, String text) {
        /**
         * Prüft die Pflichtfelder.
         *
         * @param uri  Dokument-URI
         * @param line 1-basierte Zeilennummer
         * @param text Anweisungstext
         */
        public Match {
            Objects.requireNonNull(uri, "uri must not be null");
            Objects.requireNonNull(text, "text must not be null");
        }
    }

    /**
     * Durchsucht alle {@code .vjava}-Dateien unterhalb der Wurzelordner nach einem Muster mit Platzhaltern.
     *
     * @param roots   Wurzelordner des Arbeitsbereichs
     * @param pattern Suchmuster (z. B. {@code show $c at left})
     * @return Treffer sortiert nach URI und Zeile
     * @throws IOException              bei Lesefehlern
     * @throws IllegalArgumentException bei leerem Muster
     */
    public static List<Match> search(List<Path> roots, String pattern) throws IOException {
        return search(null, roots, pattern);
    }

    /**
     * Durchsucht alle bekannten Dokumente der {@link AnalysisDatabase} sowie noch nicht geladene {@code .vjava}-Dateien
     * unterhalb der Wurzelordner.
     *
     * @param db      optionale Analyse-Datenbank (kann {@code null} sein)
     * @param roots   Wurzelordner des Arbeitsbereichs
     * @param pattern Suchmuster (z. B. {@code show $c at left})
     * @return Treffer sortiert nach URI und Zeile
     * @throws IOException              bei Lesefehlern
     * @throws IllegalArgumentException bei leerem Muster
     */
    public static List<Match> search(AnalysisDatabase db, List<Path> roots, String pattern) throws IOException {
        Objects.requireNonNull(roots, "roots must not be null");
        List<String> query = tokens(Objects.requireNonNull(pattern, "pattern must not be null"));
        if (query.isEmpty()) {
            throw new IllegalArgumentException("Suchmuster ist leer");
        }
        List<String> literals = literalTokens(query);

        Map<String, String> inMemory = new LinkedHashMap<>();
        if (db != null) {
            for (String uri : db.files()) {
                String text = db.fileText(uri);
                if (text != null) {
                    inMemory.put(uri, text);
                }
            }
        }
        List<Path> diskFiles = new ArrayList<>();
        for (Path file : scriptFiles(roots)) {
            String uri = file.toUri().toString();
            if (!inMemory.containsKey(uri)) {
                diskFiles.add(file);
            }
        }

        List<Match> matches = new ArrayList<>();
        for (Map.Entry<String, String> entry : inMemory.entrySet()) {
            searchSource(entry.getKey(), entry.getValue(), query, literals, matches);
        }
        if (diskFiles.size() >= PARALLEL_FILE_THRESHOLD) {
            List<List<Match>> partial = diskFiles.parallelStream()
                    .map(file -> searchFileUnchecked(file, query, literals))
                    .toList();
            for (List<Match> chunk : partial) {
                matches.addAll(chunk);
            }
        } else {
            for (Path file : diskFiles) {
                String source = Files.readString(file, StandardCharsets.UTF_8);
                searchSource(file.toUri().toString(), source, query, literals, matches);
            }
        }
        matches.sort(Comparator.comparing(Match::uri).thenComparingInt(Match::line));
        return matches;
    }

    /**
     * Beantwortet eine {@value #METHOD}-LSP-Anfrage.
     *
     * @param params Parameterobjekt mit {@code pattern}
     * @param db     Analyse-Datenbank des Servers
     * @param roots  Wurzelordner des Arbeitsbereichs
     * @return JSON-Array mit Treffern ({@code uri}, {@code line}, {@code text})
     * @throws UncheckedIOException bei Lesefehlern
     */
    public static JsonArray request(JsonObject params, AnalysisDatabase db, List<Path> roots) {
        if (params == null || !params.has("pattern") || !params.get("pattern").isJsonPrimitive()) {
            throw new IllegalArgumentException("Parameter 'pattern' fehlt");
        }
        String pattern = params.get("pattern").getAsString();
        JsonArray out = new JsonArray();
        try {
            for (Match match : search(db, roots, pattern)) {
                JsonObject obj = new JsonObject();
                obj.addProperty("uri", match.uri());
                obj.addProperty("line", match.line());
                obj.addProperty("text", match.text());
                out.add(obj);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out;
    }

    /**
     * Zerlegt Muster oder Anweisungszeile in Wörter und Satzzeichen.
     *
     * @param text Text
     * @return Token-Liste
     */
    public static List<String> tokens(String text) {
        List<String> words = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(text);
        while (matcher.find()) {
            words.add(matcher.group());
        }
        return words;
    }

    private static List<Match> searchFileUnchecked(Path file, List<String> query, List<String> literals) {
        try {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            List<Match> local = new ArrayList<>();
            searchSource(file.toUri().toString(), source, query, literals, local);
            return local;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void searchSource(String uri, String source, List<String> query, List<String> literals,
                                     List<Match> out) {
        for (String lit : literals) {
            if (!source.contains(lit)) {
                return;
            }
        }
        boolean inJavaBlock = false;
        int lineNo = 0;
        int pos = 0;
        int len = source.length();
        while (pos <= len) {
            int nl = source.indexOf('\n', pos);
            int end = nl < 0 ? len : nl;
            lineNo++;
            String raw = source.substring(pos, end);
            if (!raw.isEmpty() && raw.charAt(raw.length() - 1) == '\r') {
                raw = raw.substring(0, raw.length() - 1);
            }
            if (inJavaBlock) {
                if (raw.contains("}<<")) {
                    inJavaBlock = false;
                }
            } else {
                String trimmed = raw.strip();
                if (trimmed.contains("@->{")) {
                    if (!trimmed.contains("}<<")) {
                        inJavaBlock = true;
                    }
                } else if (!trimmed.isEmpty() && !trimmed.startsWith("#") && !trimmed.startsWith("//")) {
                    String code = stripLineComment(trimmed);
                    if (containsAllLiterals(code, literals) && matchesStatement(query, code)) {
                        out.add(new Match(uri, lineNo, code));
                    }
                }
            }
            if (nl < 0) {
                break;
            }
            pos = nl + 1;
        }
    }

    private static String stripLineComment(String line) {
        boolean inString = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\\' && inString && i + 1 < line.length()) {
                i++;
                continue;
            }
            if (c == '"') {
                inString = !inString;
            } else if (!inString) {
                if (c == '#') {
                    return line.substring(0, i).stripTrailing();
                }
                if (c == '/' && i + 1 < line.length() && line.charAt(i + 1) == '/') {
                    return line.substring(0, i).stripTrailing();
                }
            }
        }
        return line;
    }

    private static boolean containsAllLiterals(String line, List<String> literals) {
        for (String lit : literals) {
            if (!line.contains(lit)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesStatement(List<String> query, String line) {
        List<String> words = tokens(line);
        if (words.size() != query.size()) {
            return false;
        }
        Map<String, String> bindings = null;
        for (int i = 0; i < query.size(); i++) {
            String want = query.get(i);
            String actual = words.get(i);
            if (want.startsWith("$")) {
                if (bindings == null) {
                    bindings = new HashMap<>(4);
                }
                String prev = bindings.putIfAbsent(want, actual);
                if (prev != null && !prev.equals(actual)) {
                    return false;
                }
            } else if (!want.equals(actual)) {
                return false;
            }
        }
        return true;
    }

    private static List<String> literalTokens(List<String> query) {
        List<String> out = new ArrayList<>();
        for (String token : query) {
            if (!token.startsWith("$")) {
                out.add(token);
            }
        }
        return out;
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
