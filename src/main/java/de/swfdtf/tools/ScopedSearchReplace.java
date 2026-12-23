package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Projektweites Suchen-und-Ersetzen mit AST-Scope-Filter und abwählbarem Vorschau-Baum ({@code #1307}).
 *
 * <p>Im Modus {@link Mode#DIALOGUE_ONLY} werden ausschließlich die Texte von Dialogzeilen und Menüoptionen
 * verändert; Interpolationen ({@code [name]}) und Text-Tags ({@code {b}}) bleiben unberührt.</p>
 */
public final class ScopedSearchReplace {

    /** Suchbereich. */
    public enum Mode {
        /** Nur angezeigter Dialogtext. */
        DIALOGUE_ONLY,
        /** Nur Code außerhalb von Zeichenketten und Kommentaren. */
        CODE_ONLY,
        /** Nur Kommentare. */
        COMMENTS,
        /** Alles innerhalb eines bestimmten Labels. */
        LABEL
    }

    /**
     * Ein Treffer im Vorschau-Baum.
     *
     * @param file   Skriptdatei
     * @param line   1-basierte Zeile
     * @param offset Zeichenposition in der Datei
     * @param before Zeile vorher
     * @param after  Zeile nach Ersetzen nur dieses Treffers
     */
    public record Hit(Path file, int line, int offset, String before, String after) {
    }

    /**
     * Vorschau mit abwählbaren Treffern.
     *
     * @param query       Suchtext
     * @param replacement Ersatztext
     * @param tree        Treffer je Datei
     * @param excluded    abgewählte Treffer
     */
    public record Preview(String query, String replacement, Map<Path, List<Hit>> tree, Set<Hit> excluded) {

        /**
         * Wählt einen Treffer ab oder wieder an.
         *
         * @param hit      Treffer
         * @param selected {@code true} = ersetzen
         */
        public void setSelected(Hit hit, boolean selected) {
            if (selected) {
                excluded.remove(hit);
            } else {
                excluded.add(hit);
            }
        }

        /**
         * Rendert den Baum als Text.
         *
         * @return Datei-Knoten mit eingerückten Diff-Zeilen
         */
        public String render() {
            StringBuilder out = new StringBuilder();
            tree.forEach((file, hits) -> {
                out.append(file).append(" (").append(hits.size()).append(")\n");
                for (Hit hit : hits) {
                    out.append(excluded.contains(hit) ? "  [ ] " : "  [x] ").append(hit.line())
                            .append(": - ").append(hit.before()).append(" | + ").append(hit.after()).append('\n');
                }
            });
            return out.toString();
        }
    }

    /** Erzeugt den Dienst. */
    public ScopedSearchReplace() {
    }

    /**
     * Sammelt alle Treffer unterhalb von {@code root} ohne etwas zu ändern.
     *
     * @param root        Projektwurzel
     * @param query       nicht leerer Suchtext
     * @param replacement Ersatztext
     * @param mode        Suchbereich
     * @param label       Labelname, nur für {@link Mode#LABEL}
     * @return Vorschau
     * @throws IOException bei Lesefehlern
     */
    public Preview preview(Path root, String query, String replacement, Mode mode, String label) throws IOException {
        Objects.requireNonNull(replacement, "replacement");
        if (query == null || query.isEmpty()) {
            throw new IllegalArgumentException("query must not be empty");
        }
        Map<Path, List<Hit>> tree = new LinkedHashMap<>();
        List<Path> scripts;
        try (Stream<Path> walk = Files.walk(root)) {
            scripts = walk.filter(p -> p.toString().endsWith(".vjava") && Files.isRegularFile(p)).sorted().toList();
        }
        for (Path file : scripts) {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            Predicate<Integer> scope = scope(file, source, mode, label);
            List<Hit> hits = new ArrayList<>();
            for (int at = source.indexOf(query); at >= 0; at = source.indexOf(query, at + query.length())) {
                boolean inside = true;
                for (int i = at; inside && i < at + query.length(); i++) {
                    inside = scope.test(i);
                }
                if (inside) {
                    hits.add(hit(file, source, at, query, replacement));
                }
            }
            if (!hits.isEmpty()) {
                tree.put(file, List.copyOf(hits));
            }
        }
        return new Preview(query, replacement, tree, new HashSet<>());
    }

    /**
     * Schreibt alle angewählten Treffer.
     *
     * @param preview Vorschau aus {@link #preview}
     * @return Anzahl der Ersetzungen
     * @throws IOException bei Lese-/Schreibfehlern oder wenn sich eine Datei seit der Vorschau geändert hat
     */
    public int apply(Preview preview) throws IOException {
        int count = 0;
        for (Map.Entry<Path, List<Hit>> entry : preview.tree().entrySet()) {
            StringBuilder source = new StringBuilder(Files.readString(entry.getKey(), StandardCharsets.UTF_8));
            List<Hit> hits = entry.getValue();
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit hit = hits.get(i);
                if (preview.excluded().contains(hit)) {
                    continue;
                }
                if (!source.substring(Math.min(hit.offset(), source.length())).startsWith(preview.query())) {
                    throw new IOException("Datei seit der Vorschau geändert: " + entry.getKey());
                }
                source.replace(hit.offset(), hit.offset() + preview.query().length(), preview.replacement());
                count++;
            }
            Files.writeString(entry.getKey(), source, StandardCharsets.UTF_8);
        }
        return count;
    }

    private static Hit hit(Path file, String source, int at, String query, String replacement) {
        int start = source.lastIndexOf('\n', at) + 1;
        int end = source.indexOf('\n', at);
        end = end < 0 ? source.length() : end;
        String before = source.substring(start, end);
        String after = before.substring(0, at - start) + replacement
                + before.substring(Math.min(before.length(), at - start + query.length()));
        int line = (int) source.substring(0, at).chars().filter(c -> c == '\n').count() + 1;
        return new Hit(file, line, at, before, after);
    }

    private static Predicate<Integer> scope(Path file, String source, Mode mode, String label) {
        VJavaSourceRegions.Region[] regions = VJavaSourceRegions.classify(source);
        return switch (mode) {
            case CODE_ONLY -> i -> regions[i] == VJavaSourceRegions.Region.CODE
                    || regions[i] == VJavaSourceRegions.Region.JAVA_CODE;
            case COMMENTS -> i -> regions[i] == VJavaSourceRegions.Region.COMMENT
                    || regions[i] == VJavaSourceRegions.Region.JAVA_COMMENT;
            case DIALOGUE_ONLY -> {
                boolean[] dialogue = dialogueMask(file, source, regions);
                yield i -> dialogue[i];
            }
            case LABEL -> {
                boolean[] inLabel = labelMask(source, Objects.requireNonNull(label, "label"));
                yield i -> inLabel[i];
            }
        };
    }

    private static boolean[] dialogueMask(Path file, String source, VJavaSourceRegions.Region[] regions) {
        Set<Integer> lines = new HashSet<>();
        for (VJavaAst.LabelNode node : VJavaParser.parse(file, source).labels()) {
            SayStatements.walk(node.statements(), statement -> {
                if (statement instanceof VJavaAst.SayStatement say) {
                    lines.add(say.lineNumber());
                } else if (statement instanceof VJavaAst.MenuStatement menu) {
                    menu.choices().forEach(choice -> lines.add(choice.lineNumber()));
                    if (menu.caption() != null) {
                        lines.add(menu.lineNumber() + 1);
                    }
                }
            });
        }
        boolean[] mask = new boolean[source.length()];
        int line = 1;
        int i = 0;
        while (i < source.length()) {
            if (source.charAt(i) == '\n') {
                line++;
                i++;
            } else if (lines.contains(line) && regions[i] == VJavaSourceRegions.Region.STRING) {
                // Nur die erste Zeichenkette der Zeile ist der angezeigte Text.
                char quote = source.charAt(i);
                int depth = 0;
                int end = i + 1;
                while (end < source.length() && regions[end] == VJavaSourceRegions.Region.STRING
                        && source.charAt(end) != quote) {
                    char c = source.charAt(end);
                    depth += c == '[' || c == '{' ? 1 : 0;
                    mask[end] = depth == 0;
                    depth -= (c == ']' || c == '}') && depth > 0 ? 1 : 0;
                    end++;
                }
                int newline = source.indexOf('\n', end);
                i = newline < 0 ? source.length() : newline;
            } else {
                i++;
            }
        }
        return mask;
    }

    private static boolean[] labelMask(String source, String label) {
        boolean[] mask = new boolean[source.length()];
        int labelIndent = -1;
        int offset = 0;
        for (String line : source.split("\n", -1)) {
            String text = line.stripLeading();
            int indent = line.length() - text.length();
            if (labelIndent >= 0 && !text.isBlank() && !text.startsWith("#") && indent <= labelIndent) {
                labelIndent = -1;
            }
            if (text.startsWith("label ") && text.substring(6).split("[\\s:(]", 2)[0].equals(label)) {
                labelIndent = indent;
            }
            if (labelIndent >= 0) {
                for (int i = offset; i < offset + line.length(); i++) {
                    mask[i] = true;
                }
            }
            offset += line.length() + 1;
        }
        return mask;
    }
}
