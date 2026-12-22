package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser für {@code ///}-Dokumentationskommentare ({@code #5301}): Markdown-Text, {@code @param}-Einträge,
 * {@code @returns} und Querverweise {@code [[label]]}.
 *
 * <p>Die Eingabe sind die Zeilen eines Kommentarblocks ohne das führende {@code ///}. Querverweise bleiben im Text
 * als {@code [[name]]} erhalten und werden erst beim Rendern über eine Auflösungsfunktion in Links umgesetzt.</p>
 */
public final class DocCommentParser {

    private static final Pattern REFERENCE = Pattern.compile("\\[\\[([A-Za-z_][A-Za-z0-9_]*)]]");

    private DocCommentParser() {
    }

    /**
     * Zerlegt die Zeilen eines Dokumentationskommentars.
     *
     * @param lines Zeilen ohne {@code ///}-Präfix in Dokumentreihenfolge
     * @return geparster Kommentar
     */
    public static DocComment parse(List<String> lines) {
        List<String> body = new ArrayList<>();
        Map<String, String> params = new LinkedHashMap<>();
        StringBuilder returns = null;
        String lastParam = null;
        for (String raw : lines) {
            String line = raw.strip();
            if (line.startsWith("@param")) {
                String rest = line.substring("@param".length()).strip();
                int space = rest.indexOf(' ');
                lastParam = space < 0 ? rest : rest.substring(0, space);
                params.put(lastParam, space < 0 ? "" : rest.substring(space + 1).strip());
                returns = null;
            } else if (line.startsWith("@returns") || line.startsWith("@return ")) {
                String rest = line.substring(line.startsWith("@returns") ? "@returns".length() : "@return".length());
                returns = new StringBuilder(rest.strip());
                lastParam = null;
            } else if (returns != null && !line.isEmpty()) {
                returns.append(' ').append(line);
            } else if (lastParam != null && !line.isEmpty()) {
                params.put(lastParam, (params.get(lastParam) + ' ' + line).strip());
            } else {
                body.add(line);
            }
        }
        List<String> references = new ArrayList<>();
        collectReferences(String.join("\n", body), references);
        params.values().forEach(v -> collectReferences(v, references));
        if (returns != null) {
            collectReferences(returns.toString(), references);
        }
        return new DocComment(body, params, returns == null ? null : returns.toString(), references);
    }

    private static void collectReferences(String text, List<String> out) {
        Matcher m = REFERENCE.matcher(text);
        while (m.find()) {
            if (!out.contains(m.group(1))) {
                out.add(m.group(1));
            }
        }
    }

    /**
     * Geparster Dokumentationskommentar.
     *
     * @param body       Fließtext-Zeilen (Markdown, Querverweise als {@code [[name]]})
     * @param params     {@code @param}-Einträge: Name zu Beschreibung, in Reihenfolge
     * @param returns    Text zu {@code @returns} oder {@code null}
     * @param references eindeutige Querverweise in Auftrittsreihenfolge
     */
    public record DocComment(List<String> body, Map<String, String> params, String returns, List<String> references) {

        /**
         * Rendert den Kommentar als Markdown. Querverweise werden zu Links, wenn {@code linkFor} eine Adresse liefert;
         * sonst bleibt der Name als Text stehen.
         *
         * @param linkFor liefert die Link-Adresse eines Querverweisnamens oder {@code null}
         * @return Markdown
         */
        public String toMarkdown(Function<String, String> linkFor) {
            StringBuilder md = new StringBuilder();
            md.append(String.join("\n", body.stream().map(l -> resolve(l, linkFor)).toList()));
            if (!params.isEmpty()) {
                md.append("\n\n**Parameter**\n");
                params.forEach((name, text) -> md.append("- `").append(name).append('`')
                        .append(text.isEmpty() ? "" : " — " + resolve(text, linkFor)).append('\n'));
            }
            if (returns != null) {
                md.append("\n\n**Rückgabe:** ").append(resolve(returns, linkFor)).append('\n');
            }
            return md.toString().strip();
        }

        private static String resolve(String text, Function<String, String> linkFor) {
            Matcher m = REFERENCE.matcher(text);
            StringBuilder out = new StringBuilder();
            while (m.find()) {
                String name = m.group(1);
                String target = linkFor.apply(name);
                String replacement = target == null ? name : "[" + name + "](" + target + ")";
                m.appendReplacement(out, Matcher.quoteReplacement(replacement));
            }
            m.appendTail(out);
            return out.toString();
        }
    }
}
