package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaSyntaxTree;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hält den Text und die Version jedes geöffneten Dokuments und übersetzt {@code didChange}-Änderungen mit
 * Range-Angaben (UTF-16-Positionen) in Offset-Edits, die der {@link AnalysisDatabase} inkrementell übergeben werden.
 * Veraltete Versionen werden abgelehnt.
 */
public final class DocumentStore {

    /**
     * Eine Änderung aus {@code didChange}. Ohne Range ({@link #full(String)}) ersetzt sie den gesamten Text.
     *
     * @param startLine      0-basierte Startzeile, {@code -1} für eine Vollersetzung
     * @param startCharacter UTF-16-Startspalte
     * @param endLine        0-basierte Endzeile
     * @param endCharacter   UTF-16-Endspalte
     * @param text           eingefügter Text
     */
    public record Change(int startLine, int startCharacter, int endLine, int endCharacter, String text) {

        /**
         * Erzeugt eine Vollersetzung.
         *
         * @param text neuer Gesamttext
         * @return Änderung ohne Range
         */
        public static Change full(String text) {
            return new Change(-1, 0, -1, 0, text);
        }

        /**
         * Erzeugt eine Range-Änderung.
         *
         * @param startLine      Startzeile (0-basiert)
         * @param startCharacter Startspalte (UTF-16)
         * @param endLine        Endzeile (0-basiert)
         * @param endCharacter   Endspalte (UTF-16)
         * @param text           eingefügter Text
         * @return Änderung mit Range
         */
        public static Change range(int startLine, int startCharacter, int endLine, int endCharacter, String text) {
            return new Change(startLine, startCharacter, endLine, endCharacter, text);
        }

        /**
         * Prüft, ob die Änderung den gesamten Text ersetzt.
         *
         * @return {@code true} bei Vollersetzung
         */
        public boolean isFull() {
            return startLine < 0;
        }
    }

    private record Doc(int version, String text) {
    }

    private final Map<String, Doc> docs = new HashMap<>();

    /** Erzeugt einen leeren Dokumentspeicher. */
    public DocumentStore() {
    }

    /**
     * Öffnet ein Dokument.
     *
     * @param uri     Dokument-URI
     * @param version Version beim Öffnen
     * @param text    Text
     */
    public synchronized void open(String uri, int version, String text) {
        docs.put(uri, new Doc(version, text));
    }

    /**
     * Schließt ein Dokument.
     *
     * @param uri Dokument-URI
     */
    public synchronized void close(String uri) {
        docs.remove(uri);
    }

    /**
     * Liefert den aktuellen Text.
     *
     * @param uri Dokument-URI
     * @return Text oder {@code null}, wenn das Dokument nicht geöffnet ist
     */
    public synchronized String text(String uri) {
        Doc d = docs.get(uri);
        return d == null ? null : d.text();
    }

    /**
     * Liefert die aktuelle Version.
     *
     * @param uri Dokument-URI
     * @return Version oder {@code -1}, wenn das Dokument nicht geöffnet ist
     */
    public synchronized int version(String uri) {
        Doc d = docs.get(uri);
        return d == null ? -1 : d.version();
    }

    /**
     * Wendet Änderungen in der Reihenfolge an und liefert die dazugehörigen Offset-Edits.
     *
     * @param uri     Dokument-URI
     * @param version neue Version, muss größer als die aktuelle sein
     * @param changes Änderungen
     * @return Edits, die dieselbe Änderung auf einem Analyse-Text ausdrücken
     * @throws IllegalStateException    wenn das Dokument nicht geöffnet ist
     * @throws IllegalArgumentException bei veralteter Version oder ungültiger Position
     */
    public synchronized List<VJavaSyntaxTree.Edit> change(String uri, int version, List<Change> changes) {
        Doc d = docs.get(uri);
        if (d == null) {
            throw new IllegalStateException("Dokument nicht geöffnet: " + uri);
        }
        if (version <= d.version()) {
            throw new IllegalArgumentException("Veraltete Version " + version + " (aktuell " + d.version() + ")");
        }
        String text = d.text();
        List<VJavaSyntaxTree.Edit> edits = new ArrayList<>(changes.size());
        for (Change c : changes) {
            if (c.isFull()) {
                edits.add(new VJavaSyntaxTree.Edit(0, text.length(), c.text()));
                text = c.text();
                continue;
            }
            int start = LspPositions.offset(text, c.startLine(), c.startCharacter());
            int end = LspPositions.offset(text, c.endLine(), c.endCharacter());
            if (end < start) {
                throw new IllegalArgumentException("Range endet vor ihrem Start");
            }
            edits.add(new VJavaSyntaxTree.Edit(start, end - start, c.text()));
            text = text.substring(0, start) + c.text() + text.substring(end);
        }
        docs.put(uri, new Doc(version, text));
        return edits;
    }
}
