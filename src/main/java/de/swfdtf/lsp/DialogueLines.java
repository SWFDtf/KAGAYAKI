package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Paketintern: findet Dialog- und Erzähltexte eines Skripts. Markup {@code {…}}, Interpolationen {@code [ausdruck]},
 * {@code $name} und Escapes sind durch Leerzeichen ersetzt, sodass Spalten erhalten bleiben.
 */
final class DialogueLines {

    /**
     * Eine Textzeile.
     *
     * @param speaker   Sprecher-Bezeichner, leer bei Erzähltext
     * @param language  Sprache eines {@code translate}-Blocks, sonst leer
     * @param text      bereinigter Text ohne Anführungszeichen
     * @param line      0-basierte Zeile
     * @param column    0-basierte Spalte des ersten Textzeichens
     * @param paragraph Absatznummer: aufeinanderfolgende Textzeilen teilen sie
     */
    record Line(String speaker, String language, String text, int line, int column, int paragraph) {
    }

    /**
     * Ein Wort mit Position.
     *
     * @param text   Wort
     * @param line   0-basierte Zeile
     * @param column 0-basierte Spalte
     */
    record Word(String text, int line, int column) {
    }

    /** Muster eines Wortes. */
    static final Pattern WORD = Pattern.compile("\\p{L}[\\p{L}\\p{M}]*(?:['’\\-]\\p{L}[\\p{L}\\p{M}]*)*");

    private static final Set<String> IMPLICIT_SPEAKERS = Set.of("narrator", "nvl", "extend", "centered");

    private DialogueLines() {
    }

    /**
     * Liefert die Wörter einer Textzeile.
     *
     * @param line Textzeile
     * @return Wörter in Textreihenfolge
     */
    static List<Word> words(Line line) {
        List<Word> out = new ArrayList<>();
        Matcher m = WORD.matcher(line.text());
        while (m.find()) {
            out.add(new Word(m.group(), line.line(), line.column() + m.start()));
        }
        return out;
    }

    /**
     * Extrahiert alle Textzeilen einer Datei.
     *
     * @param idx        Datei-Index
     * @param characters im Projekt deklarierte Charaktere
     * @return Textzeilen in Dokumentreihenfolge
     */
    static List<Line> extract(FileTokenIndex idx, Set<String> characters) {
        List<List<FileTokenIndex.Tok>> rows = new ArrayList<>();
        int last = -1;
        for (FileTokenIndex.Tok t : idx.tokens()) {
            if (t.kind().category() == VJavaSyntaxKind.Category.TRIVIA || t.text().isBlank()) {
                continue;
            }
            if (t.line() != last) {
                rows.add(new ArrayList<>());
                last = t.line();
            }
            rows.get(rows.size() - 1).add(t);
        }
        List<Line> out = new ArrayList<>();
        String language = "";
        int paragraph = 0;
        int previous = -2;
        for (List<FileTokenIndex.Tok> row : rows) {
            FileTokenIndex.Tok first = row.get(0);
            if (first.column() == 0) {
                language = first.text().equals("translate") && row.size() > 1 ? row.get(1).text() : "";
            }
            int at = textToken(row, characters, !language.isEmpty());
            if (at < 0) {
                continue;
            }
            FileTokenIndex.Tok s = row.get(at);
            String raw = s.text();
            if (raw.length() < 2) {
                continue;
            }
            if (s.line() != previous + 1) {
                paragraph++;
            }
            previous = s.line();
            String speaker = at == 0 || first.text().equals("new") ? ""
                    : first.text().equals("say") ? at > 1 ? row.get(1).text() : "" : first.text();
            out.add(new Line(speaker, language, clean(raw.substring(1, raw.length() - 1)), s.line(),
                    s.column() + 1, paragraph));
        }
        return out;
    }

    /** Index des Textstrings einer Zeile oder -1, wenn die Zeile kein Dialog- oder Erzähltext ist. */
    private static int textToken(List<FileTokenIndex.Tok> row, Set<String> characters, boolean translation) {
        String head = row.get(0).text();
        int start = 0;
        if (row.get(0).kind() != VJavaSyntaxKind.STRING) {
            boolean speaks = head.equals("say") || characters.contains(head) || IMPLICIT_SPEAKERS.contains(head)
                    || translation && head.equals("new");
            if (!speaks) {
                return -1;
            }
            start = 1;
            while (start < row.size() && row.get(start).kind() != VJavaSyntaxKind.STRING) {
                String t = row.get(start).text();
                if (!Character.isJavaIdentifierStart(t.charAt(0)) && !t.equals("@") && !t.equals("-")) {
                    return -1;
                }
                start++;
            }
        }
        if (start >= row.size()) {
            return -1;
        }
        boolean twoStrings = start + 1 < row.size() && row.get(start + 1).kind() == VJavaSyntaxKind.STRING;
        return twoStrings ? start + 1 : start;
    }

    /**
     * Ersetzt Markup, Interpolationen, {@code $name} und Escapes durch Leerzeichen.
     *
     * @param raw Stringinhalt ohne Anführungszeichen
     * @return gleich langer bereinigter Text
     */
    static String clean(String raw) {
        char[] c = raw.toCharArray();
        for (int i = 0; i < c.length; i++) {
            char open = c[i];
            int end = i;
            if (open == '\\' || (open == '{' || open == '[') && i + 1 < c.length && c[i + 1] == open) {
                end = Math.min(c.length - 1, i + 1);
            } else if (open == '{' || open == '[') {
                char close = open == '{' ? '}' : ']';
                int depth = 0;
                for (int j = i; j < c.length; j++) {
                    depth += c[j] == open ? 1 : c[j] == close ? -1 : 0;
                    end = j;
                    if (depth == 0) {
                        break;
                    }
                }
            } else if (open == '$') {
                while (end + 1 < c.length && (Character.isJavaIdentifierPart(c[end + 1]) || c[end + 1] == '.')) {
                    end++;
                }
            } else {
                continue;
            }
            for (int j = i; j <= end; j++) {
                c[j] = ' ';
            }
            i = end;
        }
        return new String(c);
    }
}
