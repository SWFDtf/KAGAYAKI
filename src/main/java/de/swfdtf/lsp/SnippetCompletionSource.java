package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Snippet-Vorschläge mit Tab-Stopps für {@code menu}, {@code screen}, {@code label} und Charakterdefinitionen
 * ({@code #5271}). Die Snippets erscheinen nur im generischen Kontext, nicht nach {@code show}, {@code hide},
 * {@code jump} oder {@code call}, und nur wenn der Client Snippet-Syntax unterstützt ({@code snippetSupport}).
 * Ohne Unterstützung bleibt die Liste leer, damit keine Platzhalter-Syntax als Klartext erscheint.
 */
final class SnippetCompletionSource {

    /** LSP-Wert {@code InsertTextFormat.Snippet}. */
    static final int SNIPPET_FORMAT = 2;

    /** LSP-Wert {@code CompletionItemKind.Snippet}. */
    static final int KIND_SNIPPET = 15;

    private static final Pattern WORD = Pattern.compile("(\\w*)$");
    private static final Pattern NO_SNIPPET_CONTEXT = Pattern.compile("(?:^|\\s)(show|hide|jump|call)\\s+\\w*$");

    private record Snippet(String label, String detail, String body) {
    }

    private static final List<Snippet> SNIPPETS = List.of(
            new Snippet("menu", "Auswahlmenü mit zwei Optionen",
                    "menu \"${1:Frage}\":\n"
                            + "    \"${2:Option 1}\" -> ${3:erste_szene}\n"
                            + "    \"${4:Option 2}\" -> ${5:zweite_szene}\n$0"),
            new Snippet("screen", "Screen mit Textzeile",
                    "screen ${1:name}:\n    text \"${2:Inhalt}\"\n$0"),
            new Snippet("label", "Label mit Rücksprung",
                    "label ${1:name}:\n    \"${2:Erzähltext}\"\n    return\n$0"),
            new Snippet("character", "Charakterdefinition",
                    "define ${1:kuerzel} = Character(\"${2:Name}\")\n$0"));

    private SnippetCompletionSource() {
    }

    /**
     * Liefert die Snippet-Vorschläge an einer Position.
     *
     * @param text           Dokumenttext
     * @param line           0-basierte Zeile
     * @param character      UTF-16-Spalte
     * @param snippetSupport {@code true}, wenn der Client Snippet-Syntax versteht
     * @return CompletionItem-Array mit {@code insertTextFormat} 2; leer ohne Unterstützung oder in sperrigem Kontext
     */
    static JsonArray items(String text, int line, int character, boolean snippetSupport) {
        JsonArray out = new JsonArray();
        if (!snippetSupport) {
            return out;
        }
        int off = LspPositions.offset(text, line, character);
        int lineStart = text.lastIndexOf('\n', off - 1) + 1;
        String before = text.substring(lineStart, off);
        if (NO_SNIPPET_CONTEXT.matcher(before).find()) {
            return out;
        }
        Matcher m = WORD.matcher(before);
        String prefix = m.find() ? m.group(1) : "";
        for (Snippet s : SNIPPETS) {
            if (s.label().startsWith(prefix)) {
                JsonObject item = new JsonObject();
                item.addProperty("label", s.label());
                item.addProperty("kind", KIND_SNIPPET);
                item.addProperty("detail", s.detail());
                item.addProperty("insertText", s.body());
                item.addProperty("insertTextFormat", SNIPPET_FORMAT);
                out.add(item);
            }
        }
        return out;
    }
}
