package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Codemod für alte Mehrzahl-Behelfe ({@code #2730}): {@code [n] Münze(n)} und {@code [n] Kind/Kinder} werden zu
 * ICU-{@code plural}. Ohne {@code --write} nur Vorschläge; zu jedem gehören die erwarteten Ausgaben für 1 und 2.
 */
public final class IcuMigrationCli {

    // [var] Wort(endung) oder [var] Einzahl/Mehrzahl
    private static final Pattern LEGACY = Pattern.compile(
            "(?<!\\[)\\[([A-Za-z_]\\w*)] (\\p{L}+)(?:\\((\\p{Ll}{1,3})\\)|/(\\p{L}+))");

    /**
     * Ein Vorschlag mit Testfall.
     *
     * @param file Datei
     * @param line Zeile ab 1
     * @param before alter Text
     * @param after ICU-Ausdruck
     * @param variable Zählvariable
     * @param one erwartete Ausgabe für 1
     * @param other erwartete Ausgabe für 2
     */
    public record Change(Path file, int line, String before, String after, String variable, String one,
                         String other) {
    }

    private IcuMigrationCli() {
    }

    /**
     * Wandelt eine Zeile um und sammelt die Vorschläge.
     *
     * @param text Quellzeile
     * @param file Datei für den Bericht
     * @param line Zeilennummer
     * @param changes nimmt die Vorschläge auf
     * @return umgewandelte Zeile
     */
    public static String convert(String text, Path file, int line, List<Change> changes) {
        Matcher m = LEGACY.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String variable = m.group(1);
            String one = m.group(2);
            String other = m.group(3) != null ? one + m.group(3) : m.group(4);
            String after = "{" + variable + ", plural, one {# " + one + "} other {# " + other + "}}";
            changes.add(new Change(file, line, m.group(), after, variable, "1 " + one, "2 " + other));
            m.appendReplacement(out, Matcher.quoteReplacement(after));
        }
        return m.appendTail(out).toString();
    }

    /**
     * Durchsucht alle {@code .vjava}-Dateien.
     *
     * @param root Projektordner
     * @param write Dateien ändern
     * @return Vorschläge
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static List<Change> migrate(Path root, boolean write) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(p -> p.toString().endsWith(".vjava")).sorted().toList();
        }
        List<Change> changes = new ArrayList<>();
        for (Path file : files) {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            String[] lines = source.split("\n", -1);
            int before = changes.size();
            for (int i = 0; i < lines.length; i++) {
                if (lines[i].indexOf('"') >= 0) {
                    lines[i] = convert(lines[i], file, i + 1, changes);
                }
            }
            if (write && changes.size() > before) {
                Files.writeString(file, String.join("\n", lines), StandardCharsets.UTF_8);
            }
        }
        return changes;
    }

    /**
     * Aufruf: {@code IcuMigrationCli <projekt> [--write]}.
     *
     * @param args Argumente
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            System.out.println("Aufruf: IcuMigrationCli <projekt> [--write]");
            return;
        }
        for (Change c : migrate(Path.of(args[0]), args.length > 1 && "--write".equals(args[1]))) {
            System.out.println(c.file() + ":" + c.line() + "  " + c.before() + "  ->  " + c.after()
                    + "  (1: " + c.one() + ", 2: " + c.other() + ")");
        }
    }
}
