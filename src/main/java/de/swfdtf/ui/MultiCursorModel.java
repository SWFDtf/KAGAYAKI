package de.swfdtf.ui;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/**
 * Beliebig viele aktive Carets mit eigenem Clipboard-Stack je Caret ({@code #1254}).
 *
 * <p>Das Modell kennt den Text nur als Parameter: jede ändernde Operation liefert den neuen Text zurück und führt
 * alle Carets nach. Die Carets stehen stets in Dokumentreihenfolge und überlappen sich nicht.</p>
 */
public final class MultiCursorModel {

    /** Ein Caret mit Selektion und Clipboard-Stack. */
    public static final class Cursor {
        private int anchor;
        private int caret;
        private final Deque<String> clipboard = new ArrayDeque<>();

        private Cursor(int anchor, int caret) {
            this.anchor = anchor;
            this.caret = caret;
        }

        /**
         * Liefert den Anker.
         *
         * @return Zeichenindex
         */
        public int anchor() {
            return anchor;
        }

        /**
         * Liefert die Cursorposition.
         *
         * @return Zeichenindex
         */
        public int caret() {
            return caret;
        }

        /**
         * Liefert den Selektionsbeginn.
         *
         * @return Zeichenindex
         */
        public int start() {
            return Math.min(anchor, caret);
        }

        /**
         * Liefert das Selektionsende.
         *
         * @return Zeichenindex hinter der Auswahl
         */
        public int end() {
            return Math.max(anchor, caret);
        }
    }

    private final List<Cursor> cursors = new ArrayList<>();
    private Cursor primary;

    /**
     * Erzeugt ein Modell mit einem Caret.
     *
     * @param caret Position
     */
    public MultiCursorModel(int caret) {
        reset(caret, caret);
    }

    /**
     * Verwirft alle Carets bis auf einen.
     *
     * @param anchor Anker
     * @param caret  Cursor
     */
    public void reset(int anchor, int caret) {
        cursors.clear();
        primary = new Cursor(anchor, caret);
        cursors.add(primary);
    }

    /**
     * Fügt ein Caret hinzu; ein vorhandenes, sich überschneidendes Caret wird ersetzt.
     *
     * @param anchor Anker
     * @param caret  Cursor
     */
    public void add(int anchor, int caret) {
        Cursor added = new Cursor(anchor, caret);
        cursors.removeIf(c -> c.start() == added.start()
                || c.start() < added.end() && added.start() < c.end());
        cursors.add(added);
        primary = added;
        cursors.sort(Comparator.comparingInt(Cursor::start));
    }

    /**
     * Liefert die Carets in Dokumentreihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<Cursor> cursors() {
        return List.copyOf(cursors);
    }

    /**
     * Liefert das zuletzt gesetzte Caret.
     *
     * @return Haupt-Caret
     */
    public Cursor primary() {
        return primary;
    }

    /**
     * Prüft, ob mehr als ein Caret aktiv ist.
     *
     * @return {@code true} bei mehreren Carets
     */
    public boolean isMulti() {
        return cursors.size() > 1;
    }

    /**
     * {@code Ctrl+D}: ohne Auswahl wird das Wort am Haupt-Caret ausgewählt, sonst das nächste freie Vorkommen.
     *
     * @param text Quelltext
     * @return {@code true}, wenn sich die Carets geändert haben
     */
    public boolean selectNextOccurrence(String text) {
        Cursor p = primary;
        if (p.start() == p.end()) {
            int from = p.caret;
            int to = p.caret;
            while (from > 0 && isWord(text.charAt(from - 1))) {
                from--;
            }
            while (to < text.length() && isWord(text.charAt(to))) {
                to++;
            }
            p.anchor = from;
            p.caret = to;
            return from != to;
        }
        String needle = text.substring(p.start(), p.end());
        int at = text.indexOf(needle, p.end());
        boolean wrapped = false;
        while (true) {
            if (at < 0) {
                if (wrapped) {
                    return false;
                }
                wrapped = true;
                at = text.indexOf(needle);
                continue;
            }
            int found = at;
            if (cursors.stream().noneMatch(c -> found < c.end() && c.start() < found + needle.length())) {
                add(found, found + needle.length());
                return true;
            }
            at = text.indexOf(needle, at + needle.length());
        }
    }

