package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Editor-unabhängige Snippet-Bibliothek für {@code .vjava} ({@code #5376}). Eine einzige Definition wird als
 * VSCode-/Neovim-JSON im Format {@code *.code-snippets} (LuaSnip lädt dasselbe Format) und als IntelliJ-
 * Live-Template-XML erzeugt.
 *
 * <p>Die IntelliJ-Vorlagen verwenden den Kontext {@code VJAVA}; dieser Kontext muss das IntelliJ-Plugin
 * ({@code plugin/}) noch registrieren. Die Erzeugung ist damit vorhanden, das Erscheinen im Editor ist es nicht.</p>
 */
public final class SnippetPack {

    /** Platzhalter {@code ${n:Text}} oder {@code $n} im Snippet-Körper. */
    private static final Pattern TAB_STOP = Pattern.compile("\\$\\{(\\d+):([^}]*)}|\\$(\\d+)");

    /**
     * Ein Snippet.
     *
     * @param prefix      Auslöse-Präfix und Name des Snippets
     * @param description Kurzbeschreibung für den Editor
     * @param body        Körper im VSCode-Format mit Tab-Stopps {@code $1}, {@code ${2:Text}}, Endposition {@code $0}
     */
    public record Snippet(String prefix, String description, String body) {

        /**
         * Prüft, dass alle Felder gesetzt sind.
         *
         * @param prefix      Auslöse-Präfix
         * @param description Kurzbeschreibung
         * @param body        Körper
         */
        public Snippet {
            Objects.requireNonNull(prefix, "prefix");
            Objects.requireNonNull(description, "description");
            Objects.requireNonNull(body, "body");
        }
    }

    private static final List<Snippet> DEFAULTS = List.of(
            new Snippet("menu", "Auswahlmenü mit zwei Optionen",
                    "menu \"${1:Frage}\":\n    \"${2:Option 1}\" -> ${3:erste_szene}\n"
                            + "    \"${4:Option 2}\" -> ${5:zweite_szene}\n$0"),
            new Snippet("screen", "Screen mit Textzeile",
                    "screen ${1:name}:\n    text \"${2:Inhalt}\"\n$0"),
            new Snippet("label", "Label mit Rücksprung",
                    "label ${1:name}:\n    \"${2:Erzähltext}\"\n    return\n$0"),
            new Snippet("character", "Charakterdefinition",
                    "define ${1:kuerzel} = Character(\"${2:Name}\")\n$0"));

    private SnippetPack() {
    }

    /**
     * Liefert die mitgelieferten Snippets.
     *
     * @return unveränderliche Liste
     */
    public static List<Snippet> defaults() {
        return DEFAULTS;
    }

    /**
     * Erzeugt die Snippet-Datei im VSCode-Format. Neovim lädt dieselbe Datei über LuaSnip.
     *
     * @param snippets Snippets
     * @return JSON-Text mit einem Eintrag je Präfix
     */
    public static String toVsCodeJson(List<Snippet> snippets) {
        JsonObject root = new JsonObject();
        for (Snippet snippet : snippets) {
            JsonObject entry = new JsonObject();
            entry.addProperty("prefix", snippet.prefix());
            entry.addProperty("description", snippet.description());
            JsonArray lines = new JsonArray();
            for (String line : snippet.body().split("\n", -1)) {
                lines.add(line);
            }
            entry.add("body", lines);
            root.add(snippet.prefix(), entry);
        }
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(root) + "\n";
    }

    /**
     * Erzeugt eine IntelliJ-Live-Template-Gruppe. Tab-Stopps werden zu Template-Variablen {@code V<n>},
     * {@code $0} wird zu {@code $END$}.
     *
     * @param snippets Snippets
     * @return XML-Text mit {@code templateSet} und Kontext {@code VJAVA}
     */
    public static String toIntelliJXml(List<Snippet> snippets) {
        StringBuilder xml = new StringBuilder("<templateSet group=\"vJava\">\n");
        for (Snippet snippet : snippets) {
            Map<String, String> variables = new LinkedHashMap<>();
            String value = toIntelliJValue(snippet.body(), variables);
            xml.append("  <template name=\"").append(xmlEscape(snippet.prefix()))
                    .append("\" value=\"").append(xmlEscape(value))
                    .append("\" description=\"").append(xmlEscape(snippet.description()))
                    .append("\" toReformat=\"false\" toShortenFQNames=\"true\">\n");
            for (Map.Entry<String, String> variable : variables.entrySet()) {
                xml.append("    <variable name=\"").append(variable.getKey())
                        .append("\" expression=\"\" defaultValue=\"").append(xmlEscape(variable.getValue()))
                        .append("\" alwaysStopAt=\"true\" />\n");
            }
            xml.append("    <context><option name=\"VJAVA\" value=\"true\" /></context>\n");
            xml.append("  </template>\n");
        }
        return xml.append("</templateSet>\n").toString();
    }

    private static String toIntelliJValue(String body, Map<String, String> variables) {
        Matcher matcher = TAB_STOP.matcher(body);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String number = matcher.group(1) != null ? matcher.group(1) : matcher.group(3);
            if ("0".equals(number)) {
                matcher.appendReplacement(out, "\\$END\\$");
                continue;
            }
            String text = matcher.group(2) != null ? matcher.group(2) : "";
            String name = "V" + number;
            variables.putIfAbsent(name, text);
            matcher.appendReplacement(out, "\\$" + name + "\\$");
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static String xmlEscape(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("\n", "&#10;");
    }
}
