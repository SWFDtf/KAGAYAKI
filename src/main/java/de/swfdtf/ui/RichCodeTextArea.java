package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.LongSupplier;

/**
 * Mehrzeiliges Code- und Rich-Edit-Eingabefeld ({@code #1844}) mit Zeilennummern, Undo/Redo-Kommandostack,
 * Wortumbruch, Selektion, Syntax-Token-Spans und IME-Preedit-Positionierung.
 *
 * <p>Das Raster ist nichtproportional: eine Zelle ist {@link #CELL_WIDTH} breit, CJK-Zeichen und andere breite
 * Zeichen belegen zwei Zellen, kombinierende Akzente keine, ein Tabulator vier. Damit lassen sich Cursor, Auswahl und
 * Umbruch exakt in logischen Pixeln berechnen. {@link #imeRect()} liefert das Rechteck, das dem Betriebssystem als
 * Cursor-Rechteck für das Kandidatenfenster gemeldet wird: Es sitzt an der Preedit-Cursor-Zelle, und seine
 * Unterkante liegt exakt auf der Grundlinie der Cursor-Zeile ({@link #BASELINE}).</p>
 *
 * <p>Tasten: Pfeile (mit {@code Shift} auswählen, mit {@code Ctrl}/{@code Cmd} wortweise), Pos1/Ende, Bild auf/ab,
 * {@code Backspace}/{@code Entf}, {@code Enter}, {@code Ctrl+A}, {@code Ctrl+Z}, {@code Ctrl+Shift+Z} und
 * {@code Ctrl+Y}.</p>
 */
public class RichCodeTextArea extends UiNode {

    /** Höhe einer Zeile in logischen Pixeln. */
    public static final float LINE_HEIGHT = 18.0f;

    /** Breite einer Zelle in logischen Pixeln. */
    public static final float CELL_WIDTH = 8.0f;

    /** Abstand der Grundlinie von der Oberkante der Zeile. */
    public static final float BASELINE = 14.0f;

    /** Zellen eines Tabulators. */
    public static final int TAB_CELLS = 4;

    private static final float FONT_SIZE = 13.0f;
    private static final int MAX_UNDO = 1000;
    private static final long COALESCE_NANOS = 1_000_000_000L;

    /**
     * Farbspanne eines Syntax-Tokens.
     *
     * @param start    erster Zeichenindex (UTF-16, einschließlich)
     * @param end      Zeichenindex hinter dem Token (ausschließlich)
     * @param colorHex Farbe als {@code #RRGGBB}
     */
    public record Span(int start, int end, String colorHex) {
    }

    /** Empfänger für das Cursor-Rechteck der IME (z. B. {@link GlfwImeBridge}). */
    @FunctionalInterface
    public interface ImeBridge {
        /**
         * Meldet das Cursor-Rechteck in logischen Koordinaten.
         *
         * @param logicalRect Rechteck; die Unterkante ist die Grundlinie der Cursor-Zeile
         */
        void setPreeditCursorRectangle(Rect2f logicalRect);
    }

    /** Meldet jede Textänderung (Tippen, Löschen, Einfügen, Undo, Redo, {@link #setText}) ({@code #1232}). */
    public interface EditListener {
        /**
         * Text wurde geändert.
         *
         * @param offset        Beginn der Änderung
         * @param removedLength Anzahl ersetzter Zeichen
         * @param inserted      eingefügter Text
         */
        void edited(int offset, int removedLength, String inserted);
    }

    private EditListener editListener;

    private record Edit(int offset, String removed, String inserted, int caretBefore, int anchorBefore,
            int caretAfter, int anchorAfter, boolean typing, long nanos) {
    }

    private final StringBuilder text = new StringBuilder();
    private final Deque<Edit> undo = new ArrayDeque<>();
    private final Deque<Edit> redo = new ArrayDeque<>();
    private int caret;
    private int anchor;
    private boolean wordWrap = true;
    private boolean lineNumbers = true;
    private List<Span> spans = List.of();
    private Function<String, List<Span>> highlighter;
    private LongSupplier clock = System::nanoTime;
    private ImeBridge ime;
    private String preedit = "";
    private int preeditCaret;
    private int topRow;
    private char pendingHighSurrogate;
    private boolean dragging;

    private boolean rowsDirty = true;
    private int[] lineStarts = {0};
    private int[] rowStart = {0};
    private int[] rowEnd = {0};
    private int[] rowLine = {0};
    private int rowCount = 1;
    private float rowsBuiltForWidth = Float.NaN;
    private int rowsBuiltForLimit;
    private int rowsTextLength;
    /** Seit dem letzten Umbruch unveränderte Zeichen am Anfang und Ende ({@code #1232}). */
    private int keptPrefix;
    private int keptSuffix;