    /**
     * Vertikale Blockauswahl: je Zeile ein Caret mit den Spalten {@code anchorColumn..caretColumn}.
     *
     * @param text         Quelltext
     * @param anchorLine   Startzeile
     * @param anchorColumn Startspalte
     * @param caretLine    Endzeile
     * @param caretColumn  Endspalte
     */
    public void columnSelect(String text, int anchorLine, int anchorColumn, int caretLine, int caretColumn) {
        List<Integer> starts = lineStarts(text);
        cursors.clear();
        int step = caretLine >= anchorLine ? 1 : -1;
        for (int line = anchorLine;; line += step) {
            if (line >= 0 && line < starts.size()) {
                int start = starts.get(line);
                int end = line + 1 < starts.size() ? starts.get(line + 1) - 1 : text.length();
                primary = new Cursor(Math.min(start + anchorColumn, end), Math.min(start + caretColumn, end));
                cursors.add(primary);
            }
            if (line == caretLine) {
                break;
            }
        }
        if (cursors.isEmpty()) {
            reset(text.length(), text.length());
        }
        cursors.sort(Comparator.comparingInt(Cursor::start));
    }

    /**
     * Ersetzt jede Auswahl durch denselben Text.
     *
     * @param text   Quelltext
     * @param insert Einfügung
     * @return neuer Text
     */
    public String insert(String text, String insert) {
        return replace(text, i -> insert);
    }

    /**
     * Fügt Zwischenablage-Zeilen ein: passt die Zeilenzahl zur Zahl der Carets, erhält Caret {@code i} genau
     * Zeile {@code i}; sonst erhält jedes Caret den ganzen Text.
     *
     * @param text      Quelltext
     * @param clipboard Inhalt der Zwischenablage
     * @return neuer Text
     */
    public String paste(String text, String clipboard) {
        String clean = clipboard.replace("\r\n", "\n").replace('\r', '\n');
        String trimmed = clean.endsWith("\n") ? clean.substring(0, clean.length() - 1) : clean;
        String[] lines = trimmed.split("\n", -1);
        return cursors.size() > 1 && lines.length == cursors.size()
                ? replace(text, i -> lines[i])
                : insert(text, clean);
    }

    /**
     * Legt jede Auswahl auf den Stack ihres Carets.
     *
     * @param text Quelltext
     * @return alle Auswahlen, zeilenweise verbunden (für die System-Zwischenablage)
     */
    public String copy(String text) {
        List<String> parts = new ArrayList<>();
        for (Cursor c : cursors) {
            String part = text.substring(c.start(), c.end());
            c.clipboard.push(part);
            parts.add(part);
        }
        return String.join("\n", parts);
    }

    /**
     * Fügt je Caret den obersten Eintrag seines eigenen Stacks ein.
     *
     * @param text Quelltext
     * @return neuer Text
     */
    public String pasteOwn(String text) {
        return replace(text, i -> {
            String top = cursors.get(i).clipboard.peek();
            return top != null ? top : text.substring(cursors.get(i).start(), cursors.get(i).end());
        });
    }

    /**
     * Löscht Auswahlen oder je ein Zeichen vor den Carets.
     *
     * @param text Quelltext
     * @return neuer Text
     */
    public String deleteBackward(String text) {
        for (Cursor c : cursors) {
            if (c.anchor == c.caret && c.caret > 0) {
                c.anchor = text.offsetByCodePoints(c.caret, -1);
            }
        }
        return insert(text, "");
    }

    /**
     * Löscht Auswahlen oder je ein Zeichen hinter den Carets.
     *
     * @param text Quelltext
     * @return neuer Text
     */
    public String deleteForward(String text) {
        for (Cursor c : cursors) {
            if (c.anchor == c.caret && c.caret < text.length()) {
                c.anchor = text.offsetByCodePoints(c.caret, 1);
            }
        }
        return insert(text, "");
    }

    /**
     * Bewegt alle Carets zeichenweise.
     *
     * @param text   Quelltext
     * @param delta  {@code -1} oder {@code 1}
     * @param extend {@code true}, um die Auswahl zu erweitern
     */
    public void move(String text, int delta, boolean extend) {
        for (Cursor c : cursors) {
            c.caret = Math.clamp(c.caret + delta, 0, text.length());
            if (!extend) {
                c.anchor = c.caret;
            }
        }
    }

    private interface Replacement {
        String of(int index);
    }

    private String replace(String text, Replacement replacement) {
        StringBuilder out = new StringBuilder();
        int copied = 0;
        for (int i = 0; i < cursors.size(); i++) {
            Cursor c = cursors.get(i);
            int start = Math.max(copied, c.start());
            int end = Math.max(start, c.end());
            String value = replacement.of(i);
            out.append(text, copied, start).append(value);
            copied = end;
            c.anchor = out.length();
            c.caret = out.length();
        }
        return out.append(text, copied, text.length()).toString();
    }

    private static boolean isWord(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    static List<Integer> lineStarts(String text) {
        List<Integer> starts = new ArrayList<>();
        starts.add(0);
        for (int i = text.indexOf('\n'); i >= 0; i = text.indexOf('\n', i + 1)) {
            starts.add(i + 1);
        }
        return starts;
    }
}
