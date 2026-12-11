package de.swfdtf.ui;

import de.swfdtf.core.PieceTable;
import de.swfdtf.core.PieceTableEditor;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Ein geöffnetes Dokument, das sich beliebig viele Editor-Ansichten teilen ({@code #1228}).
 *
 * <p>Alle Ansichten lesen denselben {@link PieceTableEditor}; eine Änderung ist damit ohne Kopie oder Nachrichten
 * sofort sichtbar. Beobachter werden synchron innerhalb des Änderungsaufrufs informiert, um Cursor und
 * Scroll-Anker nachzuführen.</p>
 */
public final class SplitEditorDocument {

    /** Beobachter einer Textänderung. */
    interface Listener {
        void changed(PieceTable before, PieceTable after, int offset, int removed, int inserted);
    }

    private final String path;
    private final PieceTableEditor editor;
    private final List<Listener> listeners = new ArrayList<>();
    private PieceTable saved;

    /**
     * Öffnet ein Dokument.
     *
     * @param path Dateipfad (Identität und Reitertitel)
     * @param text Anfangsinhalt
     */
    public SplitEditorDocument(String path, String text) {
        this.path = Objects.requireNonNull(path, "path");
        this.editor = new PieceTableEditor(PieceTable.of(text));
        this.saved = editor.current();
    }

    /**
     * Liefert den Dateipfad.
     *
     * @return Pfad
     */
    public String path() {
        return path;
    }

    /**
     * Liefert den aktuellen Textstand.
     *
     * @return Piece-Table
     */
    public PieceTable table() {
        return editor.current();
    }

    /**
     * Ersetzt einen Bereich.
     *
     * @param offset Start
     * @param length entfernte Zeichen
     * @param text   eingefügter Text
     */
    public void replace(int offset, int length, String text) {
        PieceTable before = editor.current();
        editor.replace(offset, length, text);
        publish(before, offset, length, text.length());
    }

    /**
     * Macht den letzten Schritt rückgängig.
     *
     * @return {@code true}, falls etwas geändert wurde
     */
    public boolean undo() {
        PieceTable before = editor.current();
        if (!editor.undo()) {
            return false;
        }
        publishDiff(before);
        return true;
    }

    /**
     * Stellt den zuletzt zurückgenommenen Schritt wieder her.
     *
     * @return {@code true}, falls etwas geändert wurde
     */
    public boolean redo() {
        PieceTable before = editor.current();
        if (!editor.redo()) {
            return false;
        }
        publishDiff(before);
        return true;
    }

    /** Merkt den aktuellen Stand als gespeichert. */
    public void markSaved() {
        editor.seal();
        saved = editor.current();
    }

    /**
     * Prüft, ob ungespeicherte Änderungen vorliegen.
     *
     * @return {@code true}, falls geändert
     */
    public boolean isDirty() {
        return editor.current() != saved;
    }

    void addListener(Listener listener) {
        listeners.add(listener);
    }

    void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    private void publish(PieceTable before, int offset, int removed, int inserted) {
        PieceTable after = editor.current();
        for (Listener l : List.copyOf(listeners)) {
            l.changed(before, after, offset, removed, inserted);
        }
    }

    private void publishDiff(PieceTable before) {
        String a = before.text();
        String b = editor.current().text();
        int max = Math.min(a.length(), b.length());
        int prefix = 0;
        while (prefix < max && a.charAt(prefix) == b.charAt(prefix)) {
            prefix++;
        }
        int suffix = 0;
        while (suffix < max - prefix && a.charAt(a.length() - 1 - suffix) == b.charAt(b.length() - 1 - suffix)) {
            suffix++;
        }
        publish(before, prefix, a.length() - prefix - suffix, b.length() - prefix - suffix);
    }
}
