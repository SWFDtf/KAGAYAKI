package de.swfdtf.ui;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * Regenbogen-Klammerpaare und automatisches Schließen von Klammern, Anführungszeichen und
 * {@code @->{ … }<<}-Blöcken ({@code #1259}). Klammern in Zeichenketten und Kommentaren zählen nicht.
 */
public final class BracketPairs {

    /** Farben der Ebenen, zyklisch. */
    static final List<String> COLORS = List.of(ThemePalette.ACCENT_HOVER, ThemePalette.ACTIVE_SELECTED,
            ThemePalette.SUCCESS, ThemePalette.WARNING);

    /**
     * Ein zusammengehöriges Klammerpaar.
     *
     * @param open  Index der öffnenden Klammer
     * @param close Index der schließenden Klammer
     * @param depth Verschachtelungsebene ab {@code 0}
     */
    public record Pair(int open, int close, int depth) {
    }

    /**
     * Ergebnis des automatischen Schließens.
     *
     * @param insert      an der Cursorposition einzufügender Text (leer beim Überspringen)
     * @param caretOffset Cursorbewegung relativ zur bisherigen Position
     */
    public record AutoEdit(String insert, int caretOffset) {
    }

    private BracketPairs() {
    }

    /**
     * Findet alle Paare.
     *
     * @param text Quelltext
     * @return Paare, nach öffnender Klammer sortiert
     */
    public static List<Pair> pairs(CharSequence text) {
        List<Pair> result = new ArrayList<>();
        Deque<Integer> stack = new ArrayDeque<>();
        boolean quoted = false;
        boolean comment = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n') {
                quoted = false;
                comment = false;
            } else if (comment) {
                continue;
            } else if (quoted) {
                if (c == '\\') {
                    i++;
                } else if (c == '"') {
                    quoted = false;
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == '#' || c == '/' && i + 1 < text.length() && text.charAt(i + 1) == '/') {
                comment = true;
            } else if (c == '(' || c == '[' || c == '{') {
                stack.push(i);
            } else if ((c == ')' || c == ']' || c == '}') && !stack.isEmpty()
                    && closerOf(text.charAt(stack.peek())) == c) {
                int open = stack.pop();
                result.add(new Pair(open, i, stack.size()));
            }
        }
        result.sort(Comparator.comparingInt(Pair::open));
        return result;
    }

    /**
     * Liefert Farbspannen für {@link RichCodeTextArea#setHighlighter}; bei {@code @->{ }<<} werden die
     * Delimiter mitgefärbt.
     *
     * @param text Quelltext
     * @return sortierte, überlappungsfreie Spannen
     */
    public static List<RichCodeTextArea.Span> spans(String text) {
        List<RichCodeTextArea.Span> spans = new ArrayList<>();
        for (Pair p : pairs(text)) {
            String color = COLORS.get(p.depth() % COLORS.size());
            boolean block = text.startsWith("@->", p.open() - 3);
            int from = block ? p.open() - 3 : p.open();
            int to = block && text.startsWith("<<", p.close() + 1) ? p.close() + 3 : p.close() + 1;
            spans.add(new RichCodeTextArea.Span(from, p.open() + 1, color));
            spans.add(new RichCodeTextArea.Span(p.close(), to, color));
        }
        spans.sort(Comparator.comparingInt(RichCodeTextArea.Span::start));
        return spans;
    }

    /**
     * Liefert das aktive Paar: an oder direkt vor dem Cursor, sonst das innerste umschließende.
     *
     * @param text  Quelltext
     * @param caret Cursorposition
     * @return Paar oder leer
     */
    public static Optional<Pair> activePair(CharSequence text, int caret) {
        List<Pair> all = pairs(text);
        Optional<Pair> touching = all.stream()
                .filter(p -> p.open() == caret || p.open() == caret - 1 || p.close() == caret || p.close() == caret - 1)
                .reduce((a, b) -> b);
        return touching.isPresent() ? touching
                : all.stream().filter(p -> p.open() < caret && caret <= p.close()).reduce((a, b) -> b);
    }

    /**
     * Berechnet das automatische Schließen für ein getipptes Zeichen.
     *
     * @param text  Quelltext
     * @param caret Cursorposition
     * @param typed getipptes Zeichen
     * @return Änderung oder leer, wenn das Zeichen normal eingefügt werden soll
     */
    public static Optional<AutoEdit> typed(String text, int caret, char typed) {
        char next = caret < text.length() ? text.charAt(caret) : '\n';
        if (typed == '{' && text.startsWith("@->", caret - 3)) {
            return Optional.of(new AutoEdit("{ }<<", 1));
        }
        if (typed == '}' && text.startsWith(" }<<", caret)) {
            return Optional.of(new AutoEdit("", 2));
        }
        if (next == typed && (typed == ')' || typed == ']' || typed == '}' || typed == '"' || typed == '<')) {
            return Optional.of(new AutoEdit("", 1));
        }
        boolean room = Character.isWhitespace(next) || next == ')' || next == ']' || next == '}' || next == ',';
        if ((room || next == '"') && (typed == '(' || typed == '[' || typed == '{')) {
            return Optional.of(new AutoEdit("" + typed + closerOf(typed), 1));
        }
        if (room && typed == '"') {
            return Optional.of(new AutoEdit("\"\"", 1));
        }
        return Optional.empty();
    }

    private static char closerOf(char open) {
        return open == '(' ? ')' : open == '[' ? ']' : '}';
    }
}
