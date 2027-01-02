package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Macht Fachbegriffe in einer Dialogzeile zu Codex-Links ({@code #2754}), nur beim ersten Vorkommen je Zeile.
 * Vorhandene Tags und Links bleiben unverändert.
 */
public final class InlineGlossaryLink {

    // Fertige Links samt Inhalt sowie einzelne Tags werden übersprungen.
    private static final Pattern PROTECTED = Pattern.compile("\\{a=[^{}]*\\}.*?\\{/a\\}|\\{[^{}]*\\}");

    private InlineGlossaryLink() {
    }

    /**
     * Ein Begriff in der aktiven Sprache.
     *
     * @param text    Wort, wie es im Dialog steht
     * @param entryId Codex-Eintrag dieser Sprache
     */
    public record Term(String text, String entryId) {
    }

    /**
     * Verlinkt die Begriffe.
     *
     * @param line  Dialogzeile mit Tags
     * @param terms Begriffe; längere gewinnen
     * @return Zeile mit {@code {a=codex:id}{u}Begriff{/u}{/a}}
     */
    public static String apply(String line, List<Term> terms) {
        String result = line;
        List<Term> ordered = new ArrayList<>(terms);
        ordered.sort(Comparator.comparingInt((Term t) -> t.text().length()).reversed());
        for (Term term : ordered) {
            int at = term.text().isBlank() ? -1 : find(result, term.text());
            if (at >= 0) {
                int end = at + term.text().length();
                result = result.substring(0, at) + "{a=codex:" + term.entryId() + "}{u}" + result.substring(at, end)
                        + "{/u}{/a}" + result.substring(end);
            }
        }
        return result;
    }

    private static int find(String line, String word) {
        Matcher guard = PROTECTED.matcher(line);
        int from = 0;
        while (true) {
            boolean more = guard.find();
            int stop = more ? guard.start() : line.length();
            for (int at = line.indexOf(word, from); at >= 0 && at + word.length() <= stop;
                    at = line.indexOf(word, at + 1)) {
                if (boundary(line, at - 1, word.codePointAt(0))
                        && boundary(line, at + word.length(), word.codePointBefore(word.length()))) {
                    return at;
                }
            }
            if (!more) {
                return -1;
            }
            from = guard.end();
        }
    }

    // Schriften ohne Wortzwischenräume (Han, Kana, Thai) haben keine Wortgrenze zu prüfen.
    private static boolean boundary(String line, int index, int edge) {
        if (index < 0 || index >= line.length() || !Character.isLetterOrDigit(line.charAt(index))) {
            return true;
        }
        Character.UnicodeScript script = Character.UnicodeScript.of(edge);
        return script == Character.UnicodeScript.HAN || script == Character.UnicodeScript.HIRAGANA
                || script == Character.UnicodeScript.KATAKANA || script == Character.UnicodeScript.THAI;
    }
}
