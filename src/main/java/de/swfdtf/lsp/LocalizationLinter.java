package de.swfdtf.lsp;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Übersetzungs-Diagnosen ({@code #5268}) für {@code translate <sprache> strings:}-Blöcke mit {@code old}/{@code new}
 * Paaren. Gemeldet werden fehlende Übersetzungsschlüssel je Sprache (auch leere Übersetzungen), ungenutzte
 * Schlüssel, die im Projektcode nirgends als Text vorkommen, und Platzhalter-Abweichungen zwischen Original und
 * Übersetzung. Platzhalter sind {@code {name}} und {@code [name]}; Markup wie {@code {b}}, {@code {/b}} oder
 * {@code {color=#f00}} zählt nicht dazu.
 */
final class LocalizationLinter {

    /** Diagnosecode für einen fehlenden oder leeren Übersetzungsschlüssel. */
    static final String MISSING_KEY = "LOC_MISSING_KEY";

    /** Diagnosecode für einen Übersetzungsschlüssel, den der Code nicht verwendet. */
    static final String UNUSED_KEY = "LOC_UNUSED_KEY";

    /** Diagnosecode für Platzhalter, die im Original und in der Übersetzung nicht übereinstimmen. */
    static final String PLACEHOLDER = "LOC_PLACEHOLDER_MISMATCH";

    /**
     * Ein Befund.
     *
     * @param code    Diagnosecode
     * @param file    Datei
     * @param line    1-basierte Zeile
     * @param message Meldung
     */
    record Finding(String code, String file, int line, String message) {
    }

    private record Entry(String lang, String key, String value, String file, int line) {
    }

    private record Header(String lang, String file, int line) {
    }

    private record Parsed(List<Entry> entries, List<Header> headers) {
    }

    private static final Pattern HEADER = Pattern.compile("^translate\\s+(\\w+)\\s+strings\\s*:\\s*$");
    private static final Pattern OLD = Pattern.compile("^\\s+old\\s+\"((?:[^\"\\\\]|\\\\.)*)\"\\s*$");
    private static final Pattern NEW = Pattern.compile("^\\s+new\\s+\"((?:[^\"\\\\]|\\\\.)*)\"\\s*$");
    private static final Pattern TOKEN =
            Pattern.compile("\\{(/?)([A-Za-z_]\\w*)(=[^}]*)?\\}|\\[([A-Za-z_]\\w*)\\]");
    private static final Set<String> MARKUP = Set.of("b", "i", "u", "s", "color", "font", "size", "alpha", "plain",
            "w", "p", "nw", "cps", "fast", "k", "rt", "rb", "a", "outlinecolor", "noalpha");

    private LocalizationLinter() {
    }

    /**
     * Prüft alle Dateien eines Arbeitsbereichs.
     *
     * @param files Text je Datei
     * @return Befunde in stabiler Reihenfolge
     */
    static List<Finding> lint(Map<String, String> files) {
        Map<String, String> sorted = new TreeMap<>(files);
        List<Entry> all = new ArrayList<>();
        List<Header> headers = new ArrayList<>();
        Map<String, String> codeOnly = new TreeMap<>();
        for (Map.Entry<String, String> f : sorted.entrySet()) {
            Parsed p = parse(f.getKey(), f.getValue());
            all.addAll(p.entries());
            headers.addAll(p.headers());
            codeOnly.put(f.getKey(), withoutTranslationBlocks(f.getValue()));
        }
        Set<String> universe = new TreeSet<>();
        Set<String> languages = new TreeSet<>();
        for (Entry e : all) {
            universe.add(e.key());
            languages.add(e.lang());
        }
        List<Finding> out = new ArrayList<>();
        for (String lang : languages) {
            Set<String> translated = new HashSet<>();
            for (Entry e : all) {
                if (e.lang().equals(lang) && !e.value().isEmpty()) {
                    translated.add(e.key());
                }
            }
            for (String key : universe) {
                if (!translated.contains(key) && !hasEntry(all, lang, key)) {
                    Header h = firstHeader(headers, lang);
                    out.add(new Finding(MISSING_KEY, h.file(), h.line(),
                            "Übersetzungsschlüssel fehlt in " + lang + ": \"" + key + "\""));
                }
            }
        }
        for (Entry e : all) {
            if (e.value().isEmpty()) {
                out.add(new Finding(MISSING_KEY, e.file(), e.line(),
                        "Übersetzung ist leer in " + e.lang() + ": \"" + e.key() + "\""));
                continue;
            }
            Set<String> original = placeholders(e.key());
            Set<String> translated = placeholders(e.value());
            for (String ph : original) {
                if (!translated.contains(ph)) {
                    out.add(new Finding(PLACEHOLDER, e.file(), e.line(),
                            "Platzhalter " + ph + " fehlt in der Übersetzung (" + e.lang() + ")"));
                }
            }
            for (String ph : translated) {
                if (!original.contains(ph)) {
                    out.add(new Finding(PLACEHOLDER, e.file(), e.line(),
                            "Platzhalter " + ph + " ist in der Übersetzung unbekannt (" + e.lang() + ")"));
                }
            }
            if (codeOnly.values().stream().noneMatch(code -> code.contains(e.key()))) {
                out.add(new Finding(UNUSED_KEY, e.file(), e.line(),
                        "Schlüssel wird im Code nicht verwendet: \"" + e.key() + "\""));
            }
        }
        return out;
    }

    /**
     * Liefert die Übersetzungsdiagnosen eines Dokuments; Befunde anderer Dateien bleiben außen vor.
     *
     * @param db  Analysedatenbank
     * @param uri Dokument-URI
     * @return Diagnosen (Spalte 1, Zeile 1-basiert) für das Dokument
     */
    static List<AnalysisDatabase.Diagnostic> diagnostics(AnalysisDatabase db, String uri) {
        String text = db.fileText(uri);
        if (text == null || !text.contains("translate ")) {
            return List.of();
        }
        Map<String, String> files = new TreeMap<>();
        for (String f : db.files()) {
            String t = db.fileText(f);
            if (t != null) {
                files.put(f, t);
            }
        }
        List<AnalysisDatabase.Diagnostic> out = new ArrayList<>();
        for (Finding f : lint(files)) {
            if (f.file().equals(uri)) {
                AnalysisDatabase.Severity severity = PLACEHOLDER.equals(f.code())
                        ? AnalysisDatabase.Severity.ERROR : AnalysisDatabase.Severity.WARNING;
                out.add(new AnalysisDatabase.Diagnostic(severity, f.code(), f.message(), f.line(), 1));
            }
        }
        return out;
    }

    /**
     * Liefert die Platzhalter eines Textes.
     *
     * @param text Text
     * @return {@code {name}}- und {@code [name]}-Platzhalter, ohne Markup-Tags
     */
    static Set<String> placeholders(String text) {
        Set<String> out = new TreeSet<>();
        Matcher m = TOKEN.matcher(text);
        while (m.find()) {
            if (m.group(4) != null) {
                out.add("[" + m.group(4) + "]");
            } else if (m.group(1).isEmpty() && m.group(3) == null && !MARKUP.contains(m.group(2))) {
                out.add("{" + m.group(2) + "}");
            }
        }
        return out;
    }

    private static Parsed parse(String file, String text) {
        List<Entry> entries = new ArrayList<>();
        List<Header> headers = new ArrayList<>();
        String lang = null;
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].replace("\r", "");
            Matcher h = HEADER.matcher(line);
            if (h.matches()) {
                lang = h.group(1).toLowerCase(Locale.ROOT);
                headers.add(new Header(lang, file, i + 1));
                continue;
            }
            if (lang == null || line.isBlank()) {
                continue;
            }
            if (!Character.isWhitespace(line.charAt(0))) {
                lang = null;
                continue;
            }
            Matcher o = OLD.matcher(line);
            if (o.matches()) {
                entries.add(new Entry(lang, o.group(1), "", file, i + 1));
                continue;
            }
            Matcher n = NEW.matcher(line);
            if (n.matches() && !entries.isEmpty()) {
                Entry last = entries.get(entries.size() - 1);
                if (last.lang().equals(lang)) {
                    entries.set(entries.size() - 1, new Entry(lang, last.key(), n.group(1), last.file(), last.line()));
                }
            }
        }
        return new Parsed(entries, headers);
    }

    private static String withoutTranslationBlocks(String text) {
        StringBuilder out = new StringBuilder();
        boolean inBlock = false;
        for (String line : text.split("\n", -1)) {
            if (HEADER.matcher(line.replace("\r", "")).matches()) {
                inBlock = true;
                continue;
            }
            if (inBlock && !line.isBlank() && !Character.isWhitespace(line.charAt(0))) {
                inBlock = false;
            }
            if (!inBlock) {
                out.append(line).append('\n');
            }
        }
        return out.toString();
    }

    private static boolean hasEntry(List<Entry> all, String lang, String key) {
        for (Entry e : all) {
            if (e.lang().equals(lang) && e.key().equals(key)) {
                return true;
            }
        }
        return false;
    }

    private static Header firstHeader(List<Header> headers, String lang) {
        for (Header h : headers) {
            if (h.lang().equals(lang)) {
                return h;
            }
        }
        throw new IllegalStateException("Kein Block für Sprache " + lang);
    }
}
