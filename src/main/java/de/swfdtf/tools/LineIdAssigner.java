package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Vergibt stabile, im Quelltext verankerte IDs für Dialogzeilen ({@code #5398}).
 *
 * <p>Eine Dialogzeile ist eine Codezeile mit einem Zeichenkettenliteral außerhalb von Kommentaren und
 * {@code @->{ … }<<}-Java-Blöcken. Die ID steht als eigene Kommentarzeile {@code # @id <ID>} unmittelbar darüber,
 * mit gleicher Einrückung. Da der {@link VJavaFormatter} Kommentarzeilen unverändert lässt und ein verschobener
 * Block die ID-Zeile mitführt, überleben IDs Formatierung und Verschieben. Die ID ist einmal vergeben und wird
 * nie neu erzeugt; {@link #assign(String)} ist idempotent.</p>
 *
 * <p>Ein Block umfasst die ID-Zeile, die Dialogzeile und deren Umbruchfortsetzungen (Zeilen mit größerer
 * Einrückung). Mehrere Dialogzeilen ohne Leerzeile dazwischen sind getrennte Blöcke, sobald jede eine eigene
 * ID-Zeile erhält.</p>
 */
public final class LineIdAssigner {

    /** Präfix der ID-Kommentarzeile. */
    public static final String ID_PREFIX = "# @id ";

    private static final String JAVA_OPEN = "@->{";
    private static final String JAVA_CLOSE = "}<<";
    private static final int ID_LENGTH = 8;

    private LineIdAssigner() {
    }

    /**
     * Fügt jeder Dialogzeile ohne unmittelbar darüber stehende ID-Zeile eine neue ID-Zeile hinzu.
     *
     * @param source Quelltext
     * @return Quelltext mit ergänzten ID-Zeilen; Zeilenumbrüche als {@code \n}
     */
    public static String assign(String source) {
        Objects.requireNonNull(source, "source");
        List<String> lines = List.of(source.split("\r\n|\n|\r", -1));
        Set<String> used = new HashSet<>();
        for (String line : lines) {
            if (line.strip().startsWith(ID_PREFIX)) {
                used.add(line.strip().substring(ID_PREFIX.length()).strip());
            }
        }
        List<String> out = new ArrayList<>(lines.size() + 16);
        boolean inJava = false;
        for (String raw : lines) {
            if (inJava) {
                inJava = raw.indexOf(JAVA_CLOSE) < 0;
            } else if (raw.contains(JAVA_OPEN)) {
                inJava = raw.indexOf(JAVA_CLOSE, raw.indexOf(JAVA_OPEN) + JAVA_OPEN.length()) < 0;
            } else if (isDialogueLine(raw) && !precededById(out)) {
                String id = newId(used);
                used.add(id);
                out.add(leadingSpaces(raw) + ID_PREFIX + id);
            }
            out.add(raw);
        }
        return String.join("\n", out);
    }

    /**
     * Liefert je ID den normalisierten Inhalt ihres Blocks (alle Leerraumzeichen entfernt), damit Umbrüche und
     * Einrückungen den Vergleich nicht verfälschen.
     *
     * @param source Quelltext
     * @return Abbildung ID → normalisierter Blockinhalt in Quelltextreihenfolge
     */
    public static Map<String, String> idToContent(String source) {
        Objects.requireNonNull(source, "source");
        String[] lines = source.split("\r\n|\n|\r", -1);
        Map<String, String> result = new HashMap<>();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (!line.strip().startsWith(ID_PREFIX)) {
                continue;
            }
            String id = line.strip().substring(ID_PREFIX.length()).strip();
            int blockIndent = leadingSpaces(line).length();
            StringBuilder content = new StringBuilder();
            int j = i + 1;
            while (j < lines.length && !lines[j].isBlank() && !lines[j].strip().startsWith(ID_PREFIX)
                    && (j == i + 1 || leadingSpaces(lines[j]).length() > blockIndent)) {
                content.append(lines[j].replaceAll("\\s+", ""));
                j++;
            }
            result.put(id, content.toString());
        }
        return result;
    }

    private static boolean isDialogueLine(String raw) {
        String body = raw.strip();
        if (body.isEmpty() || body.startsWith("#") || body.startsWith("//")) {
            return false;
        }
        return raw.indexOf('"') >= 0;
    }

    private static boolean precededById(List<String> out) {
        return !out.isEmpty() && out.get(out.size() - 1).strip().startsWith(ID_PREFIX);
    }

    private static String newId(Set<String> used) {
        while (true) {
            String id = UUID.randomUUID().toString().replace("-", "").substring(0, ID_LENGTH);
            if (!used.contains(id)) {
                return id;
            }
        }
    }

    private static String leadingSpaces(String s) {
        int i = 0;
        while (i < s.length() && (s.charAt(i) == ' ' || s.charAt(i) == '\t')) {
            i++;
        }
        return s.substring(0, i);
    }
}