    /** Fängt Tasten vor der Standardbehandlung ab (modale Tastaturbelegungen, {@code #1362}). */
    public interface KeyInterceptor {
        /**
         * Behandelt eine Funktions- oder Steuertaste.
         *
         * @param key  GLFW-Tastencode
         * @param mods GLFW-Modifikatoren
         * @return {@code true}, wenn die Taste verbraucht ist
         */
        boolean keyPressed(int key, int mods);

        /**
         * Behandelt ein getipptes Zeichen.
         *
         * @param ch Zeichen
         * @return {@code true}, wenn das Zeichen verbraucht ist
         */
        boolean charTyped(char ch);
    }

    private KeyInterceptor keyInterceptor;

    /** Erzeugt ein leeres Eingabefeld. */
    public RichCodeTextArea() {
        setFocusable(true);
        setBackgroundColorHex(ThemePalette.CANVAS_BG);
        setBorderColorHex(ThemePalette.BORDER);
        setBorderThickness(1.0f);
    }

    // ---- Dokument ------------------------------------------------------------------------------------------------

    /**
     * Ersetzt den Inhalt; der Undo-Verlauf wird verworfen.
     *
     * @param value neuer Text ({@code \r\n} wird zu {@code \n})
     */
    public void setText(String value) {
        int oldLength = text.length();
        text.setLength(0);
        text.append(value.replace("\r\n", "\n").replace('\r', '\n'));
        edited(0, oldLength, text.toString());
        caret = 0;
        anchor = 0;
        undo.clear();
        redo.clear();
        clearPreedit();
        changed();
    }

    /**
     * Liefert den Inhalt.
     *
     * @return Text mit {@code \n} als Zeilenende
     */
    public String getText() {
        return text.toString();
    }

    /**
     * Liefert die Länge des Inhalts.
     *
     * @return Länge in UTF-16-Einheiten
     */
    public int length() {
        return text.length();
    }

    /**
     * Schaltet den Wortumbruch.
     *
     * @param enabled {@code true} für Umbruch an der Feldbreite
     */
    public void setWordWrap(boolean enabled) {
        this.wordWrap = enabled;
        rowsDirty = true;
        notifyIme();
    }

    /**
     * Liefert, ob Wortumbruch aktiv ist.
     *
     * @return {@code true} bei Umbruch
     */
    public boolean isWordWrap() {
        return wordWrap;
    }

    /**
     * Schaltet die Zeilennummern.
     *
     * @param enabled {@code true} für Zeilennummern am linken Rand
     */
    public void setLineNumbers(boolean enabled) {
        this.lineNumbers = enabled;
        rowsDirty = true;
        notifyIme();
    }

    /**
     * Ersetzt die Zeitquelle für das Zusammenfassen von Tipp-Befehlen (Tests).
     *
     * @param nanoClock Uhr in Nanosekunden
     */
    public void setClock(LongSupplier nanoClock) {
        this.clock = Objects.requireNonNull(nanoClock, "nanoClock");
    }

    /**
     * Setzt feste Syntax-Spans (werden bei Änderungen des Textes nicht verschoben; besser {@link #setHighlighter}).
     *
     * @param newSpans Spans, nach Beginn sortiert
     */
    public void setSpans(List<Span> newSpans) {
        this.highlighter = null;
        this.spans = List.copyOf(newSpans);
    }

    /**
     * Setzt einen Highlighter, der nach jeder Änderung die Spans neu berechnet.
     *
     * @param function Text zu Spans (nach Beginn sortiert, überlappungsfrei)
     */
    public void setHighlighter(Function<String, List<Span>> function) {
        this.highlighter = function;
        this.spans = function != null ? List.copyOf(function.apply(text.toString())) : List.of();
    }

    /**
     * Liefert die aktuellen Syntax-Spans.
     *
     * @return unveränderliche Liste
     */
    public List<Span> spans() {
        return spans;
    }

    private void changed() {
        rowsDirty = true;
        if (highlighter != null) {
            spans = List.copyOf(highlighter.apply(text.toString()));
        }
        notifyIme();
    }

    /**
     * Setzt den Änderungs-Beobachter, z. B. für inkrementelles Parsen.
     *
     * @param listener Beobachter oder {@code null}
     */
    public void setEditListener(EditListener listener) {
        this.editListener = listener;
    }

    private void edited(int offset, int removedLength, String inserted) {
        keptPrefix = Math.min(keptPrefix, offset);
        keptSuffix = Math.max(0, Math.min(keptSuffix, text.length() - offset - inserted.length()));
        if (editListener != null) {
            editListener.edited(offset, removedLength, inserted);
        }
    }

    // ---- Zellen und Umbruch ----------------------------------------------------------------------------------------

