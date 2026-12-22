package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import de.swfdtf.parser.MacroRegistry;
import de.swfdtf.parser.VJavaParseException;

import java.util.List;
import java.util.Optional;

/**
 * Hover über einem Makroaufruf mit allen Expansionsstufen ({@code #5323}). Die Stufen stammen aus derselben
 * {@link MacroRegistry}, die auch der Parser der Engine verwendet.
 */
final class MacroExpansionHover {

    /**
     * Ein Makroaufruf mit seinen Stufen.
     *
     * @param name   Makroname
     * @param stages Stufe 0 ist der Aufruf, die letzte das Ergebnis
     */
    record Call(String name, List<String> stages) {
    }

    private MacroExpansionHover() {
    }

    /**
     * Liefert den Makroaufruf einer Zeile.
     *
     * @param text Dokumenttext
     * @param line 0-basierte Zeile
     * @return Aufruf oder leer
     * @throws IllegalStateException bei zyklischen oder fehlerhaften Makros
     */
    static Optional<Call> callAt(String text, int line) {
        String[] lines = text.split("\n", -1);
        if (line < 0 || line >= lines.length) {
            return Optional.empty();
        }
        MacroRegistry registry = MacroRegistry.fromSource(text);
        String call = lines[line].strip();
        Optional<String> name = registry.calledMacro(call);
        if (name.isEmpty()) {
            return Optional.empty();
        }
        try {
            // Leerzeilen der Makrorümpfe sind nur für die Zeilenzählung des Parsers wichtig, nicht für die Anzeige.
            return Optional.of(new Call(name.get(), registry.expansionStages(call).stream()
                    .map(stage -> stage.replaceAll("\\n\\s*(?=\\n|$)", "")).toList()));
        } catch (IllegalArgumentException | VJavaParseException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    /**
     * Liefert den Hover, wenn der Cursor auf dem Namen eines Makroaufrufs steht.
     *
     * @param text      Dokumenttext
     * @param line      0-basierte Zeile
     * @param character UTF-16-Spalte
     * @return LSP-Hover oder {@code null}
     */
    static JsonObject hover(String text, int line, int character) {
        if (text == null || !text.contains("macro ")) {
            return null;
        }
        String[] lines = text.split("\n", -1);
        if (line < 0 || line >= lines.length) {
            return null;
        }
        StringBuilder md = new StringBuilder();
        try {
            Optional<Call> call = callAt(text, line);
            if (call.isEmpty()) {
                return null;
            }
            int start = lines[line].indexOf(call.get().name());
            if (character < start || character > start + call.get().name().length()) {
                return null;
            }
            md.append("**Makro** `").append(call.get().name()).append("`\n");
            List<String> stages = call.get().stages();
            for (int i = 0; i < stages.size(); i++) {
                md.append(i == 0 ? "\nAufruf" : "\nStufe " + i).append(":\n```vjava\n")
                        .append(stages.get(i).stripTrailing()).append("\n```\n");
            }
        } catch (IllegalStateException e) {
            md.append("**Makro nicht expandierbar:** ").append(e.getMessage());
        }
        JsonObject contents = new JsonObject();
        contents.addProperty("kind", "markdown");
        contents.addProperty("value", md.toString());
        JsonObject hover = new JsonObject();
        hover.add("contents", contents);
        return hover;
    }
}
