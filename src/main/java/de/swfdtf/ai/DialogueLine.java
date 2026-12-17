package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dialog-, Erzähler- oder Auswahlzeile eines {@code .vjava}-Skripts ({@code #6036}–{@code #6039}).
 *
 * @param line Zeilennummer ab 1
 * @param speaker Sprecher-Kennung oder leer (Erzähler/Auswahl)
 * @param text Text zwischen den Anführungszeichen (unverändert, mit Tags)
 * @param column Spalte des ersten Textzeichens in der Quellzeile (ab 0)
 */
public record DialogueLine(int line, String speaker, String text, int column) {

    private static final Pattern LINE = Pattern.compile(
            "^\\s*(?:([A-Za-z_]\\w*)(?:\\s+[a-z_]\\w*)*\\s+)?\"((?:[^\"\\\\]|\\\\.)*)\"\\s*(?::|with\\s+\\w+)?\\s*$");

    /** Anweisungen, deren Zeichenkette kein Dialog ist. */
    private static final Set<String> STATEMENTS = Set.of("include", "play", "queue", "stop", "voice", "scene", "show",
            "hide", "preload", "input", "jump", "call", "image", "return", "window", "nvl", "pause", "text", "add",
            "textbutton", "label", "screen", "use", "font", "achievement");

    /**
     * Liest alle Textzeilen eines Skripts.
     *
     * @param script Skripttext
     * @return Zeilen in Quellreihenfolge
     */
    public static List<DialogueLine> parse(String script) {
        List<DialogueLine> result = new ArrayList<>();
        String[] lines = script.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            Matcher m = LINE.matcher(lines[i].stripTrailing());
            if (m.matches() && (m.group(1) == null || !STATEMENTS.contains(m.group(1)))) {
                String speaker = m.group(1) == null ? "" : m.group(1);
                result.add(new DialogueLine(i + 1, speaker, m.group(2), m.start(2)));
            }
        }
        return result;
    }
}
