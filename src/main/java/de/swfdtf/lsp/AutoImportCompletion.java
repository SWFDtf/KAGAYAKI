package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Auto-Import-Vervollständigung ({@code #5272}): schlägt exportierte Symbole aus Modulen vor, die die Datei noch nicht
 * importiert. Die Auswahl fügt über {@code additionalTextEdits} genau eine Zeile {@code from <modul> import <name>} an
 * sortierter Stelle im Kopf der Datei ein. Vorschläge erscheinen erst ab einem Präfix, damit keine ganze Liste
 * entsteht. Labels sind nicht importierbar.
 */
final class AutoImportCompletion {

    private static final Set<String> IMPORTABLE = Set.of("function", "record", "enum", "define", "variable");
    private static final Pattern WORD = Pattern.compile("(\\w*)$");
    private static final Pattern MODULE_LINE = Pattern.compile("(?m)^module\\s+(\\S+)");
    private static final Pattern FROM_IMPORT = Pattern.compile("(?m)^\\s*from\\s+\\S+\\s+import\\s+(.+)$");
    private static final Pattern HEADER = Pattern.compile("^(module|import|from)\\b.*$");

    /** Einfügestelle im Dateikopf. */
    private record Place(int offset, boolean leadingNewline) {
    }

    private final AnalysisDatabase db;

    /**
     * Erzeugt die Auto-Import-Vervollständigung.
     *
     * @param db Analysedatenbank
     */
    AutoImportCompletion(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * Liefert Importvorschläge an einer Position.
     *
     * @param uri       Dokument-URI
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return CompletionItem-Array mit {@code additionalTextEdits}; leer ohne Präfix oder ohne Treffer
     */
    JsonArray items(String uri, int line, int character) {
        JsonArray out = new JsonArray();
        String text = db.fileText(uri);
        if (text == null) {
            return out;
        }
        int off = LspPositions.offset(text, line, character);
        int lineStart = text.lastIndexOf('\n', off - 1) + 1;
        Matcher w = WORD.matcher(text.substring(lineStart, off));
        String prefix = w.find() ? w.group(1) : "";
        if (prefix.isEmpty()) {
            return out;
        }
        String own = moduleOf(text);
        Set<String> imported = importedNames(text);
        Set<String> local = new HashSet<>();
        for (AnalysisDatabase.Symbol s : db.symbols(uri)) {
            local.add(s.name());
        }
        LspTextLines lines = new LspTextLines(text);
        for (Map.Entry<String, String> e : new TreeMap<>(db.moduleIndex()).entrySet()) {
            String module = e.getKey();
            String file = e.getValue();
            String fileText = db.fileText(file);
            if (file.equals(uri) || module.equals(own) || fileText == null) {
                continue;
            }
            String[] fileLines = fileText.split("\n", -1);
            for (AnalysisDatabase.Symbol s : db.symbols(file)) {
                if (IMPORTABLE.contains(s.kind()) && s.name().startsWith(prefix)
                        && !imported.contains(s.name()) && !local.contains(s.name())
                        && isExported(fileLines, s.line())) {
                    out.add(item(s, module, text, lines));
                }
            }
        }
        return out;
    }

    private static JsonObject item(AnalysisDatabase.Symbol s, String module, String text, LspTextLines lines) {
        String importText = "from " + module + " import " + s.name();
        Place place = place(text, importText);
        String newText = (place.leadingNewline() ? "\n" : "") + importText + "\n";
        JsonObject edit = new JsonObject();
        edit.add("range", lines.range(place.offset(), place.offset()));
        edit.addProperty("newText", newText);
        JsonArray extra = new JsonArray();
        extra.add(edit);

        JsonObject item = new JsonObject();
        item.addProperty("label", s.name());
        item.addProperty("kind", "function".equals(s.kind()) ? 3 : 6);
        item.addProperty("detail", importText);
        item.add("additionalTextEdits", extra);
        return item;
    }

    /**
     * Bestimmt die Einfügestelle: vor der ersten {@code from}-Zeile, die im Kopf lexikalisch nach der neuen Zeile
     * kommt, sonst hinter der letzten Kopfzeile, sonst am Dateianfang.
     */
    private static Place place(String text, String importText) {
        int pos = 0;
        int after = -1;
        int before = -1;
        while (pos < text.length()) {
            int nl = text.indexOf('\n', pos);
            int end = nl < 0 ? text.length() : nl;
            String content = text.substring(pos, end).replace("\r", "");
            if (!content.isBlank()) {
                if (!HEADER.matcher(content).matches()) {
                    break;
                }
                after = nl < 0 ? text.length() : nl + 1;
                if (before < 0 && content.startsWith("from ") && content.compareTo(importText) > 0) {
                    before = pos;
                }
            }
            if (nl < 0) {
                break;
            }
            pos = nl + 1;
        }
        if (before >= 0) {
            return new Place(before, false);
        }
        if (after >= 0) {
            return new Place(after, after == text.length() && !text.endsWith("\n"));
        }
        return new Place(0, false);
    }

    private static boolean isExported(String[] lines, int oneBasedLine) {
        if (oneBasedLine < 1 || oneBasedLine > lines.length) {
            return false;
        }
        String decl = lines[oneBasedLine - 1].strip();
        return decl.startsWith("export ") || decl.startsWith("pub ");
    }

    private static String moduleOf(String text) {
        Matcher m = MODULE_LINE.matcher(text);
        return m.find() ? m.group(1) : null;
    }

    private static Set<String> importedNames(String text) {
        Set<String> out = new HashSet<>();
        Matcher m = FROM_IMPORT.matcher(text);
        while (m.find()) {
            for (String name : m.group(1).split(",")) {
                out.add(name.strip());
            }
        }
        return out;
    }
}
