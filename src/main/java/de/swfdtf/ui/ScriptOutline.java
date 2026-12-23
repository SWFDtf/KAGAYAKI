package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Einrückungsbasierte Blockstruktur eines vJava-Skripts ({@code #1255}, {@code #1256}).
 *
 * <p>Die Analyse arbeitet auch auf unvollständigem Text, wie er beim Tippen entsteht. Ein Block beginnt mit einer
 * Zeile, die auf {@code :} endet, und reicht bis vor die nächste nicht leere Zeile mit gleicher oder kleinerer
 * Einrückung.</p>
 */
public final class ScriptOutline {

    /**
     * Ein Block.
     *
     * @param kind   Schlüsselwort ({@code label}, {@code if}, {@code menu}, {@code choice} …)
     * @param name   Kopfzeile ohne Einrückung und Doppelpunkt
     * @param line   Zeile der Kopfzeile, ab {@code 0}
     * @param end    letzte Zeile des Blocks
     * @param indent Einrückung der Kopfzeile in Zeichen
     */
    public record Block(String kind, String name, int line, int end, int indent) {
    }

    private static final Set<String> KEYWORDS = Set.of("label", "screen", "menu", "if", "elif", "else", "while", "for",
            "match", "case", "parallel", "transform", "init", "block", "translate", "vbox", "hbox", "frame");

    private final List<String> lines;
    private final List<Block> blocks = new ArrayList<>();

    private ScriptOutline(String source) {
        this.lines = source.lines().toList();
        for (int i = 0; i < lines.size(); i++) {
            String header = stripComment(lines.get(i)).strip();
            if (!header.endsWith(":")) {
                continue;
            }
            String name = header.substring(0, header.length() - 1).strip();
            String kind = name.startsWith("\"") ? "choice" : name.split("[\\s(]", 2)[0];
            if (!kind.equals("choice") && !KEYWORDS.contains(kind)) {
                continue;
            }
            int indent = indentOf(lines.get(i));
            int end = i;
            for (int j = i + 1; j < lines.size(); j++) {
                if (stripComment(lines.get(j)).isBlank()) {
                    continue;
                }
                if (indentOf(lines.get(j)) <= indent) {
                    break;
                }
                end = j;
            }
            blocks.add(new Block(kind, name, i, end, indent));
        }
    }

    /**
     * Analysiert ein Skript.
     *
     * @param source Quelltext
     * @return Blockstruktur
     */
    public static ScriptOutline of(String source) {
        return new ScriptOutline(source);
    }

    /**
     * Liefert alle Blöcke in Zeilenreihenfolge.
     *
     * @return Blöcke
     */
    public List<Block> blocks() {
        return List.copyOf(blocks);
    }

    /**
     * Liefert alle Blöcke einer Art, etwa alle Labels.
     *
     * @param kind Schlüsselwort
     * @return Blöcke in Zeilenreihenfolge
     */
    public List<Block> blocksOfKind(String kind) {
        return blocks.stream().filter(b -> b.kind().equals(kind)).toList();
    }

    /**
     * Liefert die Blöcke, die eine Zeile umschließen (einschließlich der Kopfzeile selbst), von außen nach innen.
     *
     * @param line Zeile ab {@code 0}
     * @return Pfad
     */
    public List<Block> path(int line) {
        return blocks.stream().filter(b -> b.line() <= line && line <= b.end()).toList();
    }

    /**
     * Liefert eine Zeile ohne Einrückung.
     *
     * @param line Zeile ab {@code 0}
     * @return Anweisung oder leerer Text
     */
    public String statement(int line) {
        return line >= 0 && line < lines.size() ? lines.get(line).strip() : "";
    }

    static int indentOf(String line) {
        int i = 0;
        while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) {
            i++;
        }
        return i;
    }

    static String stripComment(String line) {
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\\') {
                i++;
            } else if (c == '"') {
                quoted = !quoted;
            } else if (!quoted && (c == '#' || c == '/' && line.startsWith("//", i))) {
                return line.substring(0, i);
            }
        }
        return line;
    }
}