    /**
     * Liefert die Zellenbreite eines Zeichens.
     *
     * @param codePoint Unicode-Zeichen
     * @return {@code 0} für kombinierende Zeichen, {@code 2} für breite (CJK u. a.), {@value #TAB_CELLS} für Tabulator,
     *         sonst {@code 1}
     */
    public static int cellWidth(int codePoint) {
        if (codePoint == '\t') {
            return TAB_CELLS;
        }
        int type = Character.getType(codePoint);
        if (type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK
                || type == Character.COMBINING_SPACING_MARK && codePoint < 0x0F00 || codePoint == 0x200D) {
            return 0;
        }
        boolean wide = codePoint >= 0x1100 && codePoint <= 0x115F
                || codePoint >= 0x2E80 && codePoint <= 0xA4CF && codePoint != 0x303F
                || codePoint >= 0xAC00 && codePoint <= 0xD7A3
                || codePoint >= 0xF900 && codePoint <= 0xFAFF
                || codePoint >= 0xFE30 && codePoint <= 0xFE6F
                || codePoint >= 0xFF00 && codePoint <= 0xFF60
                || codePoint >= 0xFFE0 && codePoint <= 0xFFE6
                || codePoint >= 0x1F300 && codePoint <= 0x1F64F
                || codePoint >= 0x1F900 && codePoint <= 0x1F9FF
                || codePoint >= 0x20000 && codePoint <= 0x3FFFD;
        return wide ? 2 : 1;
    }

    private static int cells(CharSequence s, int from, int to) {
        int total = 0;
        for (int i = from; i < to;) {
            int cp = Character.codePointAt(s, i);
            total += cellWidth(cp);
            i += Character.charCount(cp);
        }
        return total;
    }

    private float gutterWidth() {
        if (!lineNumbers) {
            return 6.0f;
        }
        int digits = Math.max(3, Integer.toString(lineStarts.length).length());
        return digits * CELL_WIDTH + 14.0f;
    }

    private float textLeft() {
        return getContentBounds().x() + gutterWidth();
    }

    private int wrapCells() {
        if (!wordWrap) {
            return Integer.MAX_VALUE;
        }
        float width = getContentBounds().width() - gutterWidth() - 4.0f;
        return width <= 0.0f ? Integer.MAX_VALUE : Math.max(2, (int) (width / CELL_WIDTH));
    }

