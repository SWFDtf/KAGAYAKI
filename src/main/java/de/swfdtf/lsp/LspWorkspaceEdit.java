package de.swfdtf.lsp;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Protokollneutrales {@code WorkspaceEdit}: Textänderungen je Datei (String-Offsets) plus Dateiumbenennungen.
 *
 * @param changes Datei → Textänderungen (überlappungsfrei, bezogen auf den Originaltext)
 * @param renames alte Datei → neue Datei (nach den Textänderungen anzuwenden)
 */
public record LspWorkspaceEdit(Map<String, List<TextEdit>> changes, Map<String, String> renames) {

    /**
     * Ersetzung eines Textbereichs.
     *
     * @param offset  Beginn (UTF-16-Offset)
     * @param length  Länge des ersetzten Bereichs
     * @param newText neuer Text
     */
    public record TextEdit(int offset, int length, String newText) {
    }

    /**
     * Kopiert die Sammlungen.
     *
     * @param changes Textänderungen
     * @param renames Umbenennungen
     */
    public LspWorkspaceEdit {
        changes = new LinkedHashMap<>(changes);
        renames = new LinkedHashMap<>(renames);
    }

    /**
     * Wendet Textänderungen auf einen Originaltext an.
     *
     * @param text  Originaltext
     * @param edits überlappungsfreie Änderungen
     * @return neuer Text
     */
    public static String apply(String text, List<TextEdit> edits) {
        List<TextEdit> sorted = new ArrayList<>(edits);
        sorted.sort(Comparator.comparingInt(TextEdit::offset).thenComparingInt(TextEdit::length).reversed());
        StringBuilder out = new StringBuilder(text);
        for (TextEdit e : sorted) {
            out.replace(e.offset(), e.offset() + e.length(), e.newText());
        }
        return out.toString();
    }
}
