package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Metazeilen über {@code label}- und {@code screen}-Deklarationen ({@code #1260}): Referenzzahl, Testaktion und
 * Wortzahl.
 */
public final class EditorCodeLens {

    /** Text der Testaktion. */
    public static final String TEST_ACTION = "Ab hier testen";

    /**
     * Eine Metazeile.
     *
     * @param line       Zeile der Deklaration ab {@code 0}
     * @param name       Name des Labels bzw. Screens
     * @param testable   {@code true} für Labels (Einstiegspunkt)
     * @param references Anzahl der Verweise
     * @param words      Wörter in Zeichenketten des Blocks
     */
    public record Lens(int line, String name, boolean testable, int references, int words) {

        /**
         * Liefert den Text vor der Testaktion.
         *
         * @return Verweiszähler
         */
        public String referenceText() {
            return references == 1 ? "1 Referenz" : references + " Referenzen";
        }

        /**
         * Liefert die ganze Metazeile.
         *
         * @return Anzeigetext
         */
        public String title() {
            String count = words == 1 ? "1 Wort" : words + " Wörter";
            return referenceText() + " | " + (testable ? TEST_ACTION + " | " : "") + count;
        }
    }

    private static final Pattern NAME = Pattern.compile("^(label|screen)\\s+(\\w+)");
    private static final Pattern STRING = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");

    private static final Pattern LABEL_REFERENCE = Pattern.compile("\\b(?:jump|call)\\s+|->\\s*");
    private static final Pattern SCREEN_REFERENCE = Pattern.compile("\\b(?:show|call)\\s+screen\\s+|\\buse\\s+");

    private EditorCodeLens() {
    }

    /**
     * Berechnet die Metazeilen eines Skripts.
     *
     * @param text  Quelltext der Datei
     * @param other weitere Projektquellen, deren Verweise mitzählen
     * @return Metazeilen in Zeilenreihenfolge
     */
    public static List<Lens> compute(String text, List<String> other) {
        List<Lens> lenses = new ArrayList<>();
        List<String> lines = text.lines().toList();
        for (ScriptOutline.Block block : ScriptOutline.of(text).blocks()) {
            Matcher m = NAME.matcher(block.name());
            if (!m.find()) {
                continue;
            }
            boolean label = block.kind().equals("label");
            Pattern reference = label ? LABEL_REFERENCE : SCREEN_REFERENCE;
            int references = count(reference, m.group(2), text);
            for (String source : other) {
                references += count(reference, m.group(2), source);
            }
            int words = 0;
            for (int i = block.line() + 1; i <= block.end(); i++) {
                Matcher s = STRING.matcher(ScriptOutline.stripComment(lines.get(i)));
                while (s.find()) {
                    String value = s.group(1).replaceAll("\\{[^}]*}", "").strip();
                    words += value.isEmpty() ? 0 : value.split("\\s+").length;
                }
            }
            lenses.add(new Lens(block.line(), m.group(2), label, references, words));
        }
        return lenses;
    }

    private static int count(Pattern prefix, String name, String source) {
        Pattern full = Pattern.compile("(?:" + prefix.pattern() + ")" + Pattern.quote(name) + "\\b");
        int n = 0;
        for (String line : source.lines().toList()) {
            Matcher m = full.matcher(ScriptOutline.stripComment(line));
            while (m.find()) {
                n++;
            }
        }
        return n;
    }
}
