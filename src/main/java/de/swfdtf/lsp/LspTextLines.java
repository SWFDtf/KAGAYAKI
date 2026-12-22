package de.swfdtf.lsp;

import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Zeilentabelle eines Dokumenttexts: rechnet Zeichen-Offsets in LSP-Positionen (0-basierte Zeile, UTF-16-Spalte) um
 * und baut daraus LSP-{@code Range}-Objekte. Ein Zeilenumbruch ist {@code \n}; ein davorstehendes {@code \r} gehört
 * zur Zeile und zählt nicht als Spalte der nächsten.
 */
final class LspTextLines {

    private final String text;
    private final int[] starts;

    /**
     * Erzeugt die Tabelle.
     *
     * @param text Dokumenttext
     */
    LspTextLines(String text) {
        this.text = text;
        List<Integer> s = new ArrayList<>();
        s.add(0);
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                s.add(i + 1);
            }
        }
        starts = new int[s.size()];
        for (int i = 0; i < starts.length; i++) {
            starts[i] = s.get(i);
        }
    }

    /**
     * Liefert den indizierten Text.
     *
     * @return Dokumenttext
     */
    String text() {
        return text;
    }

    /**
     * Liefert die Anzahl der Zeilen (mindestens 1).
     *
     * @return Zeilenzahl
     */
    int lineCount() {
        return starts.length;
    }

    /**
     * Liefert die 0-basierte Zeile eines Offsets (Offsets hinter dem Text liegen in der letzten Zeile).
     *
     * @param offset Zeichen-Offset
     * @return Zeilennummer
     */
    int lineOf(int offset) {
        int lo = 0;
        int hi = starts.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (starts[mid] <= offset) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo;
    }

    /**
     * Liefert die UTF-16-Spalte eines Offsets.
     *
     * @param offset Zeichen-Offset
     * @return Spalte
     */
    int columnOf(int offset) {
        return offset - starts[lineOf(offset)];
    }

    /**
     * Liefert den Offset des Zeilenanfangs.
     *
     * @param line 0-basierte Zeile
     * @return Offset
     */
    int lineStart(int line) {
        return starts[Math.max(0, Math.min(line, starts.length - 1))];
    }

    /**
     * Liefert den Text einer Zeile ohne Zeilenende.
     *
     * @param line 0-basierte Zeile
     * @return Zeilentext oder leer, wenn die Zeile nicht existiert
     */
    String lineText(int line) {
        if (line < 0 || line >= starts.length) {
            return "";
        }
        int end = line + 1 < starts.length ? starts[line + 1] - 1 : text.length();
        if (end > starts[line] && text.charAt(end - 1) == '\r') {
            end--;
        }
        return text.substring(starts[line], end);
    }

    /**
     * Baut eine LSP-Position.
     *
     * @param offset Zeichen-Offset
     * @return Position-Objekt
     */
    JsonObject position(int offset) {
        return NavigationService.position(lineOf(offset), columnOf(offset));
    }

    /**
     * Baut einen LSP-Bereich.
     *
     * @param start Beginn (inklusive)
     * @param end   Ende (exklusive)
     * @return Range-Objekt
     */
    JsonObject range(int start, int end) {
        JsonObject r = new JsonObject();
        r.add("start", position(start));
        r.add("end", position(end));
        return r;
    }
}