    private void ensureRows() {
        float width = getContentBounds().width();
        if (!rowsDirty && width == rowsBuiltForWidth) {
            return;
        }
        rowsDirty = false;
        rowsBuiltForWidth = width;
        int lines = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                lines++;
            }
        }
        int[] oldLineStarts = lineStarts;
        lineStarts = new int[lines];
        int line = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                lineStarts[++line] = i + 1;
            }
        }
        int limit = wrapCells();
        int[] starts = new int[lines + 8];
        int[] ends = new int[lines + 8];
        int[] owners = new int[lines + 8];
        int count = 0;
        // Unberührte logische Zeilen behalten ihren Umbruch; nur der editierte Bereich wird neu umbrochen.
        boolean reuse = limit == rowsBuiltForLimit;
        int delta = text.length() - rowsTextLength;
        int lineDelta = lines - oldLineStarts.length;
        int oldRow = 0;
        for (int l = 0; l < lines; l++) {
            int lineStart = lineStarts[l];
            int lineEnd = l + 1 < lines ? lineStarts[l + 1] - 1 : text.length();
            boolean before = lineEnd < keptPrefix;
            if (reuse && (before || lineStart > text.length() - keptSuffix)) {
                int oldLine = before ? l : l - lineDelta;
                int shift = before ? 0 : delta;
                while (rowLine[oldRow] < oldLine) {
                    oldRow++;
                }
                for (; oldRow < rowCount && rowLine[oldRow] == oldLine; oldRow++) {
                    if (count + 1 >= starts.length) {
                        starts = Arrays.copyOf(starts, starts.length * 2);
                        ends = Arrays.copyOf(ends, ends.length * 2);
                        owners = Arrays.copyOf(owners, owners.length * 2);
                    }
                    starts[count] = rowStart[oldRow] + shift;
                    ends[count] = rowEnd[oldRow] + shift;
                    owners[count++] = l;
                }
                continue;
            }
            int rowBegin = lineStart;
            int used = 0;
            int lastBreak = -1;
            int i = lineStart;
            while (true) {
                if (count + 1 >= starts.length) {
                    starts = Arrays.copyOf(starts, starts.length * 2);
                    ends = Arrays.copyOf(ends, ends.length * 2);
                    owners = Arrays.copyOf(owners, owners.length * 2);
                }
                if (i >= lineEnd) {
                    starts[count] = rowBegin;
                    ends[count] = lineEnd;
                    owners[count++] = l;
                    break;
                }
                int cp = Character.codePointAt(text, i);
                int w = cellWidth(cp);
                if (used + w > limit && i > rowBegin) {
                    int cut = lastBreak > rowBegin ? lastBreak : i;
                    starts[count] = rowBegin;
                    ends[count] = cut;
                    owners[count++] = l;
                    rowBegin = cut;
                    used = cells(text, cut, i);
                    lastBreak = -1;
                }
                used += w;
                i += Character.charCount(cp);
                if (cp == ' ' || w == 2) {
                    lastBreak = i;
                }
            }
        }
        rowStart = Arrays.copyOf(starts, count);
        rowEnd = Arrays.copyOf(ends, count);
        rowLine = Arrays.copyOf(owners, count);
        rowCount = count;
        rowsBuiltForLimit = limit;
        rowsTextLength = text.length();
        keptPrefix = text.length();
        keptSuffix = text.length();
    }

    /**
     * Liefert die Anzahl der Anzeigezeilen (nach Umbruch).
     *
     * @return Zeilenanzahl
     */
    public int rowCount() {
        ensureRows();
        return rowCount;
    }

    /**
     * Liefert den Text einer Anzeigezeile.
     *
     * @param row Anzeigezeile ab {@code 0}
     * @return Text ohne Zeilenende
     */
    public String rowText(int row) {
        ensureRows();
        return text.substring(rowStart[row], rowEnd[row]);
    }

    /**
     * Liefert die logische Zeile ({@code 0}-basiert) einer Anzeigezeile.
     *
     * @param row Anzeigezeile
     * @return logische Zeile
     */
    public int logicalLineOfRow(int row) {
        ensureRows();
        return rowLine[row];
    }

    /**
     * Liefert die Anzeigezeile eines Zeichenindex.
     *
     * @param offset Zeichenindex
     * @return Anzeigezeile
     */
    public int rowOfOffset(int offset) {
        ensureRows();
        int row = 0;
        for (int r = 0; r < rowCount; r++) {
            if (rowStart[r] <= offset) {
                row = r;
            } else {
                break;
            }
        }
        // Am Umbruch gehört der Cursor an den Anfang der Folgezeile; am Zeilenende bleibt er in der Zeile.
        return row;
    }

    // ---- Cursor und Selektion --------------------------------------------------------------------------------------

    /**
     * Liefert die Cursor-Position.
     *
     * @return Zeichenindex
     */
    public int caret() {
        return caret;
    }

    /**
     * Liefert den Ankerpunkt der Selektion.
     *
     * @return Zeichenindex (gleich {@link #caret()} ohne Auswahl)
     */
    public int anchor() {
        return anchor;
    }

    /**
     * Setzt Anker und Cursor.
     *
     * @param newAnchor Ankerindex
     * @param newCaret  Cursorindex
     */
    public void setSelection(int newAnchor, int newCaret) {
        this.anchor = Math.clamp(newAnchor, 0, text.length());
        this.caret = Math.clamp(newCaret, 0, text.length());
        clearPreedit();
        scrollToCaret();
        notifyIme();
    }

    /**
     * Liefert den ausgewählten Text.
     *
     * @return Auswahl oder leerer Text
     */
    public String selectedText() {
        return text.substring(Math.min(anchor, caret), Math.max(anchor, caret));
    }

    /**
     * Liefert, ob etwas ausgewählt ist.
     *
     * @return {@code true} bei Auswahl
     */
    public boolean hasSelection() {
        return anchor != caret;
    }

    private int prevBoundary(int offset) {
        if (offset <= 0) {
            return 0;
        }
        int i = Character.offsetByCodePoints(text, offset, -1);
        while (i > 0 && cellWidth(Character.codePointAt(text, i)) == 0 && text.charAt(i) != '\t') {
            i = Character.offsetByCodePoints(text, i, -1);
        }
        return i;
    }

    private int nextBoundary(int offset) {
        if (offset >= text.length()) {
            return text.length();
        }
        int i = Character.offsetByCodePoints(text, offset, 1);
        while (i < text.length() && cellWidth(Character.codePointAt(text, i)) == 0) {
            i = Character.offsetByCodePoints(text, i, 1);
        }
        return i;
    }

    private static int charClass(int cp) {
        if (Character.isLetterOrDigit(cp) || cp == '_') {
            return 1;
        }
        return Character.isWhitespace(cp) ? 0 : 2;
    }

    private int wordLeft(int offset) {
        int i = offset;
        while (i > 0 && charClass(Character.codePointBefore(text, i)) == 0) {
            i = Character.offsetByCodePoints(text, i, -1);
        }
        if (i > 0) {
            int cls = charClass(Character.codePointBefore(text, i));
            while (i > 0 && charClass(Character.codePointBefore(text, i)) == cls) {
                i = Character.offsetByCodePoints(text, i, -1);
            }
        }
        return i;
    }

    private int wordRight(int offset) {
        int i = offset;
        if (i < text.length()) {
            int cls = charClass(Character.codePointAt(text, i));
            while (i < text.length() && charClass(Character.codePointAt(text, i)) == cls) {
                i = Character.offsetByCodePoints(text, i, 1);
            }
        }
        while (i < text.length() && charClass(Character.codePointAt(text, i)) == 0) {
            i = Character.offsetByCodePoints(text, i, 1);
        }
        return i;
    }

    private void moveCaret(int target, boolean extend) {
        caret = Math.clamp(target, 0, text.length());
        if (!extend) {
            anchor = caret;
        }
        clearPreedit();
        scrollToCaret();
        notifyIme();
    }

    /** Zelle des Offsets innerhalb seiner Anzeigezeile. */
    private int cellInRow(int offset, int row) {
        return cells(text, rowStart[row], Math.clamp(offset, rowStart[row], rowEnd[row]));
    }

    private int offsetAtCell(int row, int cell) {
        int i = rowStart[row];
        int used = 0;
        while (i < rowEnd[row]) {
            int cp = Character.codePointAt(text, i);
            int w = cellWidth(cp);
            if (used + w / 2.0 > cell && w > 0) {
                break;
            }
            used += w;
            i += Character.charCount(cp);
        }
        return i;
    }

    private void moveVertical(int rows, boolean extend) {
        ensureRows();
        int row = rowOfOffset(caret);
        int cell = cellInRow(caret, row);
        int target = Math.clamp(row + rows, 0, rowCount - 1);
        if (target == row) {
            moveCaret(rows < 0 ? 0 : text.length(), extend);
            return;
        }
        moveCaret(offsetAtCell(target, cell), extend);
    }

    // ---- Bearbeitung -----------------------------------------------------------------------------------------------

    private void apply(int offset, int removeLength, String insert, boolean typing) {
        long now = clock.getAsLong();
        String removed = text.substring(offset, offset + removeLength);
        Edit edit = new Edit(offset, removed, insert, caret, anchor, offset + insert.length(),
                offset + insert.length(), typing, now);
        text.replace(offset, offset + removeLength, insert);
        edited(offset, removeLength, insert);
        caret = edit.caretAfter();
        anchor = edit.anchorAfter();
        redo.clear();
        Edit last = undo.peekLast();
        if (typing && last != null && last.typing() && last.removed().isEmpty() && removed.isEmpty()
                && last.offset() + last.inserted().length() == offset && now - last.nanos() <= COALESCE_NANOS
                && !insert.contains("\n") && !last.inserted().contains("\n")) {
            undo.pollLast();
            undo.addLast(new Edit(last.offset(), "", last.inserted() + insert, last.caretBefore(),
                    last.anchorBefore(), edit.caretAfter(), edit.anchorAfter(), true, now));
        } else {
            undo.addLast(edit);
            if (undo.size() > MAX_UNDO) {
                undo.pollFirst();
            }
        }
        clearPreedit();
        changed();
        scrollToCaret();
    }

    /**
     * Fügt Text an der Cursor-Position ein und ersetzt eine vorhandene Auswahl.
     *
     * @param value einzufügender Text
     */
    public void insert(String value) {
        insert(value, false);
    }

    private void insert(String value, boolean typing) {
        String clean = value.replace("\r\n", "\n").replace('\r', '\n');
        int start = Math.min(anchor, caret);
        int length = Math.abs(caret - anchor);
        if (clean.isEmpty() && length == 0) {
            return;
        }
        apply(start, length, clean, typing && length == 0);
    }

    /** Löscht die Auswahl oder das Zeichen (samt kombinierender Akzente) vor dem Cursor. */
    public void deleteBackward() {
        if (hasSelection()) {
            insert("");
        } else if (caret > 0) {
            int from = prevBoundary(caret);
            apply(from, caret - from, "", false);
        }
    }

    /** Löscht die Auswahl oder das Zeichen hinter dem Cursor. */
    public void deleteForward() {
        if (hasSelection()) {
            insert("");
        } else if (caret < text.length()) {
            apply(caret, nextBoundary(caret) - caret, "", false);
        }
    }

    /**
     * Macht den letzten Befehl rückgängig.
     *
     * @return {@code false}, wenn nichts rückgängig zu machen ist
     */
    public boolean undo() {
        Edit edit = undo.pollLast();
        if (edit == null) {
            return false;
        }
        text.replace(edit.offset(), edit.offset() + edit.inserted().length(), edit.removed());
        edited(edit.offset(), edit.inserted().length(), edit.removed());
        caret = edit.caretBefore();
        anchor = edit.anchorBefore();
        redo.addLast(edit);
        afterHistory();
        return true;
    }

    /**
     * Stellt den zuletzt rückgängig gemachten Befehl wieder her.
     *
     * @return {@code false}, wenn nichts wiederherzustellen ist
     */
    public boolean redo() {
        Edit edit = redo.pollLast();
        if (edit == null) {
            return false;
        }
        text.replace(edit.offset(), edit.offset() + edit.removed().length(), edit.inserted());
        edited(edit.offset(), edit.removed().length(), edit.inserted());
        caret = edit.caretAfter();
        anchor = edit.anchorAfter();
        undo.addLast(edit);
        afterHistory();
        return true;
    }

    private void afterHistory() {
        clearPreedit();
        changed();
        scrollToCaret();
    }

    /**
     * Liefert die Tiefe des Undo-Stapels.
     *
     * @return Anzahl rückgängig machbarer Befehle
     */
    public int undoDepth() {
        return undo.size();
    }

    /**
     * Liefert die Tiefe des Redo-Stapels.
     *
     * @return Anzahl wiederherstellbarer Befehle
     */
    public int redoDepth() {
        return redo.size();
    }

    // ---- IME -------------------------------------------------------------------------------------------------------

    /**
     * Verbindet die IME-Anbindung; sie erhält bei jeder Änderung von Cursor, Preedit oder Layout das Rechteck.
     *
     * @param bridge Empfänger oder {@code null}
     */
    public void attachIme(ImeBridge bridge) {
        this.ime = bridge;
        notifyIme();
    }

    /**
     * Setzt den aktuellen Preedit-Text (Zeichen, die die IME noch nicht eingefügt hat).
     *
     * @param value        Preedit-Text; leer beendet die Komposition
     * @param caretInValue Cursorposition im Preedit (UTF-16-Index, {@code 0..length})
     */
    public void setPreedit(String value, int caretInValue) {
        this.preedit = value != null ? value : "";
        this.preeditCaret = Math.clamp(caretInValue, 0, preedit.length());
        scrollToCaret();
        notifyIme();
    }

    /**
     * Liefert den aktuellen Preedit-Text.
     *
     * @return Preedit oder leerer Text
     */
    public String preedit() {
        return preedit;
    }

    /** Beendet die Komposition ohne Einfügen. */
    public void clearPreedit() {
        this.preedit = "";
        this.preeditCaret = 0;
    }

    /**
     * Liefert das Cursor-Rechteck für die IME in logischen Koordinaten: Breite {@code 1}, Höhe {@link #BASELINE}; die
     * Oberkante ist die Zeilenoberkante, die Unterkante die Grundlinie. Mit aktivem Preedit steht es am
     * Preedit-Cursor.
     *
     * @return Rechteck in logischen Koordinaten
     */
    public Rect2f imeRect() {
        ensureRows();
        int row = rowOfOffset(caret);
        int cell = cellInRow(caret, row) + cells(preedit, 0, preeditCaret);
        float x = textLeft() + cell * CELL_WIDTH;
        float y = getContentBounds().y() + (row - topRow) * LINE_HEIGHT;
        return new Rect2f(x, y, 1.0f, BASELINE);
    }

    private void notifyIme() {
        if (ime != null) {
            ime.setPreeditCursorRectangle(imeRect());
        }
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        rowsDirty = true;
        scrollToCaret();
        notifyIme();
    }

    // ---- Scrollen --------------------------------------------------------------------------------------------------

    private int visibleRows() {
        return Math.max(1, (int) (getContentBounds().height() / LINE_HEIGHT));
    }

    private void scrollToCaret() {
        ensureRows();
        int row = rowOfOffset(caret);
        int visible = visibleRows();
        if (row < topRow) {
            topRow = row;
        } else if (row >= topRow + visible) {
            topRow = row - visible + 1;
        }
        topRow = Math.clamp(topRow, 0, Math.max(0, rowCount - 1));
    }

    /**
     * Liefert die oberste sichtbare Anzeigezeile.
     *
     * @return Zeile ab {@code 0}
     */
    public int topRow() {
        return topRow;
    }

    // ---- Eingabe ---------------------------------------------------------------------------------------------------

    /**
     * Setzt die Tastaturbelegung.
     *
     * @param interceptor Belegung oder {@code null} für die Standardbelegung
     */
    public void setKeyInterceptor(KeyInterceptor interceptor) {
        this.keyInterceptor = interceptor;
    }

    /**
     * Liefert den Zeichenindex an einem Punkt (dieselbe Zuordnung wie beim Mausklick).
     *
     * @param lx x-Koordinate
     * @param ly y-Koordinate
     * @return Zeichenindex
     */
    public int offsetAtPoint(float lx, float ly) {
        return offsetAt(lx, ly);
    }

    @Override
    protected boolean onCharTyped(char ch) {
        if (isFocused() && keyInterceptor != null && keyInterceptor.charTyped(ch)) {
            return true;
        }
        if (!isFocused() || ch < 0x20 && ch != '\t' || ch == 0x7F) {
            return false;
        }
        if (Character.isHighSurrogate(ch)) {
            pendingHighSurrogate = ch;
            return true;
        }
        String typed;
        if (Character.isLowSurrogate(ch)) {
            if (pendingHighSurrogate == 0) {
                return true;
            }
            typed = new String(new char[]{pendingHighSurrogate, ch});
            pendingHighSurrogate = 0;
        } else {
            typed = String.valueOf(ch);
        }
        insert(typed, true);
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!isFocused()) {
            return false;
        }
        if (keyInterceptor != null && keyInterceptor.keyPressed(key, mods)) {
            return true;
        }
        boolean shift = (mods & GLFW.GLFW_MOD_SHIFT) != 0;
        boolean control = (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0;
        ensureRows();
        switch (key) {
            case GLFW.GLFW_KEY_LEFT -> moveCaret(control ? wordLeft(caret)
                    : hasSelection() && !shift ? Math.min(anchor, caret) : prevBoundary(caret), shift);
            case GLFW.GLFW_KEY_RIGHT -> moveCaret(control ? wordRight(caret)
                    : hasSelection() && !shift ? Math.max(anchor, caret) : nextBoundary(caret), shift);
            case GLFW.GLFW_KEY_UP -> moveVertical(-1, shift);
            case GLFW.GLFW_KEY_DOWN -> moveVertical(1, shift);
            case GLFW.GLFW_KEY_PAGE_UP -> moveVertical(-visibleRows(), shift);
            case GLFW.GLFW_KEY_PAGE_DOWN -> moveVertical(visibleRows(), shift);
            case GLFW.GLFW_KEY_HOME -> moveCaret(control ? 0 : rowStart[rowOfOffset(caret)], shift);
            case GLFW.GLFW_KEY_END -> moveCaret(control ? text.length() : rowEnd[rowOfOffset(caret)], shift);
            case GLFW.GLFW_KEY_BACKSPACE -> deleteBackward();
            case GLFW.GLFW_KEY_DELETE -> deleteForward();
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> insert("\n", true);
            case GLFW.GLFW_KEY_A -> {
                if (!control) {
                    return false;
                }
                setSelection(0, text.length());
            }
            case GLFW.GLFW_KEY_Z -> {
                if (!control) {
                    return false;
                }
                if (shift) {
                    redo();
                } else {
                    undo();
                }
            }
            case GLFW.GLFW_KEY_Y -> {
                if (!control) {
                    return false;
                }
                redo();
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /**
     * Liefert den Zeichenindex unter einem Punkt.
     *
     * @param lx logische X-Koordinate
     * @param ly logische Y-Koordinate
     * @return nächstgelegener Zeichenindex
     */
    public int offsetAtPoint(float lx, float ly) {
        ensureRows();
        int row = Math.clamp(topRow + (int) Math.floor((ly - getContentBounds().y()) / LINE_HEIGHT), 0, rowCount - 1);
        int cell = Math.max(0, (int) Math.floor((lx - textLeft()) / CELL_WIDTH + 0.5));
        return offsetAtCell(row, cell);
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        boolean extend = (activeModifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
        moveCaret(offsetAtPoint(lx, ly), extend);
        dragging = true;
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (dragging) {
            moveCaret(offsetAtPoint(lx, ly), true);
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        boolean was = dragging;
        dragging = false;
        return was;
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollY) {
        ensureRows();
        topRow = Math.clamp(topRow - (int) Math.signum(scrollY) * 3, 0, Math.max(0, rowCount - 1));
        notifyIme();
        return true;
    }

    // ---- Rendering -------------------------------------------------------------------------------------------------

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        ensureRows();
        Rect2f b = getContentBounds();
        UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, getBounds());
        try {
            float alpha = getAlpha();
            int selStart = Math.min(anchor, caret);
            int selEnd = Math.max(anchor, caret);
            int caretRow = rowOfOffset(caret);
            int last = Math.min(rowCount - 1, topRow + visibleRows());
            for (int row = topRow; row <= last; row++) {
                float y = b.y() + (row - topRow) * LINE_HEIGHT;
                if (lineNumbers && (row == 0 || rowLine[row - 1] != rowLine[row])) {
                    CodeTextPainter.draw(pipeline, fontManager, textureManager, Integer.toString(rowLine[row] + 1),
                            b.x() + 2.0f, y, FONT_SIZE, ThemePalette.TEXT_MUTED, alpha);
                }
                if (selEnd > selStart && selStart < rowEnd[row] + 1 && selEnd > rowStart[row]) {
                    int from = Math.max(selStart, rowStart[row]);
                    int to = Math.min(selEnd, rowEnd[row]);
                    float x0 = textLeft() + cellInRow(from, row) * CELL_WIDTH;
                    float x1 = textLeft() + cellInRow(to, row) * CELL_WIDTH + (selEnd > rowEnd[row] ? CELL_WIDTH : 0);
                    UiRenderSupport.drawRect(pipeline, x0, y, Math.max(1.0f, x1 - x0), LINE_HEIGHT,
                            ThemePalette.ACCENT_IDLE, alpha * 0.45f);
                }
                drawRow(pipeline, fontManager, textureManager, row, y, alpha, row == caretRow);
            }
            if (isFocused()) {
                Rect2f c = imeRect();
                UiRenderSupport.drawRect(pipeline, c.x(), c.y(), 1.0f, LINE_HEIGHT, ThemePalette.TEXT_PRIMARY, alpha);
            }
        } finally {
            UiRenderSupport.popScissor(pipeline, scissor);
        }
    }

    private void drawRow(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures, int row, float y,
            float alpha, boolean hasCaret) {
        int cell = 0;
        int i = rowStart[row];
        int end = rowEnd[row];
        int spanIndex = firstSpanEndingAfter(i);
        StringBuilder run = new StringBuilder();
        int runCell = 0;
        String runColor = null;
        float left = textLeft();
        while (i < end) {
            if (hasCaret && i == caret && !preedit.isEmpty()) {
                flushRun(pipeline, fonts, textures, run, left + runCell * CELL_WIDTH, y, runColor, alpha);
                int width = cells(preedit, 0, preedit.length());
                drawPreedit(pipeline, fonts, textures, left + cell * CELL_WIDTH, y, width, alpha);
                cell += width;
                runCell = cell;
            }
            while (spanIndex < spans.size() && spans.get(spanIndex).end() <= i) {
                spanIndex++;
            }
            String color = spanIndex < spans.size() && spans.get(spanIndex).start() <= i
                    ? spans.get(spanIndex).colorHex() : ThemePalette.TEXT_PRIMARY;
            int cp = Character.codePointAt(text, i);
            int w = cellWidth(cp);
            if (!color.equals(runColor) || w != 1) {
                flushRun(pipeline, fonts, textures, run, left + runCell * CELL_WIDTH, y, runColor, alpha);
                runCell = cell;
                runColor = color;
            }
            if (w == 1) {
                run.appendCodePoint(cp);
            } else {
                // Breite Zeichen und Tabs stehen einzeln auf ihrer Rasterzelle, damit das Raster exakt bleibt.
                if (cp != '\t') {
                    CodeTextPainter.draw(pipeline, fonts, textures, new String(Character.toChars(cp)),
                            left + cell * CELL_WIDTH, y, FONT_SIZE, color, alpha);
                }
                runCell = cell + w;
            }
            cell += w;
            i += Character.charCount(cp);
        }
        flushRun(pipeline, fonts, textures, run, left + runCell * CELL_WIDTH, y, runColor, alpha);
        if (hasCaret && caret >= end && !preedit.isEmpty() && caret == end) {
            drawPreedit(pipeline, fonts, textures, left + cell * CELL_WIDTH, y, cells(preedit, 0, preedit.length()),
                    alpha);
        }
    }

    private int firstSpanEndingAfter(int offset) {
        int lo = 0;
        int hi = spans.size();
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (spans.get(mid).end() <= offset) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    private void flushRun(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures, StringBuilder run,
            float x, float y, String color, float alpha) {
        if (run.length() > 0) {
            CodeTextPainter.draw(pipeline, fonts, textures, run.toString(), x, y, FONT_SIZE,
                    color != null ? color : ThemePalette.TEXT_PRIMARY, alpha);
            run.setLength(0);
        }
    }

    private void drawPreedit(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures, float x, float y,
            int widthCells, float alpha) {
        UiRenderSupport.drawRect(pipeline, x, y, widthCells * CELL_WIDTH, LINE_HEIGHT, ThemePalette.ELEVATED, alpha);
        CodeTextPainter.draw(pipeline, fonts, textures, preedit, x, y, FONT_SIZE, ThemePalette.TEXT_PRIMARY, alpha);
        UiRenderSupport.drawRect(pipeline, x, y + BASELINE + 1.0f, widthCells * CELL_WIDTH, 1.0f,
                ThemePalette.ACCENT_HOVER, alpha);
    }

    /**
     * Liefert eine Kopie der Zeilen-Spans zur Diagnose: alle Spans, die die Anzeigezeile berühren.
     *
     * @param row Anzeigezeile
     * @return Spans der Zeile
     */
    public List<Span> spansOfRow(int row) {
        ensureRows();
        List<Span> result = new ArrayList<>();
        for (Span span : spans) {
            if (span.end() > rowStart[row] && span.start() < rowEnd[row]) {
                result.add(span);
            }
        }
        return result;
    }

    /**
     * Liefert das Cursor-Rechteck eines Zeichenindex.
     *
     * @param offset Zeichenindex
     * @return Rechteck in logischen Koordinaten (Breite {@code 1}, Höhe {@link #LINE_HEIGHT})
     */
    public Rect2f caretRect(int offset) {
        ensureRows();
        int row = rowOfOffset(offset);
        return new Rect2f(textLeft() + cellInRow(offset, row) * CELL_WIDTH,
                getContentBounds().y() + (row - topRow) * LINE_HEIGHT, 1.0f, LINE_HEIGHT);
    }

    /**
     * Scrollt so, dass eine logische Zeile möglichst in der Mitte steht; der Cursor bleibt unverändert.
     *
     * @param line logische Zeile ab {@code 0}
     */
    public void centerOnLine(int line) {
        ensureRows();
        int row = rowOfOffset(lineStarts[Math.clamp(line, 0, lineStarts.length - 1)]);
        topRow = Math.clamp(row - visibleRows() / 2, 0, Math.max(0, rowCount - 1));
        notifyIme();
    }
}
