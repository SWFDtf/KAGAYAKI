package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Notebook-Synchronisation für interaktive vJava-Notebooks ({@code #5324}, LSP {@code notebookDocument/*}).
 *
 * <p>Verwaltet die Zellen eines Notebooks in Reihenfolge und liefert für jede Zelle ein <em>virtuelles Dokument</em>:
 * der Text aller vorangehenden Zellen plus der eigene Zelltext. Dadurch sehen Zellen die Variablen früherer Zellen,
 * und die bestehende Completion-Engine ({@link VJavaLanguageServer}) arbeitet unverändert auf dem virtuellen Text.
 * Positionen werden über {@link VirtualDocument#lineOffset()} auf die Zeile der Zelle zurückgerechnet.</p>
 *
 * <p>Positionen sind UTF-16-Zeichen (Positionskodierung {@code utf-16}, wie der Server sie ankündigt).</p>
 */
public final class NotebookDocumentSync {

    /**
     * Eine Notebook-Zelle.
     *
     * @param uri        Dokument-URI der Zelle
     * @param languageId Sprachkennung (z. B. {@code vjava})
     * @param text       aktueller Zelltext
     */
    public record Cell(String uri, String languageId, String text) {
    }

    /**
     * Virtuelles Dokument einer Zelle.
     *
     * @param text       Text der vorangehenden Zellen gefolgt vom Zelltext
     * @param lineOffset Anzahl Zeilen, um die der Zelltext im virtuellen Dokument verschoben ist
     */
    public record VirtualDocument(String text, int lineOffset) {
    }

    /**
     * Erzeugt eine leere Synchronisation ohne offene Notebooks.
     */
    public NotebookDocumentSync() {
    }

    /** Notebook-URI → Zellen in Reihenfolge. */
    private final Map<String, List<Cell>> notebooks = new LinkedHashMap<>();
    /** Zell-URI → Notebook-URI. */
    private final Map<String, String> notebookOfCell = new HashMap<>();

    /**
     * Verarbeitet {@code notebookDocument/didOpen}; Zelltexte kommen aus {@code cellTextDocuments}.
     *
     * @param params LSP-Parameter mit {@code notebookDocument} und {@code cellTextDocuments}
     */
    public synchronized void open(JsonObject params) {
        JsonObject nb = params.getAsJsonObject("notebookDocument");
        String notebookUri = nb.get("uri").getAsString();
        Map<String, JsonObject> textDocs = textDocuments(params.getAsJsonArray("cellTextDocuments"));
        closeNotebook(notebookUri);
        List<Cell> cells = new ArrayList<>();
        JsonArray cellRefs = nb.has("cells") ? nb.getAsJsonArray("cells") : new JsonArray();
        for (JsonElement ref : cellRefs) {
            cells.add(cellFrom(ref.getAsJsonObject().get("document").getAsString(), textDocs));
        }
        notebooks.put(notebookUri, cells);
        for (Cell c : cells) {
            notebookOfCell.put(c.uri(), notebookUri);
        }
    }

    /**
     * Verarbeitet {@code notebookDocument/didChange}: Zellstruktur ({@code structure}) und
     * Zelltext ({@code textContent}).
     *
     * @param params LSP-Parameter mit {@code notebookDocument} und {@code change}
     * @return {@code true}, wenn das Notebook bekannt war
     */
    public synchronized boolean change(JsonObject params) {
        String notebookUri = params.getAsJsonObject("notebookDocument").get("uri").getAsString();
        List<Cell> cells = notebooks.get(notebookUri);
        if (cells == null) {
            return false;
        }
        JsonObject change = params.has("change") ? params.getAsJsonObject("change") : new JsonObject();
        if (!change.has("cells")) {
            return true;
        }
        JsonObject cellChange = change.getAsJsonObject("cells");
        if (cellChange.has("structure")) {
            applyStructure(notebookUri, cells, cellChange.getAsJsonObject("structure"));
        }
        if (cellChange.has("textContent")) {
            for (JsonElement tc : cellChange.getAsJsonArray("textContent")) {
                applyTextContent(cells, tc.getAsJsonObject());
            }
        }
        return true;
    }

    /**
     * Verarbeitet {@code notebookDocument/didClose}.
     *
     * @param params LSP-Parameter mit {@code notebookDocument}
     */
    public synchronized void close(JsonObject params) {
        closeNotebook(params.getAsJsonObject("notebookDocument").get("uri").getAsString());
    }

    /**
     * Liefert, ob eine URI zu einer offenen Notebook-Zelle gehört.
     *
     * @param uri Dokument-URI
     * @return {@code true} für Zellen offener Notebooks
     */
    public synchronized boolean isNotebookCell(String uri) {
        return notebookOfCell.containsKey(uri);
    }

    /**
     * Liefert den Zellentext einer Zelle.
     *
     * @param cellUri Zell-URI
     * @return Zelltext oder {@link Optional#empty()}
     */
    public synchronized Optional<String> cellText(String cellUri) {
        return findCell(cellUri).map(Cell::text);
    }

    /**
     * Liefert das virtuelle Dokument einer Zelle: alle vorangehenden Zellen plus die eigene.
     *
     * @param cellUri Zell-URI
     * @return virtuelles Dokument oder {@link Optional#empty()}, wenn die Zelle unbekannt ist
     */
    public synchronized Optional<VirtualDocument> virtualDocument(String cellUri) {
        String notebookUri = notebookOfCell.get(cellUri);
        if (notebookUri == null) {
            return Optional.empty();
        }
        StringBuilder prefix = new StringBuilder();
        for (Cell c : notebooks.get(notebookUri)) {
            if (c.uri().equals(cellUri)) {
                int lineOffset = countNewlines(prefix);
                return Optional.of(new VirtualDocument(prefix + c.text(), lineOffset));
            }
            prefix.append(c.text()).append('\n');
        }
        return Optional.empty();
    }

    /**
     * Liefert die Zell-URIs eines Notebooks in Reihenfolge.
     *
     * @param notebookUri Notebook-URI
     * @return URIs der Zellen (leer, wenn unbekannt)
     */
    public synchronized List<String> cellUris(String notebookUri) {
        List<String> out = new ArrayList<>();
        for (Cell c : notebooks.getOrDefault(notebookUri, List.of())) {
            out.add(c.uri());
        }
        return out;
    }

    private void closeNotebook(String notebookUri) {
        List<Cell> old = notebooks.remove(notebookUri);
        if (old != null) {
            for (Cell c : old) {
                notebookOfCell.remove(c.uri());
            }
        }
    }

    private Optional<Cell> findCell(String cellUri) {
        String notebookUri = notebookOfCell.get(cellUri);
        if (notebookUri == null) {
            return Optional.empty();
        }
        for (Cell c : notebooks.get(notebookUri)) {
            if (c.uri().equals(cellUri)) {
                return Optional.of(c);
            }
        }
        return Optional.empty();
    }

    private void applyStructure(String notebookUri, List<Cell> cells, JsonObject structure) {
        JsonObject array = structure.getAsJsonObject("array");
        int start = Math.min(array.get("start").getAsInt(), cells.size());
        int deleteCount = Math.min(array.get("deleteCount").getAsInt(), cells.size() - start);
        Map<String, JsonObject> textDocs = textDocuments(structure.getAsJsonArray("didOpen"));
        for (int i = 0; i < deleteCount; i++) {
            notebookOfCell.remove(cells.remove(start).uri());
        }
        if (array.has("cells")) {
            int at = start;
            for (JsonElement ref : array.getAsJsonArray("cells")) {
                Cell cell = cellFrom(ref.getAsJsonObject().get("document").getAsString(), textDocs);
                cells.add(at++, cell);
                notebookOfCell.put(cell.uri(), notebookUri);
            }
        }
    }

    private void applyTextContent(List<Cell> cells, JsonObject entry) {
        String uri = entry.getAsJsonObject("document").get("uri").getAsString();
        for (int i = 0; i < cells.size(); i++) {
            Cell c = cells.get(i);
            if (c.uri().equals(uri)) {
                String text = c.text();
                for (JsonElement ce : entry.getAsJsonArray("changes")) {
                    text = applyContentChange(text, ce.getAsJsonObject());
                }
                cells.set(i, new Cell(c.uri(), c.languageId(), text));
                return;
            }
        }
    }

    /**
     * Wendet eine Textänderung an; ohne {@code range} wird der gesamte Text ersetzt.
     *
     * @param text   bisheriger Text
     * @param change Änderung mit {@code text} und optionalem {@code range}
     * @return neuer Text
     */
    static String applyContentChange(String text, JsonObject change) {
        String replacement = change.get("text").getAsString();
        if (!change.has("range")) {
            return replacement;
        }
        JsonObject range = change.getAsJsonObject("range");
        int from = offsetOf(text, range.getAsJsonObject("start"));
        int to = offsetOf(text, range.getAsJsonObject("end"));
        return text.substring(0, from) + replacement + text.substring(to);
    }

    /**
     * Berechnet den Zeichenindex (UTF-16) einer Position; Positionen hinter dem Textende werden auf das Ende begrenzt.
     *
     * @param text Text
     * @param pos  Position mit {@code line} und {@code character}
     * @return Index im Text
     */
    static int offsetOf(String text, JsonObject pos) {
        int line = pos.get("line").getAsInt();
        int character = pos.get("character").getAsInt();
        int index = 0;
        for (int l = 0; l < line; l++) {
            int nl = text.indexOf('\n', index);
            if (nl < 0) {
                return text.length();
            }
            index = nl + 1;
        }
        int lineEnd = text.indexOf('\n', index);
        int end = lineEnd < 0 ? text.length() : lineEnd;
        return Math.min(index + character, end);
    }

    private static Cell cellFrom(String uri, Map<String, JsonObject> textDocs) {
        JsonObject doc = textDocs.get(uri);
        if (doc == null) {
            return new Cell(uri, "vjava", "");
        }
        String languageId = doc.has("languageId") ? doc.get("languageId").getAsString() : "vjava";
        String text = doc.has("text") ? doc.get("text").getAsString() : "";
        return new Cell(uri, languageId, text);
    }

    private static Map<String, JsonObject> textDocuments(JsonArray items) {
        Map<String, JsonObject> out = new HashMap<>();
        if (items != null) {
            for (JsonElement e : items) {
                JsonObject o = e.getAsJsonObject();
                out.put(o.get("uri").getAsString(), o);
            }
        }
        return out;
    }

    private static int countNewlines(CharSequence s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == '\n') {
                n++;
            }
        }
        return n;
    }
}
