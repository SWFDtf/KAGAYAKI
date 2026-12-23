package de.swfdtf.tools;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Fountain-Drehbuch-Import ({@code #5375}): Szenenüberschriften werden Labels, Dialoge Sprecherzeilen mit
 * {@code define … = Character(…)}, Handlungstext wird Erzählzeile; die Szenen sind in Reihenfolge verkettet.
 *
 * <p>Titelseite, Notizen, Kommentare, Abschnitte, Synopsen und Übergänge werden nicht gesprochen.</p>
 */
public final class FountainImporter {

    private static final Pattern HEADING = Pattern.compile(
            "(?i)^(INT\\.?/EXT|EXT\\.?/INT|I/E|INT|EXT|EST)[. ].*");
    private static final Pattern EXTENSION = Pattern.compile("\\s*\\([^)]*\\)\\s*");
    private static final Pattern TITLE_KEY = Pattern.compile(
            "(?i)^(title|credit|author|authors|source|draft date|contact|copyright|notes|revision)\\s*:.*");

    /**
     * Importergebnis.
     *
     * @param vjava      erzeugtes Skript
     * @param scenes     Szenenüberschrift (Original) je Labelname, in Reihenfolge
     * @param characters Bezeichner auf Charaktername
     * @param dialogues  Zahl der Sprecherzeilen
     */
    public record Result(String vjava, Map<String, String> scenes, Map<String, String> characters, int dialogues) {
        /** Kopiert die Sammlungen. */
        public Result {
            scenes = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(scenes));
            characters = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(characters));
        }

        /**
         * Schreibt ein lauffähiges Projekt.
         *
         * @param target Projektverzeichnis
         * @param title  Titel
         */
        public void writeTo(Path target, String title) {
            ImportSupport.writeProject(target, title, Map.of("main.vjava", vjava));
        }
    }

    private FountainImporter() {
    }

    /**
     * Importiert ein Fountain-Drehbuch.
     *
     * @param source Dateiinhalt
     * @return Ergebnis
     */
    public static Result importScript(String source) {
        String text = Objects.requireNonNull(source, "source").replace("\r\n", "\n").replace("\uFEFF", "")
                .replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?s)\\[\\[.*?]]", "");
        String[] lines = text.split("\n", -1);
        int i = 0;
        if (lines.length > 0 && TITLE_KEY.matcher(lines[0]).matches()) {
            while (i < lines.length && !lines[i].isEmpty()) {
                i++;
            }
        }
        Set<String> used = new HashSet<>(Set.of("start"));
        Set<String> speakerIds = new HashSet<>(Set.of("start"));
        Map<String, String> scenes = new LinkedHashMap<>();
        Map<String, String> ids = new LinkedHashMap<>();
        List<String> labels = new ArrayList<>(List.of("start"));
        List<StringBuilder> bodies = new ArrayList<>(List.of(new StringBuilder()));
        int dialogues = 0;
        boolean blankBefore = true;
        for (; i < lines.length; i++) {
            String line = lines[i].strip();
            StringBuilder body = bodies.get(bodies.size() - 1);
            if (line.isEmpty()) {
                blankBefore = true;
                continue;
            }
            boolean nextBlank = i + 1 >= lines.length || lines[i + 1].isBlank();
            boolean forcedHeading = line.startsWith(".") && !line.startsWith("..");
            if (forcedHeading || blankBefore && HEADING.matcher(line).matches()) {
                String heading = (forcedHeading ? line.substring(1) : line).replaceAll("\\s*#[^#]*#$", "").strip();
                String label = ImportSupport.identifier(heading.toLowerCase(java.util.Locale.ROOT), used);
                scenes.put(label, heading);
                labels.add(label);
                bodies.add(new StringBuilder("    // " + heading + "\n"));
            } else if (blankBefore && !nextBlank && isCue(line)) {
                String name = EXTENSION.matcher(line.replaceFirst("^@", "").replaceFirst("\\s*\\^$", ""))
                        .replaceAll("").strip();
                String id = ids.computeIfAbsent(name,
                        key -> ImportSupport.identifier(key.toLowerCase(java.util.Locale.ROOT), speakerIds));
                StringBuilder speech = new StringBuilder();
                while (i + 1 < lines.length && (!lines[i + 1].isBlank() || "  ".equals(lines[i + 1]))) {
                    String part = lines[++i].strip();
                    if (part.startsWith("(") && part.endsWith(")")) {
                        dialogues += say(body, id, speech);
                        body.append("    // ").append(part).append('\n');
                    } else {
                        speech.append(speech.isEmpty() ? "" : " ").append(part.replaceFirst("^~", ""));
                    }
                }
                dialogues += say(body, id, speech);
            } else if (line.startsWith("#") || line.startsWith("=") || line.startsWith(">") && !line.endsWith("<")
                    || blankBefore && nextBlank && line.equals(line.toUpperCase(java.util.Locale.ROOT))
                    && line.endsWith("TO:")) {
                body.append("    // ").append(line).append('\n');
            } else {
                String action = line.replaceFirst("^[!~]", "").replaceAll("^>\\s*|\\s*<$", "");
                body.append("    ").append(ImportSupport.quote(plain(action))).append('\n');
            }
            blankBefore = false;
        }
        StringBuilder out = new StringBuilder("// Importiert aus Fountain (FountainImporter)\n");
        Map<String, String> characters = new LinkedHashMap<>();
        ids.forEach((name, id) -> {
            characters.put(id, name);
            out.append("define ").append(id).append(" = Character(").append(ImportSupport.quote(name)).append(")\n");
        });
        for (int n = 0; n < labels.size(); n++) {
            out.append("\nlabel ").append(labels.get(n)).append(":\n").append(bodies.get(n))
                    .append(n + 1 < labels.size() ? "    jump " + labels.get(n + 1) : "    return").append('\n');
        }
        return new Result(out.toString(), scenes, characters, dialogues);
    }

    private static boolean isCue(String line) {
        if (line.startsWith("@")) {
            return true;
        }
        String name = EXTENSION.matcher(line.replaceFirst("\\s*\\^$", "")).replaceAll("");
        return name.codePoints().anyMatch(Character::isLetter)
                && name.equals(name.toUpperCase(java.util.Locale.ROOT)) && !line.startsWith(">")
                && !line.startsWith("!") && !line.endsWith("TO:");
    }

    private static String plain(String text) {
        return ImportSupport.literal(text.replaceAll("(?<!\\\\)(\\*{1,3}|_)", "").replace("\\*", "*"));
    }

    private static int say(StringBuilder body, String id, StringBuilder speech) {
        if (speech.isEmpty()) {
            return 0;
        }
        body.append("    ").append(id).append(' ').append(ImportSupport.quote(plain(speech.toString())))
                .append('\n');
        speech.setLength(0);
        return 1;
    }
}
